package cz.wolfyr.nocturna.client.gui;

import cz.wolfyr.nocturna.client.gui.WerewolfPreviewRenderState.PreviewForm;
import cz.wolfyr.nocturna.core.appearance.WerewolfAppearanceOptions;
import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.attachment.PlayerWerewolfAppearance;
import cz.wolfyr.nocturna.core.network.SaveWerewolfAppearancePayload;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Client-side cosmetic appearance editor for Werewolf players.
 * Edits a local draft of {@link PlayerWerewolfAppearance} with live 3D Wolf/Dire preview
 * and only persists changes when confirmed by the server after clicking Save.
 */
public final class WerewolfAppearanceScreen extends Screen {

    public record VerticalLayout(int firstRowY, int rowSpacing, int statusY, int actionY) {}

    private static final Random RANDOM = new Random();

    private final @Nullable Screen parentScreen;
    private final WerewolfAppearanceSaveState saveState;
    private PreviewForm previewForm;

    private float previewYaw = -30.0F;
    private float previewPitch = 8.0F;
    private boolean draggingPreview = false;

    private final List<Button> selectorButtons = new ArrayList<>();

    private int panelLeft;
    private int panelTop;
    private int panelWidth;
    private int panelHeight;
    private int previewLeft;
    private int previewTop;
    private int previewRight;
    private int previewBottom;
    private int controlsLeft;
    private int controlsWidth;

    private Button wolfFormButton;
    private Button direFormButton;
    private Button saveButton;
    private Button cancelButton;
    private Button randomButton;

    public WerewolfAppearanceScreen() {
        this(null);
    }

