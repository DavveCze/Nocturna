package cz.wolfyr.nocturna.client.gui;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import cz.wolfyr.nocturna.client.renderer.DireFormRenderer;
import cz.wolfyr.nocturna.client.renderer.WolfFormRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.SubmitNodeStorage;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import org.joml.Quaternionf;

/**
 * Dedicated Picture-in-Picture renderer for {@link WerewolfPreviewRenderState}.
 * Renders Wolf and Dire forms in complete isolation from world entities and player attachments.
 */
public final class WerewolfPreviewRenderer extends PictureInPictureRenderer<WerewolfPreviewRenderState> {

    public WerewolfPreviewRenderer(MultiBufferSource.BufferSource bufferSource) {
        super(bufferSource);
    }

    @Override
    public Class<WerewolfPreviewRenderState> getRenderStateClass() {
        return WerewolfPreviewRenderState.class;
    }

    @Override
    protected float getTranslateY(int height, int guiScale) {
        return height / 2.0F;
    }

    @Override
    protected String getTextureLabel() {
        return "nocturna_werewolf_preview";
    }

    @Override
    protected void renderToTexture(WerewolfPreviewRenderState state, PoseStack poseStack) {
        Minecraft mc = Minecraft.getInstance();
        mc.gameRenderer.getLighting().setupFor(Lighting.Entry.ENTITY_IN_UI);

        poseStack.pushPose();
        if (state.form() == WerewolfPreviewRenderState.PreviewForm.WOLF) {
            poseStack.translate(0.0F, 0.45F, 0.0F);
        } else {
            poseStack.translate(0.0F, 1.15F, 0.0F);
        }
        poseStack.mulPose(new Quaternionf().rotateZ((float) Math.PI));
        poseStack.mulPose(Axis.XP.rotationDegrees(state.pitchDegrees()));
        poseStack.mulPose(Axis.YP.rotationDegrees(state.yawDegrees()));

        FeatureRenderDispatcher featureDispatcher = mc.gameRenderer.getFeatureRenderDispatcher();
        SubmitNodeStorage submitStorage = featureDispatcher.getSubmitNodeStorage();

        if (state.form() == WerewolfPreviewRenderState.PreviewForm.WOLF) {
            WolfFormRenderer.renderPreview(state.appearance(), state.ageInTicks(), poseStack, submitStorage);
        } else {
            DireFormRenderer.renderPreview(state.appearance(), state.ageInTicks(), poseStack, submitStorage);
        }

        featureDispatcher.renderAllFeatures();
        poseStack.popPose();
    }
}
