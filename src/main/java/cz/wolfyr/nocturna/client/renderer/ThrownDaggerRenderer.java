package cz.wolfyr.nocturna.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import cz.wolfyr.nocturna.core.entity.ThrownDaggerEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;

/**
 * Renders a {@link ThrownDaggerEntity} using its actual {@link net.minecraft.world.item.ItemStack}
 * oriented along the projectile's flight direction.
 */
public class ThrownDaggerRenderer extends ThrownItemRenderer<ThrownDaggerEntity> {

    public ThrownDaggerRenderer(EntityRendererProvider.Context context) {
        super(context, 1.0F, false);
    }

    @Override
    public ThrownDaggerRenderState createRenderState() {
        return new ThrownDaggerRenderState();
    }

    @Override
    public void extractRenderState(ThrownDaggerEntity entity, ThrownItemRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        if (state instanceof ThrownDaggerRenderState daggerState) {
            daggerState.yRot = entity.getYRot(partialTick);
            daggerState.xRot = entity.getXRot(partialTick);
        }
    }

    @Override
    public void submit(
            ThrownItemRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector collector,
            CameraRenderState cameraState
    ) {
        poseStack.pushPose();
        if (state instanceof ThrownDaggerRenderState daggerState) {
            poseStack.mulPose(Axis.YP.rotationDegrees(daggerState.yRot - 90.0F));
            poseStack.mulPose(Axis.ZP.rotationDegrees(daggerState.xRot));
        }
        super.submit(state, poseStack, collector, cameraState);
        poseStack.popPose();
    }

    public static class ThrownDaggerRenderState extends ThrownItemRenderState {
        public float yRot;
        public float xRot;
    }
}