    public WerewolfAppearanceScreen(@Nullable Screen parentScreen) {
        super(Component.translatable("screen.nocturna.appearance.title"));
        this.parentScreen = parentScreen;

        Minecraft mc = Minecraft.getInstance();
        PlayerWerewolfAppearance current = mc.player != null
                ? mc.player.getData(ModAttachments.WEREWOLF_APPEARANCE)
                : PlayerWerewolfAppearance.DEFAULT;
        this.saveState = new WerewolfAppearanceSaveState(current);

        PlayerTransformation trans = mc.player != null
                ? mc.player.getExistingDataOrNull(ModAttachments.TRANSFORMATION)
                : null;
        this.previewForm = (trans != null && trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE))
                ? PreviewForm.DIRE
                : PreviewForm.WOLF;
    }

    public static VerticalLayout computeVerticalLayout(int panelTop, int panelHeight) {
        int actionY = panelTop + panelHeight - 28;
        int statusY = actionY - 14;
        int firstRowY = panelTop + 26;
        int optionsBottomLimit = statusY - 4;
        int rowSpacing = Math.min(28, Math.max(24, (optionsBottomLimit - firstRowY) / 5));
        return new VerticalLayout(firstRowY, rowSpacing, statusY, actionY);
    }

    @Override
    protected void init() {
        super.init();
        this.selectorButtons.clear();

        this.panelWidth = Math.min(440, Math.max(300, this.width - 16));
        this.panelHeight = Math.min(248, Math.max(204, this.height - 16));
        this.panelLeft = (this.width - this.panelWidth) / 2;
        this.panelTop = (this.height - this.panelHeight) / 2;

        int leftColumnWidth = Math.max(120, (int) (this.panelWidth * 0.42F));
        this.previewLeft = this.panelLeft + 12;
        this.previewTop = this.panelTop + 48;
        this.previewRight = this.previewLeft + leftColumnWidth - 8;
        this.previewBottom = this.panelTop + this.panelHeight - 36;

        this.controlsLeft = this.previewRight + 14;
        this.controlsWidth = this.panelLeft + this.panelWidth - 12 - this.controlsLeft;

        // Form switcher above preview
        int formBtnWidth = Math.max(48, (this.previewRight - this.previewLeft - 4) / 2);
        int formBtnY = this.panelTop + 26;
        this.wolfFormButton = this.addRenderableWidget(
                Button.builder(Component.translatable("screen.nocturna.appearance.form.wolf"), b -> {
                    this.previewForm = PreviewForm.WOLF;
                    updateButtonStates();
                }).bounds(this.previewLeft, formBtnY, formBtnWidth, 18).build()
        );
        this.direFormButton = this.addRenderableWidget(
                Button.builder(Component.translatable("screen.nocturna.appearance.form.dire"), b -> {
                    this.previewForm = PreviewForm.DIRE;
                    updateButtonStates();
                }).bounds(this.previewLeft + formBtnWidth + 4, formBtnY, formBtnWidth, 18).build()
        );

        // 5 option rows on the right
        VerticalLayout layout = computeVerticalLayout(this.panelTop, this.panelHeight);
        int rowSpacing = layout.rowSpacing();
        int firstRowY = layout.firstRowY();
        addSelectorRow(firstRowY, delta ->
                setDraft(this.saveState.draftAppearance().withFur(
                        WerewolfAppearanceOptions.cycleFur(this.saveState.draftAppearance().furId(), delta)))
        );
        addSelectorRow(firstRowY + rowSpacing, delta ->
                setDraft(this.saveState.draftAppearance().withFurTint(
                        WerewolfAppearanceOptions.cycleFurTint(this.saveState.draftAppearance().furTintId(), delta)))
        );
        addSelectorRow(firstRowY + rowSpacing * 2, delta ->
                setDraft(this.saveState.draftAppearance().withPattern(
                        WerewolfAppearanceOptions.cyclePattern(this.saveState.draftAppearance().patternId(), delta)))
        );
        addSelectorRow(firstRowY + rowSpacing * 3, delta ->
                setDraft(this.saveState.draftAppearance().withPatternTint(
                        WerewolfAppearanceOptions.cyclePatternTint(this.saveState.draftAppearance().patternTintId(), delta)))
        );
        addSelectorRow(firstRowY + rowSpacing * 4, delta ->
                setDraft(this.saveState.draftAppearance().withEye(
                        WerewolfAppearanceOptions.cycleEye(this.saveState.draftAppearance().eyeId(), delta)))
        );

        // Bottom action buttons
        int actionY = layout.actionY();
        int btnGap = 6;
        int btnWidth = Math.max(54, (this.controlsWidth - btnGap * 2) / 3);
        this.randomButton = this.addRenderableWidget(
                Button.builder(Component.translatable("screen.nocturna.appearance.random"), b ->
                        setDraft(PlayerWerewolfAppearance.random(RANDOM))
                ).bounds(this.controlsLeft, actionY, btnWidth, 20).build()
        );
        this.saveButton = this.addRenderableWidget(
                Button.builder(Component.translatable("screen.nocturna.appearance.save"), b -> sendSaveRequest())
                        .bounds(this.controlsLeft + btnWidth + btnGap, actionY, btnWidth, 20)
                        .build()
        );
        this.cancelButton = this.addRenderableWidget(
                Button.builder(Component.translatable("gui.cancel"), b -> onClose())
                        .bounds(this.controlsLeft + (btnWidth + btnGap) * 2, actionY, btnWidth, 20)
                        .build()
        );

        updateButtonStates();
    }

    private void addSelectorRow(int y, java.util.function.IntConsumer onCycle) {
        int arrowW = 18;
        int arrowY = y + 8;
        this.selectorButtons.add(this.addRenderableWidget(
                Button.builder(Component.literal("<"), b -> onCycle.accept(-1))
                        .bounds(this.controlsLeft, arrowY, arrowW, 16)
                        .build()
        ));
        this.selectorButtons.add(this.addRenderableWidget(
                Button.builder(Component.literal(">"), b -> onCycle.accept(1))
                        .bounds(this.controlsLeft + this.controlsWidth - arrowW, arrowY, arrowW, 16)
                        .build()
        ));
    }

    private void setDraft(PlayerWerewolfAppearance nextDraft) {
        if (this.saveState.isSaving()) {
            return;
        }
        this.saveState.setDraft(nextDraft);
        updateButtonStates();
    }

    private void sendSaveRequest() {
        this.saveState.beginSave().ifPresent(request -> {
            updateButtonStates();
            ClientPacketDistributor.sendToServer(
                    new SaveWerewolfAppearancePayload(request.requestId(), request.appearance())
            );
        });
    }

    private void updateButtonStates() {
        if (this.wolfFormButton != null) {
            this.wolfFormButton.active = this.previewForm != PreviewForm.WOLF;
        }
        if (this.direFormButton != null) {
            this.direFormButton.active = this.previewForm != PreviewForm.DIRE;
        }
        boolean isSaving = this.saveState.isSaving();
        for (Button selectorButton : this.selectorButtons) {
            selectorButton.active = !isSaving;
        }
        if (this.saveButton != null) {
            this.saveButton.active = !isSaving;
        }
        if (this.randomButton != null) {
            this.randomButton.active = !isSaving;
        }
        if (this.cancelButton != null) {
            this.cancelButton.active = true;
        }
    }

    public static void handleServerSaveResult(long requestId, boolean accepted, String reasonCode) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen instanceof WerewolfAppearanceScreen screen) {
            screen.onSaveResult(requestId, accepted, reasonCode);
        }
    }

    private void onSaveResult(long requestId, boolean accepted, String reasonCode) {
        if (this.saveState.onSaveResult(requestId, accepted, reasonCode)) {
            updateButtonStates();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (this.saveState.tick()) {
            updateButtonStates();
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        this.extractBackground(graphics, mouseX, mouseY, partialTick);

        // Backdrop panel and 3D preview frame behind widgets
        graphics.fill(this.panelLeft, this.panelTop, this.panelLeft + this.panelWidth, this.panelTop + this.panelHeight, 0xCC1A141E);
        graphics.outline(this.panelLeft, this.panelTop, this.panelWidth, this.panelHeight, 0xFF8C739C);
        graphics.fill(this.previewLeft, this.previewTop, this.previewRight, this.previewBottom, 0xAA100C14);
        graphics.outline(this.previewLeft, this.previewTop, this.previewRight - this.previewLeft, this.previewBottom - this.previewTop, 0xFF5A496B);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        // Title
        graphics.centeredText(this.font, this.title, this.panelLeft + this.panelWidth / 2, this.panelTop + 8, 0xFFE6D5F5);

        int previewHeight = Math.max(40, this.previewBottom - this.previewTop);
        float previewScale = this.previewForm == PreviewForm.WOLF
                ? previewHeight * 0.48F
                : previewHeight * 0.30F;
        float ageTicks = Minecraft.getInstance().player != null
                ? Minecraft.getInstance().player.tickCount + partialTick
                : partialTick;

        ScreenRectangle scissor = new ScreenRectangle(
                this.previewLeft + 1,
                this.previewTop + 1,
                Math.max(1, (this.previewRight - this.previewLeft) - 2),
                Math.max(1, (this.previewBottom - this.previewTop) - 2)
        );
        PlayerWerewolfAppearance draft = this.saveState.draftAppearance();
        WerewolfPreviewRenderState.submit(
                graphics,
                new WerewolfPreviewRenderState(
                        this.previewForm,
                        draft,
                        this.previewYaw,
                        this.previewPitch,
                        ageTicks,
                        this.previewLeft + 1,
                        this.previewTop + 1,
                        this.previewRight - 1,
                        this.previewBottom - 1,
                        previewScale,
                        scissor
                )
        );

        // Drag hint below preview
        graphics.centeredText(
                this.font,
                Component.translatable("screen.nocturna.appearance.drag_hint"),
                (this.previewLeft + this.previewRight) / 2,
                this.previewBottom + 6,
                0xFFA89BB8
        );

        // Option labels and values
        VerticalLayout layout = computeVerticalLayout(this.panelTop, this.panelHeight);
        int rowSpacing = layout.rowSpacing();
        int firstRowY = layout.firstRowY();
        renderOptionRowText(graphics, firstRowY, "screen.nocturna.appearance.fur",
                WerewolfAppearanceOptions.translationKey("fur", draft.furId()));
        renderOptionRowText(graphics, firstRowY + rowSpacing, "screen.nocturna.appearance.fur_tint",
                WerewolfAppearanceOptions.translationKey("fur_tint", draft.furTintId()));
        renderOptionRowText(graphics, firstRowY + rowSpacing * 2, "screen.nocturna.appearance.pattern",
                WerewolfAppearanceOptions.translationKey("pattern", draft.patternId()));
        renderOptionRowText(graphics, firstRowY + rowSpacing * 3, "screen.nocturna.appearance.pattern_tint",
                WerewolfAppearanceOptions.translationKey("pattern_tint", draft.patternTintId()));
        renderOptionRowText(graphics, firstRowY + rowSpacing * 4, "screen.nocturna.appearance.eyes",
                WerewolfAppearanceOptions.translationKey("eyes", draft.eyeId()));

        // Status line above Save/Cancel buttons
        renderStatusLine(graphics, layout.statusY());
    }

    private void renderOptionRowText(GuiGraphicsExtractor graphics, int y, String labelKey, String valueKey) {
        int centerX = this.controlsLeft + this.controlsWidth / 2;
        graphics.centeredText(this.font, Component.translatable(labelKey), centerX, y - 2, 0xFFBFA8D4);
        graphics.centeredText(this.font, Component.translatable(valueKey), centerX, y + 12, 0xFFF2ECF8);
    }

    private void renderStatusLine(GuiGraphicsExtractor graphics, int statusY) {
        int centerX = this.controlsLeft + this.controlsWidth / 2;

        switch (this.saveState.saveStatus()) {
            case SAVING -> graphics.centeredText(
                    this.font,
                    Component.translatable("screen.nocturna.appearance.status.saving"),
                    centerX, statusY, 0xFFE5C07B
            );
            case SAVED -> graphics.centeredText(
                    this.font,
                    Component.translatable("screen.nocturna.appearance.status.saved"),
                    centerX, statusY, 0xFF7EC87E
            );
            case REJECTED -> graphics.centeredText(
                    this.font,
                    Component.translatable("screen.nocturna.appearance.status.rejected." + this.saveState.statusReasonCode()),
                    centerX, statusY, 0xFFE06C75
            );
            case IDLE -> {
                if (this.saveState.hasUnsavedChanges()) {
                    graphics.centeredText(
                            this.font,
                            Component.translatable("screen.nocturna.appearance.status.unsaved"),
                            centerX, statusY, 0xFFD0C8D8
                    );
                }
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean isDoubleClick) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT
                && event.x() >= this.previewLeft && event.x() <= this.previewRight
                && event.y() >= this.previewTop && event.y() <= this.previewBottom) {
            this.draggingPreview = true;
            return true;
        }
        return super.mouseClicked(event, isDoubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (this.draggingPreview) {
            this.previewYaw += (float) dragX * 1.5F;
            this.previewPitch = Mth.clamp(this.previewPitch - (float) dragY * 0.5F, -30.0F, 30.0F);
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == GLFW.GLFW_MOUSE_BUTTON_LEFT && this.draggingPreview) {
            this.draggingPreview = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
            this.onClose();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(this.parentScreen);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
