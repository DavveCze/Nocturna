package cz.wolfyr.nocturna.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import cz.wolfyr.nocturna.core.entity.WildWerewolfEntity;
import cz.wolfyr.nocturna.core.entity.WildWerewolfRules;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.npc.VillagerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.VillagerRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.resources.Identifier;

/**
 * Client renderer for {@link WildWerewolfEntity}.
 * Renders as a plain villager in {@code HUMAN} state, and as {@code Dire_form}
 * using {@link DireFormRenderer} in {@code DIRE} state.
 */
public class WildWerewolfRenderer
        extends MobRenderer<WildWerewolfEntity, WildWerewolfRenderer.WildWerewolfRenderState, VillagerModel> {

    private static final Identifier VILLAGER_TEXTURE =
            Identifier.withDefaultNamespace("textures/entity/villager/villager.png");

    public WildWerewolfRenderer(EntityRendererProvider.Context context) {
        super(context, new VillagerModel(context.bakeLayer(ModelLayers.VILLAGER)), 0.5F);
    }

    @Override
    public WildWerewolfRenderState createRenderState() {
        return new WildWerewolfRenderState();
    }

    @Override
    public void extractRenderState(WildWerewolfEntity entity, WildWerewolfRenderState state, float partialTick) {
        super.extractRenderState(entity, state, partialTick);
        state.entityId = entity.getId();
        state.direForm = entity.isDireForm();
        state.visualScale = entity.getVisualScale();
        state.variant = entity.getVariant();
        state.paleToned = entity.isPaleToned();
        state.attackTime = entity.getAttackAnim(partialTick);
    }

    @Override
    public Identifier getTextureLocation(WildWerewolfRenderState state) {
        return VILLAGER_TEXTURE;
    }

    @Override
    public void submit(
            WildWerewolfRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector nodeCollector,
            CameraRenderState cameraRenderState
    ) {
        if (!state.direForm) {
            super.submit(state, poseStack, nodeCollector, cameraRenderState);
            return;
        }

        AvatarRenderState avatarState = new AvatarRenderState();
        avatarState.id = state.entityId;
        avatarState.ageInTicks = state.ageInTicks;
        avatarState.walkAnimationSpeed = state.walkAnimationSpeed;
        avatarState.walkAnimationPos = state.walkAnimationPos;
        avatarState.attackTime = state.attackTime;
        avatarState.bodyRot = state.bodyRot;
        avatarState.yRot = state.yRot;
        avatarState.xRot = state.xRot;
        avatarState.lightCoords = state.lightCoords;
        avatarState.outlineColor = state.outlineColor;
        avatarState.hasRedOverlay = state.hasRedOverlay;
        avatarState.deathTime = state.deathTime;

        poseStack.pushPose();
        float scale = state.visualScale;
        poseStack.scale(scale, scale, scale);
        DireFormRenderer.render(
                avatarState,
                poseStack,
                nodeCollector,
                state.partialTick,
                DireFormRenderer.furTextureForVariant(state.variant, state.paleToned),
                state.variant,
                state.paleToned
        );
        poseStack.popPose();
    }

    public static class WildWerewolfRenderState extends VillagerRenderState {
        public int entityId;
        public boolean direForm;
        public float visualScale = 1.0F;
        public WildWerewolfRules.WerewolfVariant variant = WildWerewolfRules.WerewolfVariant.PALE;
        public boolean paleToned;
        public float attackTime;
    }
}
