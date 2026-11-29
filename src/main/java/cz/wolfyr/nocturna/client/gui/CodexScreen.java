package cz.wolfyr.nocturna.client.gui;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * Lightweight 3-page in-game guide for the Codex Lycanis.
 */
public class CodexScreen extends Screen {

    private static final int TOTAL_PAGES = 3;
    private static final int PANEL_WIDTH = 280;
    private static final int PANEL_HEIGHT = 190;

    private int currentPage = 0;
    private Button prevButton;
    private Button nextButton;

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
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        int left = (this.width - PANEL_WIDTH) / 2;
        int top = (this.height - PANEL_HEIGHT) / 2;

        // Dark parchment-style panel
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xCC1A141E);
        graphics.outline(left, top, PANEL_WIDTH, PANEL_HEIGHT, 0xFF8C739C);

        Component pageTitle = Component.translatable("screen.nocturna.codex.page_" + (this.currentPage + 1) + ".title");
        Component pageBody = Component.translatable("screen.nocturna.codex.page_" + (this.currentPage + 1) + ".body");

        graphics.centeredText(this.font, pageTitle, left + PANEL_WIDTH / 2, top + 14, 0xFFE6D5F5);

        List<FormattedCharSequence> lines = this.font.split(pageBody, PANEL_WIDTH - 28);
        int y = top + 36;
        for (FormattedCharSequence line : lines) {
            graphics.text(this.font, line, left + 14, y, 0xFFD0C8D8, false);
            y += 11;
        }

        String pageIndicator = (this.currentPage + 1) + " / " + TOTAL_PAGES;
        graphics.centeredText(this.font, pageIndicator, left + PANEL_WIDTH / 2, top + PANEL_HEIGHT - 42, 0xFF9E8FB2);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
