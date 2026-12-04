package cz.wolfyr.nocturna.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import cz.wolfyr.nocturna.core.appearance.WerewolfAppearanceOptions;
import cz.wolfyr.nocturna.core.attachment.PlayerWerewolfAppearance;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.animal.wolf.AdultWolfModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.WolfRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Crackiness;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import org.jspecify.annotations.Nullable;

/**
 * Custom renderer for player Wolf Form.
 * Replaces humanoid player avatar rendering with vanilla AdultWolfModel,
 * custom werewolf wolf texture, held item in mouth, and wolf armor rendering.
 */
public final class WolfFormRenderer {
    public static final Identifier WOLF_TEXTURE =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "textures/entity/werewolf/wolf_form_base.png");

    private static final Identifier WOLF_ARMOR_TEXTURE =
            Identifier.withDefaultNamespace("textures/entity/equipment/wolf_body/armadillo_scute.png");
    private static final Identifier WOLF_ARMOR_OVERLAY_TEXTURE =
            Identifier.withDefaultNamespace("textures/entity/equipment/wolf_body/armadillo_scute_overlay.png");
    private static final Identifier WOLF_ARMOR_CRACK_LOW =
            Identifier.withDefaultNamespace("textures/entity/wolf/wolf_armor_crackiness_low.png");
    private static final Identifier WOLF_ARMOR_CRACK_MEDIUM =
            Identifier.withDefaultNamespace("textures/entity/wolf/wolf_armor_crackiness_medium.png");
    private static final Identifier WOLF_ARMOR_CRACK_HIGH =
            Identifier.withDefaultNamespace("textures/entity/wolf/wolf_armor_crackiness_high.png");

    private static AdultWolfModel wolfModel;
    private static ModelPart wolfHead;
    private static AdultWolfModel wolfArmorModel;

    public static AdultWolfModel getModel() {
        if (wolfModel == null) {
            ModelPart root = Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.WOLF);
            wolfModel = new AdultWolfModel(root);
            wolfHead = root.getChild("head");
        }
        return wolfModel;
    }

    private static AdultWolfModel getArmorModel() {
        if (wolfArmorModel == null) {
            ModelPart root = Minecraft.getInstance().getEntityModels().bakeLayer(ModelLayers.WOLF_ARMOR);
            wolfArmorModel = new AdultWolfModel(root);
        }
        return wolfArmorModel;
    }

    public static void setModel(AdultWolfModel model) {
        wolfModel = model;
        wolfHead = null;
    }

    public static void renderWolf(AvatarRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector) {
        renderWolf(state, PlayerWerewolfAppearance.DEFAULT, poseStack, submitNodeCollector);
    }

    public static void renderWolf(
            AvatarRenderState state,
            @Nullable PlayerWerewolfAppearance appearance,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector
    ) {
        PlayerWerewolfAppearance resolved = appearance != null ? appearance : PlayerWerewolfAppearance.DEFAULT;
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

        Identifier furTexture = WerewolfAppearanceOptions.wolfFurTexture(resolved.furId());
        int furTint = WerewolfAppearanceOptions.combineTintArgb(
                WerewolfAppearanceOptions.furColorArgb(resolved.furId()),
                WerewolfAppearanceOptions.furTintArgb(resolved.furTintId())
        );
        @Nullable Identifier patternTexture = WerewolfAppearanceOptions.wolfPatternTexture(resolved.patternId());
        int patternTint = WerewolfAppearanceOptions.patternTintArgb(resolved.patternTintId());
        Identifier eyeTexture = WerewolfAppearanceOptions.wolfEyeTexture(resolved.eyeId());
        int eyeTint = WerewolfAppearanceOptions.eyeTintArgb(resolved.eyeId());

        wolfState.texture = furTexture;

        poseStack.pushPose();

        float scale = state.scale;
        poseStack.scale(scale, scale, scale);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.bodyRot));
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.501F, 0.0F);

        model.setupAnim(wolfState);

        int overlayCoords = LivingEntityRenderer.getOverlayCoords(state, 0.0F);
        RenderType renderType = model.renderType(furTexture);
        submitNodeCollector.submitModel(
                model, wolfState, poseStack, renderType, state.lightCoords, overlayCoords, furTint, null, state.outlineColor, null
        );
        if (patternTexture != null) {
            submitNodeCollector.submitModel(
                    model, wolfState, poseStack, RenderTypes.entityTranslucent(patternTexture),
                    state.lightCoords, overlayCoords, patternTint, null, state.outlineColor, null
            );
        }
        submitNodeCollector.submitModel(
                model, wolfState, poseStack, RenderTypes.eyes(eyeTexture),
                state.lightCoords, OverlayTexture.NO_OVERLAY, eyeTint, null, state.outlineColor, null
        );

        renderWolfArmor(state, wolfState, poseStack, submitNodeCollector, overlayCoords);
        renderHeldItemInMouth(state, poseStack, submitNodeCollector, overlayCoords);

        poseStack.popPose();
    }

    /**
     * Renders an isolated neutral Wolf Form preview for GUI screens without touching
     * world entity state, player attachments, or held/armor equipment.
     */
    public static void renderPreview(
            PlayerWerewolfAppearance appearance,
            float ageInTicks,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector
    ) {
        PlayerWerewolfAppearance resolved = appearance != null ? appearance : PlayerWerewolfAppearance.DEFAULT;
        AdultWolfModel model = getModel();

        WolfRenderState wolfState = new WolfRenderState();
        wolfState.ageInTicks = ageInTicks;
        wolfState.scale = 1.0F;
        wolfState.ageScale = 1.0F;
        final int fullBright = 0x00F000F0;
        wolfState.lightCoords = fullBright;
        wolfState.tailAngle = (float) (Math.PI / 5);

        Identifier furTexture = WerewolfAppearanceOptions.wolfFurTexture(resolved.furId());
        int furTint = WerewolfAppearanceOptions.combineTintArgb(
                WerewolfAppearanceOptions.furColorArgb(resolved.furId()),
                WerewolfAppearanceOptions.furTintArgb(resolved.furTintId())
        );
        @Nullable Identifier patternTexture = WerewolfAppearanceOptions.wolfPatternTexture(resolved.patternId());
        int patternTint = WerewolfAppearanceOptions.patternTintArgb(resolved.patternTintId());
        Identifier eyeTexture = WerewolfAppearanceOptions.wolfEyeTexture(resolved.eyeId());
        int eyeTint = WerewolfAppearanceOptions.eyeTintArgb(resolved.eyeId());
        wolfState.texture = furTexture;

        poseStack.pushPose();
        poseStack.scale(-1.0F, -1.0F, 1.0F);
        poseStack.translate(0.0F, -1.501F, 0.0F);

        model.setupAnim(wolfState);

        submitNodeCollector.submitModel(
                model, wolfState, poseStack, model.renderType(furTexture),
                fullBright, OverlayTexture.NO_OVERLAY, furTint, null, 0, null
        );
        if (patternTexture != null) {
            submitNodeCollector.submitModel(
                    model, wolfState, poseStack, RenderTypes.entityTranslucent(patternTexture),
                    fullBright, OverlayTexture.NO_OVERLAY, patternTint, null, 0, null
            );
        }
        submitNodeCollector.submitModel(
                model, wolfState, poseStack, RenderTypes.eyes(eyeTexture),
                fullBright, OverlayTexture.NO_OVERLAY, eyeTint, null, 0, null
        );

        poseStack.popPose();
    }

    private static void renderHeldItemInMouth(
            AvatarRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int overlayCoords
    ) {
        ItemStackRenderState heldItem = state.getMainHandItemState();
        if (heldItem.isEmpty() || wolfHead == null) {
            return;
        }

        poseStack.pushPose();
        wolfHead.translateAndRotate(poseStack);
        // Position item in the wolf's snout, oriented horizontally like FoxHeldItemLayer
        poseStack.translate(0.0F, 0.12F, -0.38F);
        poseStack.mulPose(Axis.XP.rotationDegrees(90.0F));
        poseStack.mulPose(Axis.ZP.rotationDegrees(180.0F));
        poseStack.scale(0.55F, 0.55F, 0.55F);

        heldItem.submit(poseStack, submitNodeCollector, state.lightCoords, overlayCoords, state.outlineColor);
        poseStack.popPose();
    }

    private static void renderWolfArmor(
            AvatarRenderState state,
            WolfRenderState wolfState,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            int overlayCoords
    ) {
        ItemStack chest = state.chestEquipment;
        if (chest.isEmpty() || !chest.is(Items.WOLF_ARMOR)) {
            return;
        }

        AdultWolfModel armorModel = getArmorModel();
        armorModel.setupAnim(wolfState);

        RenderType baseType = armorModel.renderType(WOLF_ARMOR_TEXTURE);
        submitNodeCollector.submitModel(
                armorModel, wolfState, poseStack, baseType, state.lightCoords, overlayCoords, -1, null, state.outlineColor, null
        );

        DyedItemColor dyedColor = chest.get(DataComponents.DYED_COLOR);
        if (dyedColor != null) {
            int color = dyedColor.rgb() | 0xFF000000;
            RenderType overlayType = armorModel.renderType(WOLF_ARMOR_OVERLAY_TEXTURE);
            submitNodeCollector.submitModel(
                    armorModel, wolfState, poseStack, overlayType, state.lightCoords, overlayCoords, color, null, state.outlineColor, null
            );
        }

        Crackiness.Level crackLevel = Crackiness.WOLF_ARMOR.byDamage(chest);
        Identifier crackTexture = switch (crackLevel) {
            case LOW -> WOLF_ARMOR_CRACK_LOW;
            case MEDIUM -> WOLF_ARMOR_CRACK_MEDIUM;
            case HIGH -> WOLF_ARMOR_CRACK_HIGH;
            case NONE -> null;
        };
        if (crackTexture != null) {
            RenderType crackType = armorModel.renderType(crackTexture);
            submitNodeCollector.submitModel(
                    armorModel, wolfState, poseStack, crackType, state.lightCoords, overlayCoords, -1, null, state.outlineColor, null
            );
        }
    }

    private WolfFormRenderer() {}
}
