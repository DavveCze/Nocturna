package cz.wolfyr.nocturna.client.gui;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerQuests;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.codex.CodexPageDefinition;
import cz.wolfyr.nocturna.core.codex.CodexPageRegistry;
import cz.wolfyr.nocturna.core.codex.CodexPageRules;
import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import cz.wolfyr.nocturna.core.network.SelectHiddenPassivePayload;
import cz.wolfyr.nocturna.core.network.SwitchKarmaBranchPayload;
import cz.wolfyr.nocturna.core.quest.QuestDefinition;
import cz.wolfyr.nocturna.core.quest.QuestService;
import cz.wolfyr.nocturna.core.quest.QuestVisibilityRules;
import cz.wolfyr.nocturna.core.quest.QuestVisibilityRules.QuestStatus;
import cz.wolfyr.nocturna.core.quest.QuestVisibilityRules.VisibleQuest;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.hunters.quest.HunterQuests;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * In-game guide for the Codex Lycanis with two tabs:
 * - Story & Quests (dynamic Karma & Questline tracking)
 * - Codex Entries (unlockable lore & guide pages)
 */
public class CodexScreen extends Screen {

    private enum Tab {
        QUESTS,
        ENTRIES
    }

    private static final Identifier BOOK_TEXTURE = Identifier.withDefaultNamespace("textures/gui/book.png");
    private static final int BOOK_WIDTH = 146;
    private static final int BOOK_HEIGHT = 180;
    private static final int TEXT_LEFT_OFFSET = 16;
    private static final int TEXT_WIDTH = 114;
    private static final int TEXT_TOP_OFFSET = 16;

    private Tab activeTab = Tab.QUESTS;
    private int currentPage = 0;
    private int currentQuestPage = 0;

    private Button questsTabButton;
    private Button entriesTabButton;
    private Button prevButton;
    private Button nextButton;
    private Button appearanceButton;
    private final List<Button> dynamicButtons = new ArrayList<>();
    private final List<QuestRowBounds> questRowBounds = new ArrayList<>();

