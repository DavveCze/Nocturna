package cz.wolfyr.nocturna.client.renderer;

import com.geckolib.constant.DataTickets;
import com.geckolib.constant.dataticket.DataTicket;
import com.geckolib.renderer.GeoObjectRenderer;
import com.geckolib.renderer.base.BoneSnapshots;
import com.geckolib.renderer.base.GeoRenderState;
import com.geckolib.renderer.base.RenderPassInfo;
import com.geckolib.renderer.layer.builtin.TextureLayerGeoLayer;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import cz.wolfyr.nocturna.core.appearance.WerewolfAppearanceOptions;
import cz.wolfyr.nocturna.core.attachment.PlayerWerewolfAppearance;
import cz.wolfyr.nocturna.core.entity.WildWerewolfRules;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import org.jspecify.annotations.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Custom GeckoLib renderer for player Dire Form.
 * Replaces vanilla player rendering in RenderPlayerEvent.Pre with the 3D werewolf_beast model and animations.
 */
public class DireFormRenderer extends GeoObjectRenderer<DireFormAnimatable, AvatarRenderState, GeoRenderState.Impl> {
    public static final DataTicket<Boolean> IS_AWARE = DataTicket.create("is_aware", Boolean.class);
    public static final DataTicket<Boolean> IS_HOWLING = DataTicket.create("is_howling", Boolean.class);
    public static final DataTicket<Boolean> IS_DEAD = DataTicket.create("dire_is_dead", Boolean.class);
    public static final DataTicket<Boolean> ATTACK_IS_BITE = DataTicket.create("dire_attack_is_bite", Boolean.class);
    public static final DataTicket<Integer> ATTACK_TRIGGER_SEQ = DataTicket.create("dire_attack_trigger_seq", Integer.class);
    public static final DataTicket<Identifier> PATTERN_TEXTURE = DataTicket.create("dire_pattern_texture", Identifier.class);
    public static final DataTicket<Identifier> EYES_TEXTURE = DataTicket.create("dire_eyes_texture", Identifier.class);
    public static final DataTicket<Integer> PATTERN_TINT = DataTicket.create("dire_pattern_tint", Integer.class);
    public static final DataTicket<Integer> EYES_TINT = DataTicket.create("dire_eyes_tint", Integer.class);

    private static final Identifier BASE_FUR_TEXTURE = tex("werewolf_beast_base");
    private static final Identifier BASE_EYES_TEXTURE = tex("werewolf_beast_eyes_base");
    private static final Identifier TEETH_TEXTURE = tex("werewolf_beast_teeth");

    private static final Identifier[] PATTERN_VARIANTS = {
            null,
            tex("werewolf_beast_pattern_underbelly"),
            tex("werewolf_beast_pattern_dorsal_stripe"),
            tex("werewolf_beast_pattern_socks"),
            tex("werewolf_beast_pattern_brindle"),
            tex("werewolf_beast_pattern_dappled"),
            tex("werewolf_beast_pattern_mask")
    };

    private static final int[] NPC_EYE_TINTS = {
            0xFFFFD83B,
            0xFF4FB3FF,
            0xFF5CE66E,
            0xFFFF3838,
            0xFFFF8C24,
            0xFFB85CFF,
            0xFFFFFFFF
    };

    private static final int[] FUR_TINTS = {
            0xFFFDF8F2,
            0xFFF5ECE0,
            0xFFEFE6DC,
            0xFFF2F5FA,
            0xFFE8EEF5,
            0xFFEDEBE8,
            0xFFF8EFE6,
            0xFFE4E9F0
    };

    private static final int[] PATTERN_TINTS = {
            0xFFFFFBF5,
            0xFFEADBC8,
            0xFFD6C7B8,
            0xFFD4DEE8,
            0xFFC8D2DC,
            0xFFE6D5C3,
            0xFFDCD8D2,
            0xFFF4EAE0,
            0xFFCFC8C0
    };

    private static final float VARIANT_TINT_BLEND = 0.40F;
    private static final float PALE_TONED_VARIANT_BLEND = 0.65F;

