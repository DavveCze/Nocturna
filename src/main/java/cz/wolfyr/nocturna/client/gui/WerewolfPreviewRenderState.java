package cz.wolfyr.nocturna.client.gui;

import cz.wolfyr.nocturna.core.attachment.PlayerWerewolfAppearance;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Field;

/**
 * Picture-in-Picture render state for the isolated 3D Wolf / Dire preview in {@link WerewolfAppearanceScreen}.
 */
public record WerewolfPreviewRenderState(
        PreviewForm form,
        PlayerWerewolfAppearance appearance,
        float yawDegrees,
        float pitchDegrees,
        float ageInTicks,
        int x0,
        int y0,
        int x1,
        int y1,
        float scale,
        @Nullable ScreenRectangle scissorArea,
        @Nullable ScreenRectangle bounds
) implements PictureInPictureRenderState {

    public enum PreviewForm {
        WOLF,
        DIRE
    }

    private static final Field GUI_RENDER_STATE_FIELD = resolveGuiRenderStateField();

    public WerewolfPreviewRenderState(
            PreviewForm form,
            PlayerWerewolfAppearance appearance,
            float yawDegrees,
            float pitchDegrees,
            float ageInTicks,
            int x0,
            int y0,
            int x1,
            int y1,
            float scale,
            @Nullable ScreenRectangle scissorArea
    ) {
        this(
                form,
                appearance,
                yawDegrees,
                pitchDegrees,
                ageInTicks,
                x0,
                y0,
                x1,
                y1,
                scale,
                scissorArea,
                PictureInPictureRenderState.getBounds(x0, y0, x1, y1, scissorArea)
        );
    }

    public static void submit(GuiGraphicsExtractor graphics, WerewolfPreviewRenderState state) {
        try {
            GuiRenderState guiRenderState = (GuiRenderState) GUI_RENDER_STATE_FIELD.get(graphics);
            guiRenderState.addPicturesInPictureState(state);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Failed to submit WerewolfPreviewRenderState", e);
        }
    }

    private static Field resolveGuiRenderStateField() {
        try {
            Field field = GuiGraphicsExtractor.class.getDeclaredField("guiRenderState");
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException("Missing GuiGraphicsExtractor.guiRenderState field", e);
        }
    }
}
