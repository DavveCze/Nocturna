package cz.wolfyr.nocturna.client.gui;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerQuests;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.network.SelectHiddenPassivePayload;
import cz.wolfyr.nocturna.core.network.SwitchKarmaBranchPayload;
import cz.wolfyr.nocturna.core.quest.QuestService;
import cz.wolfyr.nocturna.core.quest.QuestVisibilityRules;
import cz.wolfyr.nocturna.core.quest.QuestVisibilityRules.QuestStatus;
import cz.wolfyr.nocturna.core.quest.QuestVisibilityRules.VisibleQuest;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.ArrayList;
import java.util.List;

/**
 * In-game guide for the Codex Lycanis with dynamic Karma & Questline tracking.
 */
public class CodexScreen extends Screen {

    private static final int TOTAL_PAGES = 4;
    private static final int QUESTS_PAGE_INDEX = 3;
    private static final int PANEL_WIDTH = 280;
    private static final int PANEL_HEIGHT = 190;

    private int currentPage = 0;
    private Button prevButton;
    private Button nextButton;
    private final List<Button> dynamicButtons = new ArrayList<>();

    public CodexScreen() {
        super(Component.translatable("screen.nocturna.codex.title"));
    }

    @Override
    protected void init() {
        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int buttonY = top + PANEL_HEIGHT - 28;

        this.prevButton = this.addRenderableWidget(
                Button.builder(Component.literal("<"), button -> {
                    if (this.currentPage > 0) {
                        this.currentPage--;
                        updateButtons();
                    }
                }).bounds(left + 14, buttonY, 24, 20).build()
        );

        this.addRenderableWidget(
                Button.builder(Component.translatable("gui.done"), button -> this.onClose())
                        .bounds(left + (PANEL_WIDTH / 2) - 40, buttonY, 80, 20)
                        .build()
        );

        this.nextButton = this.addRenderableWidget(
                Button.builder(Component.literal(">"), button -> {
                    if (this.currentPage < TOTAL_PAGES - 1) {
                        this.currentPage++;
                        updateButtons();
                    }
                }).bounds(left + PANEL_WIDTH - 38, buttonY, 24, 20).build()
        );

        updateButtons();
    }

    private void updateButtons() {
        if (this.prevButton != null) {
            this.prevButton.active = this.currentPage > 0;
        }
        if (this.nextButton != null) {
            this.nextButton.active = this.currentPage < TOTAL_PAGES - 1;
        }
        rebuildDynamicQuestButtons();
    }

    private void rebuildDynamicQuestButtons() {
        for (Button btn : this.dynamicButtons) {
            this.removeWidget(btn);
        }
        this.dynamicButtons.clear();

        if (this.currentPage != QUESTS_PAGE_INDEX) {
            return;
        }
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }

        PlayerQuests quests = player.getData(ModAttachments.QUESTS);
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        List<VisibleQuest> visible = QuestVisibilityRules.getVisibleQuests(
                trans.getArchetypeId().map(QuestService::getQuestsForArchetype).orElse(List.of()), quests
        );

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;
        int actionY = top + PANEL_HEIGHT - 64;

        boolean hasSuspended = visible.stream().anyMatch(v -> v.status() == QuestStatus.SUSPENDED);
        if (hasSuspended) {
            Button switchBtn = this.addRenderableWidget(
                    Button.builder(Component.translatable("screen.nocturna.codex.switch_branch"), b -> {
                        ClientPacketDistributor.sendToServer(SwitchKarmaBranchPayload.INSTANCE);
                        this.onClose();
                    }).bounds(left + 14, actionY, 140, 18).build()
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
            int btnX = left + 14;
            for (Identifier choice : unlockedChoices) {
                boolean selected = quests.getActiveHiddenPassive().map(choice::equals).orElse(false);
                Component label = Component.translatable("passive.nocturna." + choice.getPath() + ".name");
                Button passiveBtn = this.addRenderableWidget(
                        Button.builder(label, b -> {
                            ClientPacketDistributor.sendToServer(new SelectHiddenPassivePayload(choice));
                            this.onClose();
                        }).bounds(btnX, actionY, 120, 18).build()
                );
                passiveBtn.active = !selected;
                this.dynamicButtons.add(passiveBtn);
                btnX += 126;
            }
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        // Dark parchment-style panel
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xCC1A141E);
        graphics.outline(left, top, PANEL_WIDTH, PANEL_HEIGHT, 0xFF8C739C);

        if (this.currentPage == QUESTS_PAGE_INDEX) {
            renderQuestsPage(graphics, left, top);
        } else {
            Component pageTitle = Component.translatable("screen.nocturna.codex.page_" + (this.currentPage + 1) + ".title");
            Component pageBody = Component.translatable("screen.nocturna.codex.page_" + (this.currentPage + 1) + ".body");

            graphics.centeredText(this.font, pageTitle, left + PANEL_WIDTH / 2, top + 14, 0xFFE6D5F5);

            List<FormattedCharSequence> lines = this.font.split(pageBody, PANEL_WIDTH - 28);
            int y = top + 36;
            for (FormattedCharSequence line : lines) {
                graphics.text(this.font, line, left + 14, y, 0xFFD0C8D8, false);
                y += 11;
            }
        }

        String pageIndicator = (this.currentPage + 1) + " / " + TOTAL_PAGES;
        graphics.centeredText(this.font, pageIndicator, left + PANEL_WIDTH / 2, top + PANEL_HEIGHT - 42, 0xFF9E8FB2);
    }

    private void renderQuestsPage(GuiGraphicsExtractor graphics, int left, int top) {
        graphics.centeredText(this.font, Component.translatable("screen.nocturna.codex.quests.title"), left + PANEL_WIDTH / 2, top + 12, 0xFFE6D5F5);
        var player = Minecraft.getInstance().player;
        if (player == null) {
            return;
        }
        PlayerQuests quests = player.getData(ModAttachments.QUESTS);
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        Component alignmentText = Component.translatable("karma.nocturna.alignment." + quests.getAlignment().id());
        Component karmaLine = Component.translatable("screen.nocturna.codex.karma", quests.getKarma(), alignmentText);
        graphics.text(this.font, karmaLine, left + 14, top + 26, 0xFFE8C872, false);

        List<VisibleQuest> visible = QuestVisibilityRules.getVisibleQuests(
                trans.getArchetypeId().map(QuestService::getQuestsForArchetype).orElse(List.of()), quests
        );
        int y = top + 42;
        int startIdx = Math.max(0, visible.size() - 6);
        for (int i = startIdx; i < visible.size(); i++) {
            VisibleQuest vq = visible.get(i);
            String prefix = switch (vq.status()) {
                case COMPLETED -> "[✓] ";
                case AVAILABLE -> "[•] ";
                case SUSPENDED -> "[!] ";
            };
            int color = switch (vq.status()) {
                case COMPLETED -> 0xFF88D488;
                case AVAILABLE -> 0xFFE6D5F5;
                case SUSPENDED -> 0xFFE07070;
            };
            Component qTitle = Component.translatable("quest.nocturna." + vq.definition().id().getPath() + ".title");
            String suffix = vq.status() == QuestStatus.AVAILABLE && vq.definition().targetCount() > 1
                    ? " (" + vq.currentProgress() + "/" + vq.definition().targetCount() + ")"
                    : "";
            graphics.text(this.font, Component.literal(prefix).append(qTitle).append(suffix), left + 14, y, color, false);
            y += 12;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