    private static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "textures/entity/werewolf/" + name + ".png");
    }

    private static final int PREVIEW_ENTITY_ID = -1000;

    private static final Map<Integer, Integer> activeHowls = new ConcurrentHashMap<>();
    private static final Map<Integer, Integer> activeAware = new ConcurrentHashMap<>();
    private static final Map<Integer, AttackState> activeAttacks = new ConcurrentHashMap<>();

    public record AttackSnapshot(boolean active, boolean bite, int triggerSeq) {
        public static final AttackSnapshot INACTIVE = new AttackSnapshot(false, false, 0);
    }

    private static final class AttackState {
        int remainingTicks;
        boolean bite;
        boolean wasSwinging;
        float lastAttackTime;
        int triggerSeq;
    }
    private static final ThreadLocal<@Nullable Identifier> FUR_OVERRIDE = new ThreadLocal<>();
    private static final ThreadLocal<WildWerewolfRules.@Nullable WerewolfVariant> VARIANT_OVERRIDE = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> PALE_TONED_OVERRIDE = new ThreadLocal<>();
    private static final ThreadLocal<@Nullable PlayerWerewolfAppearance> APPEARANCE_OVERRIDE = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> PREVIEW_MODE = new ThreadLocal<>();

    private static DireFormRenderer instance;

    public static DireFormRenderer getInstance() {
        if (instance == null) {
            instance = new DireFormRenderer();
        }
        return instance;
    }

    public static void triggerHowl(int entityId, int durationTicks) {
        activeHowls.put(entityId, durationTicks);
    }

    public static void tickActiveHowls() {
        activeHowls.replaceAll((id, ticks) -> ticks - 1);
        activeHowls.values().removeIf(ticks -> ticks <= 0);
    }

    public static void triggerAware(int entityId, int durationTicks) {
        activeAware.put(entityId, durationTicks);
    }

    public static void tickActiveAware() {
        activeAware.replaceAll((id, ticks) -> ticks - 1);
        activeAware.values().removeIf(ticks -> ticks <= 0);
    }

    public static AttackSnapshot updateAttackState(int entityId, boolean isDead, float attackTime, boolean isCrouching) {
        if (isDead) {
            activeAttacks.remove(entityId);
            return AttackSnapshot.INACTIVE;
        }
        boolean swingingNow = Float.isFinite(attackTime) && attackTime > 0.0F;
        AttackState updated = activeAttacks.compute(entityId, (id, current) -> {
            if (!swingingNow) {
                if (current == null) {
                    return null;
                }
                current.wasSwinging = false;
                current.lastAttackTime = 0.0F;
                return current.remainingTicks <= 0 ? null : current;
            }
            if (current == null) {
                AttackState next = new AttackState();
                next.remainingTicks = DireFormAnimatable.attackDurationTicks(isCrouching);
                next.bite = isCrouching;
                next.wasSwinging = true;
                next.lastAttackTime = attackTime;
                next.triggerSeq = 1;
                return next;
            }
            boolean risingEdge = !current.wasSwinging || attackTime < current.lastAttackTime;
            if (risingEdge && current.remainingTicks <= 0) {
                current.remainingTicks = DireFormAnimatable.attackDurationTicks(isCrouching);
                current.bite = isCrouching;
                current.triggerSeq++;
            }
            current.wasSwinging = true;
            current.lastAttackTime = attackTime;
            return current;
        });
        if (updated != null && updated.remainingTicks > 0) {
            return new AttackSnapshot(true, updated.bite, updated.triggerSeq);
        }
        return AttackSnapshot.INACTIVE;
    }

    public static void tickActiveAttacks() {
        for (Integer entityId : activeAttacks.keySet()) {
            activeAttacks.computeIfPresent(entityId, (id, state) -> {
                if (state.remainingTicks > 0) {
                    state.remainingTicks--;
                }
                return (state.remainingTicks <= 0 && !state.wasSwinging) ? null : state;
            });
        }
    }

    public static void clearEntityState(int entityId) {
        activeHowls.remove(entityId);
        activeAware.remove(entityId);
        activeAttacks.remove(entityId);
    }

    public static Identifier furTextureForVariant(WildWerewolfRules.WerewolfVariant variant) {
        return furTextureForVariant(variant, false);
    }

    public static Identifier furTextureForVariant(WildWerewolfRules.WerewolfVariant variant, boolean paleToned) {
        return BASE_FUR_TEXTURE;
    }

    /**
     * Computes a deterministic, subtle natural ARGB tint for the base fur layer.
     */
    public static int furTint(int entityId) {
        return furTint(entityId, null);
    }

    /**
     * Computes a deterministic, subtle natural ARGB tint for the base fur layer,
     * optionally incorporating a {@link WildWerewolfRules.WerewolfVariant} tint.
     */
    public static int furTint(int entityId, WildWerewolfRules.@Nullable WerewolfVariant variant) {
        return furTint(entityId, variant, false);
    }

    /**
     * Computes a deterministic, subtle natural ARGB tint for the base fur layer,
     * optionally incorporating a {@link WildWerewolfRules.WerewolfVariant} tint
     * (and toning it towards {@code PALE} when {@code paleToned} is set).
     */
    public static int furTint(int entityId, WildWerewolfRules.@Nullable WerewolfVariant variant, boolean paleToned) {
        int hash = mixHash(entityId ^ 0x13579BDF);
        int baseTint = FUR_TINTS[Math.floorMod(hash, FUR_TINTS.length)];
        if (variant == null) {
            return baseTint;
        }
        if (paleToned) {
            int paleWashedVariant = lerpRgb(
                    WildWerewolfRules.WerewolfVariant.PALE.tintRgb(),
                    variant.tintRgb(),
                    PALE_TONED_VARIANT_BLEND
            );
            return lerpRgb(baseTint, paleWashedVariant, VARIANT_TINT_BLEND);
        }
        return lerpRgb(baseTint, variant.tintRgb(), VARIANT_TINT_BLEND);
    }

    /**
     * Computes a deterministic, subtle natural ARGB tint for the pattern overlay layer,
     * independent of {@link #furTint(int)}.
     */
    public static int patternTint(int entityId) {
        int hash = mixHash(entityId ^ 0x2468ACE0);
        return PATTERN_TINTS[Math.floorMod(hash, PATTERN_TINTS.length)];
    }

    private static int mixHash(int x) {
        x ^= x >>> 16;
        x *= 0x7FEB352D;
        x ^= x >>> 15;
        x *= 0x846CA68B;
        x ^= x >>> 16;
        return x;
    }

    private static int lerpRgb(int argbA, int rgbB, float t) {
        int rA = (argbA >>> 16) & 0xFF;
        int gA = (argbA >>> 8) & 0xFF;
        int bA = argbA & 0xFF;

        int rB = (rgbB >>> 16) & 0xFF;
        int gB = (rgbB >>> 8) & 0xFF;
        int bB = rgbB & 0xFF;

        int r = Math.round(rA + (rB - rA) * t);
        int g = Math.round(gA + (gB - gA) * t);
        int b = Math.round(bA + (bB - bA) * t);
        return 0xFF000000 | (r << 16) | (g << 8) | b;
    }

    public DireFormRenderer() {
        super(new DireFormModel());
        // Pattern textures use smooth translucency (alpha 145..185); armorTranslucent provides
        // BlendFunction.TRANSLUCENT with LayeringTransform.VIEW_OFFSET_Z_LAYERING to prevent Z-fighting.
        withRenderLayer(new TextureLayerGeoLayer<>(this, DireFormModel.TEXTURE, RenderTypes::armorTranslucent) {
            @Override
            protected Identifier getTextureResource(GeoRenderState.Impl renderState) {
                return renderState.getGeckolibData(PATTERN_TEXTURE);
            }

            @Override
            public void submitRenderTask(RenderPassInfo<GeoRenderState.Impl> renderPassInfo, SubmitNodeCollector submitNodeCollector) {
                if (renderPassInfo.renderState().getGeckolibData(PATTERN_TEXTURE) != null) {
                    int previousColor = renderPassInfo.renderColor();
                    int patternTint = renderPassInfo.renderState().getOrDefaultGeckolibData(PATTERN_TINT, 0xFFFFFFFF);
                    renderPassInfo.renderState().addGeckolibData(DataTickets.RENDER_COLOR, patternTint);
                    try {
                        super.submitRenderTask(renderPassInfo, submitNodeCollector);
                    } finally {
                        renderPassInfo.renderState().addGeckolibData(DataTickets.RENDER_COLOR, previousColor);
                    }
                }
            }
        });
        withRenderLayer(new TextureLayerGeoLayer<>(this, TEETH_TEXTURE, RenderTypes::entityCutout) {
            @Override
            public void submitRenderTask(RenderPassInfo<GeoRenderState.Impl> renderPassInfo, SubmitNodeCollector submitNodeCollector) {
                if (Minecraft.getInstance().getResourceManager().getResource(TEETH_TEXTURE).isPresent()) {
                    int previousColor = renderPassInfo.renderColor();
                    renderPassInfo.renderState().addGeckolibData(DataTickets.RENDER_COLOR, 0xFFFFFFFF);
                    try {
                        super.submitRenderTask(renderPassInfo, submitNodeCollector);
                    } finally {
                        renderPassInfo.renderState().addGeckolibData(DataTickets.RENDER_COLOR, previousColor);
                    }
                }
            }
        });
        withRenderLayer(new TextureLayerGeoLayer<>(this, DireFormModel.TEXTURE, RenderTypes::eyes) {
            @Override
            protected Identifier getTextureResource(GeoRenderState.Impl renderState) {
                return renderState.getGeckolibData(EYES_TEXTURE);
            }

            @Override
            public void submitRenderTask(RenderPassInfo<GeoRenderState.Impl> renderPassInfo, SubmitNodeCollector submitNodeCollector) {
                if (renderPassInfo.renderState().getGeckolibData(EYES_TEXTURE) != null) {
                    int previousColor = renderPassInfo.renderColor();
                    int previousOverlay = renderPassInfo.packedOverlay();
                    int eyesTint = renderPassInfo.renderState().getOrDefaultGeckolibData(EYES_TINT, 0xFFFFFFFF);
                    renderPassInfo.renderState().addGeckolibData(DataTickets.RENDER_COLOR, eyesTint);
                    renderPassInfo.renderState().addGeckolibData(DataTickets.PACKED_OVERLAY, OverlayTexture.NO_OVERLAY);
                    try {
                        super.submitRenderTask(renderPassInfo, submitNodeCollector);
                    } finally {
                        renderPassInfo.renderState().addGeckolibData(DataTickets.RENDER_COLOR, previousColor);
                        renderPassInfo.renderState().addGeckolibData(DataTickets.PACKED_OVERLAY, previousOverlay);
                    }
                }
            }
        });
    }

    @Override
    public int getRenderColor(DireFormAnimatable animatable, @Nullable AvatarRenderState state, float partialTick) {
        if (state == null) {
            return 0xFFFFFFFF;
        }
        PlayerWerewolfAppearance appearance = APPEARANCE_OVERRIDE.get();
        if (appearance != null) {
            return WerewolfAppearanceOptions.combineTintArgb(
                    WerewolfAppearanceOptions.furColorArgb(appearance.furId()),
                    WerewolfAppearanceOptions.furTintArgb(appearance.furTintId())
            );
        }
        return furTint(state.id, VARIANT_OVERRIDE.get(), Boolean.TRUE.equals(PALE_TONED_OVERRIDE.get()));
    }

    @Override
    public int getPackedOverlay(DireFormAnimatable animatable, @Nullable AvatarRenderState state, float u, float partialTick) {
        if (state == null) {
            return OverlayTexture.NO_OVERLAY;
        }
        return packedOverlayFor(state.hasRedOverlay);
    }

    public static int packedOverlayFor(boolean hasRedOverlay) {
        return OverlayTexture.pack(OverlayTexture.u(0.0F), OverlayTexture.v(hasRedOverlay));
    }

    public static boolean isDeadState(float deathTime) {
        return Float.isFinite(deathTime) && deathTime > 0.0F;
    }

    /**
     * Computes vanilla-like death lay-down rotation in degrees (0..90), clamped and NaN-safe.
     */
    public static float deathRotationDegrees(float deathTime) {
        if (!isDeadState(deathTime)) {
            return 0.0F;
        }
        float progress = Math.max(0.0F, (deathTime - 1.0F) / 20.0F * 1.6F);
        float factor = Mth.clamp(Mth.sqrt(progress), 0.0F, 1.0F);
        return factor * 90.0F;
    }

    @Override
    public long getInstanceId(DireFormAnimatable animatable, AvatarRenderState state) {
        return state != null ? state.id : 0L;
    }

    @Override
    public void addRenderData(DireFormAnimatable animatable, AvatarRenderState state, GeoRenderState.Impl renderState, float partialTick) {
        super.addRenderData(animatable, state, renderState, partialTick);
        if (state != null) {
            boolean isPreview = Boolean.TRUE.equals(PREVIEW_MODE.get());
            boolean isDead = !isPreview && isDeadState(state.deathTime);
            boolean isMoving = !isPreview && !isDead && state.walkAnimationSpeed > 0.05F;
            boolean isCrouching = !isPreview && !isDead && state.hasPose(Pose.CROUCHING);
            AttackSnapshot attackSnapshot = isPreview
                    ? AttackSnapshot.INACTIVE
                    : updateAttackState((int) state.id, isDead, state.attackTime, isCrouching);
            boolean isAttacking = attackSnapshot.active();
            boolean isHowling = !isPreview && !isDead && activeHowls.getOrDefault((int) state.id, 0) > 0;
            boolean isAware = !isPreview && !isDead && activeAware.getOrDefault((int) state.id, 0) > 0;
            boolean isSprinting = false;
            if (!isPreview && !isDead) {
                Minecraft mc = Minecraft.getInstance();
                if (mc.level != null) {
                    Entity entity = mc.level.getEntity((int) state.id);
                    if (entity instanceof LivingEntity living) {
                        isSprinting = living.isSprinting();
                    }
                }
            }

            renderState.addGeckolibData(IS_DEAD, isDead);
            renderState.addGeckolibData(DataTickets.IS_MOVING, isMoving);
            renderState.addGeckolibData(DataTickets.SPRINTING, isSprinting);
            renderState.addGeckolibData(DataTickets.IS_CROUCHING, isCrouching);
            renderState.addGeckolibData(DataTickets.SWINGING_ARM, isAttacking);
            renderState.addGeckolibData(ATTACK_IS_BITE, attackSnapshot.bite());
            renderState.addGeckolibData(ATTACK_TRIGGER_SEQ, attackSnapshot.triggerSeq());
            renderState.addGeckolibData(DataTickets.ENTITY_BODY_YAW, state.bodyRot);
            renderState.addGeckolibData(DataTickets.ENTITY_YAW, state.yRot);
            renderState.addGeckolibData(DataTickets.ENTITY_PITCH, state.xRot);
            renderState.addGeckolibData(IS_AWARE, isAware);
            renderState.addGeckolibData(IS_HOWLING, isHowling);

            PlayerWerewolfAppearance appearance = APPEARANCE_OVERRIDE.get();
            if (appearance != null) {
                renderState.addGeckolibData(
                        DireFormModel.FUR_TEXTURE,
                        WerewolfAppearanceOptions.direFurTexture(appearance.furId())
                );
                renderState.addGeckolibData(
                        PATTERN_TEXTURE,
                        WerewolfAppearanceOptions.direPatternTexture(appearance.patternId())
                );
                renderState.addGeckolibData(
                        PATTERN_TINT,
                        WerewolfAppearanceOptions.patternTintArgb(appearance.patternTintId())
                );
                renderState.addGeckolibData(
                        EYES_TEXTURE,
                        WerewolfAppearanceOptions.direEyeTexture(appearance.eyeId())
                );
                renderState.addGeckolibData(
                        EYES_TINT,
                        WerewolfAppearanceOptions.eyeTintArgb(appearance.eyeId())
                );
            } else {
                int seed = Math.abs((int) state.id);
                Identifier furOverride = FUR_OVERRIDE.get();
                renderState.addGeckolibData(
                        DireFormModel.FUR_TEXTURE,
                        furOverride != null ? furOverride : BASE_FUR_TEXTURE
                );
                renderState.addGeckolibData(PATTERN_TEXTURE, PATTERN_VARIANTS[(seed / 7) % PATTERN_VARIANTS.length]);
                renderState.addGeckolibData(PATTERN_TINT, patternTint(state.id));
                renderState.addGeckolibData(EYES_TEXTURE, BASE_EYES_TEXTURE);
                renderState.addGeckolibData(EYES_TINT, NPC_EYE_TINTS[(seed / 49) % NPC_EYE_TINTS.length]);
            }
        }
    }

    @Override
    public void adjustRenderPose(RenderPassInfo<GeoRenderState.Impl> renderPassInfo) {
        // Do not apply the default GeoObjectRenderer block offset (0.5F, 0.51F, 0.5F)
    }

    @Override
    public void adjustModelBonesForRender(RenderPassInfo<GeoRenderState.Impl> renderPassInfo, BoneSnapshots boneSnapshots) {
        super.adjustModelBonesForRender(renderPassInfo, boneSnapshots);
        GeoRenderState.Impl renderState = renderPassInfo.renderState();
        if (!Boolean.TRUE.equals(renderState.getGeckolibData(IS_DEAD))
                && renderState.hasGeckolibData(DataTickets.ENTITY_YAW)) {
            float yaw = renderState.getGeckolibData(DataTickets.ENTITY_YAW);
            float pitch = renderState.hasGeckolibData(DataTickets.ENTITY_PITCH)
                    ? renderState.getGeckolibData(DataTickets.ENTITY_PITCH)
                    : 0.0F;

            // In AvatarRenderState, state.yRot is already the net head yaw: (headRot - bodyRot) wrapped.
            // Do NOT subtract bodyYaw again, which caused the head to spin backwards.
            // Following GeckoLib's standard coordinate conventions (DefaultAnimations.hardcodedHeadRotation):
            // rotX = -pitch * DEG_TO_RAD
            // rotY = -yaw * DEG_TO_RAD
            float netHeadYaw = -yaw * Mth.DEG_TO_RAD;
            float netHeadPitch = -pitch * Mth.DEG_TO_RAD;

            boneSnapshots.ifPresent("head", head -> {
                head.setRotY(head.getRotY() + netHeadYaw);
                head.setRotX(head.getRotX() + netHeadPitch);
            });
        }
    }

    public static void render(AvatarRenderState state, PoseStack poseStack, SubmitNodeCollector submitNodeCollector, float partialTick) {
        render(state, PlayerWerewolfAppearance.DEFAULT, poseStack, submitNodeCollector, partialTick);
    }

    public static void render(
            AvatarRenderState state,
            @Nullable PlayerWerewolfAppearance appearance,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            float partialTick
    ) {
        PlayerWerewolfAppearance resolved = appearance != null ? appearance : PlayerWerewolfAppearance.DEFAULT;
        APPEARANCE_OVERRIDE.set(resolved);
        try {
            render(state, poseStack, submitNodeCollector, partialTick, null, null, false);
        } finally {
            APPEARANCE_OVERRIDE.remove();
        }
    }

    /**
     * Renders an isolated neutral Dire Form idle preview for GUI screens using
     * {@link DireFormAnimatable#PREVIEW_INSTANCE} and a dedicated preview ID so
     * world entity animations and state are never shared or modified.
     */
    public static void renderPreview(
            PlayerWerewolfAppearance appearance,
            float ageInTicks,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector
    ) {
        PlayerWerewolfAppearance resolved = appearance != null ? appearance : PlayerWerewolfAppearance.DEFAULT;
        DireFormRenderer renderer = getInstance();

        final int fullBright = 0x00F000F0;
        AvatarRenderState previewState = new AvatarRenderState();
        previewState.id = PREVIEW_ENTITY_ID;
        previewState.ageInTicks = ageInTicks;
        previewState.scale = 1.0F;
        previewState.lightCoords = fullBright;

        PREVIEW_MODE.set(Boolean.TRUE);
        APPEARANCE_OVERRIDE.set(resolved);
        try {
            renderer.performRenderPass(
                    DireFormAnimatable.PREVIEW_INSTANCE,
                    previewState,
                    poseStack,
                    submitNodeCollector,
                    new CameraRenderState(),
                    fullBright,
                    0.0F
            );
        } finally {
            APPEARANCE_OVERRIDE.remove();
            PREVIEW_MODE.remove();
        }
    }

    public static void render(
            AvatarRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            float partialTick,
            @Nullable Identifier furTextureOverride
    ) {
        render(state, poseStack, submitNodeCollector, partialTick, furTextureOverride, null);
    }

    public static void render(
            AvatarRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            float partialTick,
            @Nullable Identifier furTextureOverride,
            WildWerewolfRules.@Nullable WerewolfVariant variantOverride
    ) {
        render(state, poseStack, submitNodeCollector, partialTick, furTextureOverride, variantOverride, false);
    }

    public static void render(
            AvatarRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            float partialTick,
            @Nullable Identifier furTextureOverride,
            WildWerewolfRules.@Nullable WerewolfVariant variantOverride,
            boolean paleToned
    ) {
        DireFormRenderer renderer = getInstance();
        DireFormAnimatable animatable = DireFormAnimatable.INSTANCE;

        poseStack.pushPose();

        float scale = state.scale;
        poseStack.scale(scale, scale, scale);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.bodyRot));
        float deathRot = deathRotationDegrees(state.deathTime);
        if (deathRot > 0.0F) {
            poseStack.mulPose(Axis.ZP.rotationDegrees(deathRot));
        }

        FUR_OVERRIDE.set(furTextureOverride);
        VARIANT_OVERRIDE.set(variantOverride);
        PALE_TONED_OVERRIDE.set(paleToned);
        try {
            renderer.performRenderPass(
                    animatable,
                    state,
                    poseStack,
                    submitNodeCollector,
                    new CameraRenderState(),
                    state.lightCoords,
                    partialTick
            );
        } finally {
            FUR_OVERRIDE.remove();
            VARIANT_OVERRIDE.remove();
            PALE_TONED_OVERRIDE.remove();
        }

        poseStack.popPose();
    }
}