    private record QuestRowBounds(VisibleQuest quest, int x, int y, int width, int height) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
        }
    }

    public CodexScreen() {
        super(Component.translatable("screen.nocturna.codex.title"));
    }

    @Override
    protected void init() {
        int left = (this.width - BOOK_WIDTH) / 2;
        int top = (this.height - BOOK_HEIGHT) / 2;
        int tabY = top - 22;
        int pageButtonY = top + 154;
        int doneY = top + BOOK_HEIGHT + 6;

        int tabsLeft = left + (BOOK_WIDTH - 190) / 2;

        this.questsTabButton = this.addRenderableWidget(
                Button.builder(Component.translatable("screen.nocturna.codex.tab.quests"), button -> {
                    this.activeTab = Tab.QUESTS;
                    updateButtons();
                }).bounds(tabsLeft, tabY, 92, 18).build()
        );

        this.entriesTabButton = this.addRenderableWidget(
                Button.builder(Component.translatable("screen.nocturna.codex.tab.entries"), button -> {
                    this.activeTab = Tab.ENTRIES;
                    updateButtons();
                }).bounds(tabsLeft + 98, tabY, 92, 18).build()
        );

        this.prevButton = this.addRenderableWidget(
                new PageButton(left + TEXT_LEFT_OFFSET, pageButtonY, false, button -> {
                    if (this.activeTab == Tab.QUESTS) {
                        if (this.currentQuestPage > 0) {
                            this.currentQuestPage--;
                            updateButtons();
                        }
                    } else if (this.currentPage > 0) {
                        this.currentPage--;
                        updateButtons();
                    }
                }, true)
        );

        this.addRenderableWidget(
                Button.builder(Component.translatable("gui.done"), button -> this.onClose())
                        .bounds(left + (BOOK_WIDTH - 80) / 2, doneY, 80, 20)
                        .build()
        );

        this.nextButton = this.addRenderableWidget(
                new PageButton(left + BOOK_WIDTH - TEXT_LEFT_OFFSET - 23, pageButtonY, true, button -> {
                    if (this.activeTab == Tab.QUESTS) {
                        int totalQuestPages = getQuestPages().size();
                        if (this.currentQuestPage < totalQuestPages - 1) {
                            this.currentQuestPage++;
                            updateButtons();
                        }
                    } else {
                        List<CodexPageDefinition> unlocked = getUnlockedPages();
                        if (this.currentPage < unlocked.size() - 1) {
                            this.currentPage++;
                            updateButtons();
                        }
                    }
                }, true)
        );

        this.appearanceButton = this.addRenderableWidget(
                Button.builder(Component.translatable("screen.nocturna.codex.appearance"), button -> {
                    if (isWerewolfPlayer()) {
                        Minecraft.getInstance().setScreen(new WerewolfAppearanceScreen(this));
                    }
                }).bounds(left + TEXT_LEFT_OFFSET, top + 152, TEXT_WIDTH, 18).build()
        );

        updateButtons();
    }

    private List<CodexPageDefinition> getUnlockedPages() {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return CodexPageRules.getUnlockedPages(
                    CodexPageRegistry.getPagesForArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF),
                    Set.of(),
                    KarmaAlignment.NEUTRAL
            );
        }
        PlayerQuests quests = player.getData(ModAttachments.QUESTS);
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        Identifier archetypeId = trans.getArchetypeId().orElseGet(() ->
                quests.getCompletedQuests().contains(HunterQuests.CALL_OF_THE_ORDER)
                        ? NocturnaConstants.ARCHETYPE_HUNTER
                        : NocturnaConstants.ARCHETYPE_WEREWOLF
        );
        return CodexPageRules.getUnlockedPages(
                CodexPageRegistry.getPagesForArchetype(archetypeId),
                quests.getCompletedQuests(),
                quests.getAlignment(),
                quests.getUnlockedCodexPages()
        );
    }

    static List<QuestDefinition> resolveQuestsForDisplay(PlayerTransformation trans, PlayerQuests quests) {
        if (trans.getArchetypeId().isPresent()) {
            return QuestService.getQuestsForArchetype(trans.getArchetypeId().get());
        }
        if (quests.getCompletedQuests().contains(HunterQuests.CALL_OF_THE_ORDER) || quests.getProgress(HunterQuests.CALL_OF_THE_ORDER) > 0) {
            return HunterQuests.ALL.stream()
                    .filter(q -> q.id().equals(HunterQuests.CALL_OF_THE_ORDER) || q.id().equals(HunterQuests.HUNTERS_OATH))
                    .toList();
        }
        return List.of();
    }

    private void updateButtons() {
        if (this.questsTabButton != null) {
            this.questsTabButton.active = this.activeTab != Tab.QUESTS;
        }
        if (this.entriesTabButton != null) {
            this.entriesTabButton.active = this.activeTab != Tab.ENTRIES;
        }

        boolean entriesActive = this.activeTab == Tab.ENTRIES;
        List<CodexPageDefinition> unlocked = getUnlockedPages();
        if (this.currentPage >= unlocked.size()) {
            this.currentPage = Math.max(0, unlocked.size() - 1);
        }

        int questPageCount = entriesActive ? 0 : getQuestPages().size();
        if (this.currentQuestPage >= questPageCount) {
            this.currentQuestPage = Math.max(0, questPageCount - 1);
        }

        if (this.prevButton != null) {
            this.prevButton.visible = entriesActive || questPageCount > 1;
            this.prevButton.active = entriesActive ? this.currentPage > 0 : this.currentQuestPage > 0;
        }
        if (this.nextButton != null) {
            this.nextButton.visible = entriesActive || questPageCount > 1;
            this.nextButton.active = entriesActive
                    ? this.currentPage < unlocked.size() - 1
                    : this.currentQuestPage < questPageCount - 1;
        }
        if (this.appearanceButton != null) {
            boolean showAppearance = !entriesActive && isWerewolfPlayer();
            this.appearanceButton.visible = showAppearance;
            this.appearanceButton.active = showAppearance;
        }
        rebuildDynamicQuestButtons();
    }

    private boolean isWerewolfPlayer() {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return false;
        }
        PlayerTransformation trans = player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
        return trans != null && trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
    }

    private void rebuildDynamicQuestButtons() {
        for (Button btn : this.dynamicButtons) {
            this.removeWidget(btn);
        }
        this.dynamicButtons.clear();

        if (this.activeTab != Tab.QUESTS) {
            return;
        }
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }

        PlayerQuests quests = player.getData(ModAttachments.QUESTS);
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        List<VisibleQuest> visible = QuestVisibilityRules.getVisibleQuests(
                resolveQuestsForDisplay(trans, quests), quests
        );

        int left = (this.width - BOOK_WIDTH) / 2;
        int top = (this.height - BOOK_HEIGHT) / 2;
        int actionY = top + 130;

        boolean hasSuspended = visible.stream().anyMatch(v -> v.status() == QuestStatus.SUSPENDED);
        if (hasSuspended) {
            Button switchBtn = this.addRenderableWidget(
                    Button.builder(Component.translatable("screen.nocturna.codex.switch_branch"), b -> {
                        ClientPacketDistributor.sendToServer(SwitchKarmaBranchPayload.INSTANCE);
                        this.onClose();
                    }).bounds(left + TEXT_LEFT_OFFSET, actionY, TEXT_WIDTH, 18).build()
            );
            this.dynamicButtons.add(switchBtn);
            return;
        }

        List<Identifier> unlockedChoices = new ArrayList<>();
        for (VisibleQuest vq : visible) {
            if (vq.status() == QuestStatus.COMPLETED && !vq.definition().hiddenPassiveChoices().isEmpty()) {
                unlockedChoices.addAll(vq.definition().hiddenPassiveChoices());
            }
        }
        if (!unlockedChoices.isEmpty()) {
            int btnY = actionY;
            for (Identifier choice : unlockedChoices) {
                boolean selected = quests.getActiveHiddenPassive().map(choice::equals).orElse(false);
                Component label = Component.translatable("passive.nocturna." + choice.getPath() + ".name");
                Button passiveBtn = this.addRenderableWidget(
                        Button.builder(label, b -> {
                            ClientPacketDistributor.sendToServer(new SelectHiddenPassivePayload(choice));
                            this.onClose();
                        })
                        .bounds(left + TEXT_LEFT_OFFSET, btnY, TEXT_WIDTH, 18)
                        .tooltip(Tooltip.create(Component.translatable("passive.nocturna." + choice.getPath() + ".desc")))
                        .build()
                );
                passiveBtn.active = !selected;
                this.dynamicButtons.add(passiveBtn);
                btnY -= 20;
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.extractTransparentBackground(graphics);

        int left = (this.width - BOOK_WIDTH) / 2;
        int top = (this.height - BOOK_HEIGHT) / 2;

        // Vanilla book parchment texture at native 1:1 aspect ratio (146x180)
        graphics.blit(RenderPipelines.GUI_TEXTURED, BOOK_TEXTURE, left, top, 20.0F, 1.0F, BOOK_WIDTH, BOOK_HEIGHT, 146, 180, 256, 256);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        if (this.activeTab == Tab.QUESTS) {
            renderQuestsPage(graphics, left, top, mouseX, mouseY);
        } else {
            renderEntriesPage(graphics, left, top);
        }
    }

    private void renderEntriesPage(GuiGraphicsExtractor graphics, int left, int top) {
        List<CodexPageDefinition> unlocked = getUnlockedPages();
        if (unlocked.isEmpty()) {
            return;
        }
        int index = Math.min(this.currentPage, unlocked.size() - 1);
        CodexPageDefinition page = unlocked.get(index);

        Component pageTitle = Component.translatable(page.titleKey());
        Component pageBody = Component.translatable(page.bodyKey());

        int titleX = left + (BOOK_WIDTH - this.font.width(pageTitle)) / 2;
        graphics.text(this.font, pageTitle, titleX, top + TEXT_TOP_OFFSET, 0xFF2B1D0E, false);

        List<FormattedCharSequence> lines = this.font.split(pageBody, TEXT_WIDTH);
        int y = top + TEXT_TOP_OFFSET + 16;
        for (FormattedCharSequence line : lines) {
            if (y > top + 132) {
                break;
            }
            graphics.text(this.font, line, left + TEXT_LEFT_OFFSET, y, 0xFF3B2A1A, false);
            y += 10;
        }

        Component indicator = Component.translatable("screen.nocturna.codex.page_indicator", index + 1, unlocked.size());
        int indicatorX = left + (BOOK_WIDTH - this.font.width(indicator)) / 2;
        graphics.text(this.font, indicator, indicatorX, top + 142, 0xFF5A3E28, false);
    }

    private record PreparedQuestEntry(
            VisibleQuest quest,
            List<FormattedCharSequence> titleLines,
            String progressLine,
            int color,
            int height
    ) {}

    private List<List<PreparedQuestEntry>> getQuestPages() {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return List.of();
        }
        PlayerQuests quests = player.getData(ModAttachments.QUESTS);
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        List<VisibleQuest> visible = QuestVisibilityRules.getVisibleQuests(
                resolveQuestsForDisplay(trans, quests), quests
        );
        if (visible.isEmpty()) {
            return List.of();
        }

        int maxPageHeight = 94;
        int lineHeight = 10;
        List<List<PreparedQuestEntry>> pages = new ArrayList<>();
        List<PreparedQuestEntry> current = new ArrayList<>();
        int usedHeight = 0;

        for (VisibleQuest vq : visible) {
            String prefix = switch (vq.status()) {
                case COMPLETED -> "[✓] ";
                case AVAILABLE -> "[•] ";
                case SUSPENDED -> "[!] ";
            };
            int color = switch (vq.status()) {
                case COMPLETED -> 0xFF1F5C2E;
                case AVAILABLE -> 0xFF2B1D0E;
                case SUSPENDED -> 0xFF8B1E1E;
            };
            Component qTitle = Component.translatable("quest.nocturna." + vq.definition().id().getPath() + ".title");
            List<FormattedCharSequence> lines = this.font.split(Component.literal(prefix).append(qTitle), TEXT_WIDTH);
            String progressLine = vq.status() == QuestStatus.AVAILABLE && vq.definition().targetCount() > 1
                    ? "  (" + vq.currentProgress() + " / " + vq.definition().targetCount() + ")"
                    : null;
            int entryHeight = lines.size() * lineHeight + (progressLine != null ? lineHeight : 0) + 3;

            if (!current.isEmpty() && usedHeight + entryHeight > maxPageHeight) {
                pages.add(current);
                current = new ArrayList<>();
                usedHeight = 0;
            }
            current.add(new PreparedQuestEntry(vq, lines, progressLine, color, entryHeight));
            usedHeight += entryHeight;
        }
        if (!current.isEmpty()) {
            pages.add(current);
        }
        return pages;
    }

    private void renderQuestsPage(GuiGraphicsExtractor graphics, int left, int top, int mouseX, int mouseY) {
        this.questRowBounds.clear();
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        PlayerQuests quests = player.getData(ModAttachments.QUESTS);
        Component alignmentText = Component.translatable("karma.nocturna.alignment." + quests.getAlignment().id());
        Component karmaLine = Component.translatable("screen.nocturna.codex.karma", quests.getKarma(), alignmentText);
        int karmaX = left + TEXT_LEFT_OFFSET;
        int karmaY = top + TEXT_TOP_OFFSET;
        graphics.text(this.font, karmaLine, karmaX, karmaY, 0xFF7A4B00, false);

        List<List<PreparedQuestEntry>> pages = getQuestPages();
        int pageIdx = pages.isEmpty() ? 0 : Math.min(this.currentQuestPage, pages.size() - 1);
        List<PreparedQuestEntry> pageEntries = pages.isEmpty() ? List.of() : pages.get(pageIdx);

        int y = top + TEXT_TOP_OFFSET + 16;
        QuestRowBounds hoveredQuest = null;
        for (PreparedQuestEntry entry : pageEntries) {
            int entryTopY = y;
            int textHeight = entry.height() - 3;
            QuestRowBounds rowBounds = new QuestRowBounds(entry.quest(), left + TEXT_LEFT_OFFSET, entryTopY - 1, TEXT_WIDTH, textHeight + 1);
            this.questRowBounds.add(rowBounds);
            if (rowBounds.contains(mouseX, mouseY)) {
                hoveredQuest = rowBounds;
                graphics.fill(rowBounds.x(), rowBounds.y(), rowBounds.x() + rowBounds.width(), rowBounds.y() + rowBounds.height(), 0x22000000);
            }
            for (FormattedCharSequence line : entry.titleLines()) {
                graphics.text(this.font, line, left + TEXT_LEFT_OFFSET, y, entry.color(), false);
                y += 10;
            }
            if (entry.progressLine() != null) {
                graphics.text(this.font, entry.progressLine(), left + TEXT_LEFT_OFFSET + 4, y, entry.color(), false);
                y += 10;
            }
            y += 3;
        }

        if (pages.size() > 1) {
            Component indicator = Component.translatable("screen.nocturna.codex.page_indicator", pageIdx + 1, pages.size());
            int indicatorX = left + (BOOK_WIDTH - this.font.width(indicator)) / 2;
            graphics.text(this.font, indicator, indicatorX, top + 142, 0xFF5A3E28, false);
        }

        if (mouseX >= karmaX && mouseX <= karmaX + TEXT_WIDTH && mouseY >= karmaY - 1 && mouseY <= karmaY + 10) {
            List<Component> karmaTooltip = List.of(
                    Component.translatable("screen.nocturna.codex.karma.tooltip.title").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                    Component.translatable("screen.nocturna.codex.karma.tooltip.body").withStyle(ChatFormatting.GRAY)
            );
            graphics.setTooltipForNextFrame(this.font, karmaTooltip, java.util.Optional.empty(), mouseX, mouseY);
        } else if (hoveredQuest != null) {
            VisibleQuest vq = hoveredQuest.quest();
            List<Component> qTooltip = new ArrayList<>();
            qTooltip.add(Component.translatable("quest.nocturna." + vq.definition().id().getPath() + ".title")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            qTooltip.add(Component.translatable("quest.nocturna." + vq.definition().id().getPath() + ".desc")
                    .withStyle(ChatFormatting.GRAY));
            if (vq.definition().skillPointReward() > 0 || vq.definition().xpReward() > 0) {
                qTooltip.add(Component.literal("Reward: " + vq.definition().skillPointReward() + " SP, " + vq.definition().xpReward() + " XP")
                        .withStyle(ChatFormatting.YELLOW));
            }
            if (findUnlockedPageIndexForQuest(vq.definition().id()) >= 0) {
                qTooltip.add(Component.translatable("screen.nocturna.codex.quest.click_hint")
                        .withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC));
            }
            graphics.setTooltipForNextFrame(this.font, qTooltip, java.util.Optional.empty(), mouseX, mouseY);
        }
    }

    private int findUnlockedPageIndexForQuest(Identifier questId) {
        List<CodexPageDefinition> unlocked = getUnlockedPages();
        for (int i = 0; i < unlocked.size(); i++) {
            if (unlocked.get(i).requiredAnyQuest().contains(questId)) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (event.button() == 0 && this.activeTab == Tab.QUESTS) {
            for (QuestRowBounds row : this.questRowBounds) {
                if (row.contains(event.x(), event.y())) {
                    int pageIndex = findUnlockedPageIndexForQuest(row.quest().definition().id());
                    if (pageIndex >= 0) {
                        this.activeTab = Tab.ENTRIES;
                        this.currentPage = pageIndex;
                        updateButtons();
                        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                        return true;
                    }
                }
            }
        }
        return super.mouseClicked(event, isDoubleClick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
