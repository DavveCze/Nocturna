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
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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

    private Button questsTabButton;
    private Button entriesTabButton;
    private Button prevButton;
    private Button nextButton;
    private Button appearanceButton;
    private final List<Button> dynamicButtons = new ArrayList<>();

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

        this.questsTabButton = this.addRenderableWidget(
                Button.builder(Component.translatable("screen.nocturna.codex.tab.quests"), button -> {
                    this.activeTab = Tab.QUESTS;
                    updateButtons();
                }).bounds(left, tabY, 70, 18).build()
        );

        this.entriesTabButton = this.addRenderableWidget(
                Button.builder(Component.translatable("screen.nocturna.codex.tab.entries"), button -> {
                    this.activeTab = Tab.ENTRIES;
                    updateButtons();
                }).bounds(left + 76, tabY, 70, 18).build()
        );

        this.prevButton = this.addRenderableWidget(
                new PageButton(left + TEXT_LEFT_OFFSET, pageButtonY, false, button -> {
                    if (this.currentPage > 0) {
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
                    List<CodexPageDefinition> unlocked = getUnlockedPages();
                    if (this.currentPage < unlocked.size() - 1) {
                        this.currentPage++;
                        updateButtons();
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

        if (this.prevButton != null) {
            this.prevButton.visible = entriesActive;
            this.prevButton.active = entriesActive && this.currentPage > 0;
        }
        if (this.nextButton != null) {
            this.nextButton.visible = entriesActive;
            this.nextButton.active = entriesActive && this.currentPage < unlocked.size() - 1;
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
            renderQuestsPage(graphics, left, top);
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

    private void renderQuestsPage(GuiGraphicsExtractor graphics, int left, int top) {
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        PlayerQuests quests = player.getData(ModAttachments.QUESTS);
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        Component alignmentText = Component.translatable("karma.nocturna.alignment." + quests.getAlignment().id());
        Component karmaLine = Component.translatable("screen.nocturna.codex.karma", quests.getKarma(), alignmentText);
        graphics.text(this.font, karmaLine, left + TEXT_LEFT_OFFSET, top + TEXT_TOP_OFFSET, 0xFF7A4B00, false);

        List<VisibleQuest> visible = QuestVisibilityRules.getVisibleQuests(
                resolveQuestsForDisplay(trans, quests), quests
        );
        int y = top + TEXT_TOP_OFFSET + 16;
        int startIdx = Math.max(0, visible.size() - 6);
        for (int i = startIdx; i < visible.size(); i++) {
            VisibleQuest vq = visible.get(i);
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
            String suffix = vq.status() == QuestStatus.AVAILABLE && vq.definition().targetCount() > 1
                    ? " (" + vq.currentProgress() + "/" + vq.definition().targetCount() + ")"
                    : "";
            graphics.text(this.font, Component.literal(prefix).append(qTitle).append(suffix), left + TEXT_LEFT_OFFSET, y, color, false);
            y += 12;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
