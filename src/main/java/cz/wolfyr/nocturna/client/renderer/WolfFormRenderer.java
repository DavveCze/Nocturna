package cz.wolfyr.nocturna.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.animal.wolf.AdultWolfModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Pose;

/**
 * Custom renderer for player Wolf Form.
 * Replaces humanoid player avatar rendering with vanilla AdultWolfModel
 * and our custom werewolf wolf texture.
 */
public final class WolfFormRenderer {
    public static final Identifier WOLF_TEXTURE =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "textures/entity/werewolf/wolf_form.png");

    private static AdultWolfModel wolfModel;

    public static AdultWolfModel getModel() {
        if (wolfModel == null) {
            ModelPart root = Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.WOLF);
            wolfModel = new AdultWolfModel(root);
        }
        return wolfModel;
    }

    public static void setModel(AdultWolfModel model) {
        wolfModel = model;
    }

    public static void renderWolf(AvatarRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        AdultWolfModel model = getModel();

        WolfRenderState wolfState = new WolfRenderState();
        wolfState.bodyRot = state.bodyRot;
        wolfState.yRot = state.yRot;
        wolfState.xRot = state.xRot;
        wolfState.walkAnimationPos = state.walkAnimationPos;
        wolfState.walkAnimationSpeed = state.walkAnimationSpeed;
        wolfState.scale = state.scale;
        wolfState.ageScale = state.ageScale;
        wolfState.lightCoords = state.lightCoords;
        wolfState.outlineColor = state.outlineColor;
        wolfState.tailAngle = (float) (Math.PI / 5);
        wolfState.isAngry = false;
        wolfState.isSitting = state.hasPose(Pose.CROUCHING) || state.hasPose(Pose.SITTING);
        wolfState.texture = WOLF_TEXTURE;

        poseStack.pushPose();

        float scale = state.scale;
        poseStack.scale(scale, scale, scale);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.bodyRot));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.501F, 0.0F);

        model.setupAnim(wolfState);

        int overlayCoords = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
        RenderType renderType = model.renderType(WOLF_TEXTURE);
        submitNodeCollector.submitModel(
                model, wolfState, poseStack, renderType, state.lightCoords, overlayCoords, -1, null, state.outlineColor, null
        );

        poseStack.popPose();
    }

    private WolfFormRenderer() {}
}
