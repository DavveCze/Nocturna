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
import cz.wolfyr.nocturna.core.entity.WildWerewolfRules;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import org.jspecify.annotations.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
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
    public static final DataTicket<Identifier> PATTERN_TEXTURE = DataTicket.create("dire_pattern_texture", Identifier.class);
    public static final DataTicket<Identifier> EYES_TEXTURE = DataTicket.create("dire_eyes_texture", Identifier.class);

    private static final Identifier[] FUR_VARIANTS = {
            tex("werewolf_beast"),
            tex("werewolf_beast_ashen"),
            tex("werewolf_beast_black"),
            tex("werewolf_beast_chestnut"),
            tex("werewolf_beast_pale"),
            tex("werewolf_beast_woods")
    };

    private static final Identifier[] PATTERN_VARIANTS = {
            null,
            tex("werewolf_beast_pattern_underbelly"),
            tex("werewolf_beast_pattern_dorsal_stripe"),
            tex("werewolf_beast_pattern_socks"),
            tex("werewolf_beast_pattern_brindle"),
            tex("werewolf_beast_pattern_dappled"),
            tex("werewolf_beast_pattern_mask")
    };

    private static final Identifier[] EYE_VARIANTS = {
            tex("werewolf_beast_eyes_yellow"),
            tex("werewolf_beast_eyes_blue"),
            tex("werewolf_beast_eyes_green"),
            tex("werewolf_beast_eyes_red"),
            tex("werewolf_beast_eyes_orange"),
            tex("werewolf_beast_eyes_violet"),
            tex("werewolf_beast_eyes_white")
    };

    private static Identifier tex(String name) {
        return Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "textures/entity/werewolf/" + name + ".png");
    }

    private static final Map<Integer, Integer> activeHowls = new ConcurrentHashMap<>();
    private static final Map<Integer, Integer> activeAware = new ConcurrentHashMap<>();
    private static final ThreadLocal<@Nullable Identifier> FUR_OVERRIDE = new ThreadLocal<>();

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

    public static void clearEntityState(int entityId) {
        activeHowls.remove(entityId);
        activeAware.remove(entityId);
    }

    public static Identifier furTextureForVariant(WildWerewolfRules.WerewolfVariant variant) {
        return switch (variant) {
            case PALE, SNOWY -> FUR_VARIANTS[4];
            case WOODS -> FUR_VARIANTS[5];
            case ASHEN -> FUR_VARIANTS[1];
            case BLACK -> FUR_VARIANTS[2];
            case CHESTNUT, RUSTY -> FUR_VARIANTS[3];
        };
    }

    public DireFormRenderer() {
        super(new DireFormModel());
        withRenderLayer(new TextureLayerGeoLayer<>(this, DireFormModel.TEXTURE, RenderTypes::entityTranslucent) {
            @Override
            protected Identifier getTextureResource(GeoRenderState.Impl renderState) {
                return renderState.getGeckolibData(PATTERN_TEXTURE);
            }

            @Override
            public void submitRenderTask(RenderPassInfo<GeoRenderState.Impl> renderPassInfo, SubmitNodeCollector submitNodeCollector) {
                if (renderPassInfo.renderState().getGeckolibData(PATTERN_TEXTURE) != null) {
                    super.submitRenderTask(renderPassInfo, submitNodeCollector);
                }
            }
        });
        withRenderLayer(new TextureLayerGeoLayer<>(this, DireFormModel.TEXTURE, RenderTypes::entityTranslucent) {
            @Override
            protected Identifier getTextureResource(GeoRenderState.Impl renderState) {
                return renderState.getGeckolibData(EYES_TEXTURE);
            }

            @Override
            public void submitRenderTask(RenderPassInfo<GeoRenderState.Impl> renderPassInfo, SubmitNodeCollector submitNodeCollector) {
                if (renderPassInfo.renderState().getGeckolibData(EYES_TEXTURE) != null) {
                    super.submitRenderTask(renderPassInfo, submitNodeCollector);
                }
            }
        });
    }

    @Override
    public long getInstanceId(DireFormAnimatable animatable, AvatarRenderState state) {
        return state != null ? state.id : 0L;
    }

    @Override
    public void addRenderData(DireFormAnimatable animatable, AvatarRenderState state, GeoRenderState.Impl renderState, float partialTick) {
        super.addRenderData(animatable, state, renderState, partialTick);
        if (state != null) {
            boolean isMoving = state.walkAnimationSpeed > 0.05F;
            boolean isCrouching = state.hasPose(Pose.CROUCHING);
            boolean isAttacking = state.attackTime > 0.0F;
            boolean isHowling = activeHowls.getOrDefault((int) state.id, 0) > 0;
            boolean isAware = activeAware.getOrDefault((int) state.id, 0) > 0;
            boolean isSprinting = false;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level != null) {
                Entity entity = mc.level.getEntity((int) state.id);
                if (entity instanceof LivingEntity living) {
                    isSprinting = living.isSprinting();
                }
            }

            renderState.addGeckolibData(DataTickets.IS_MOVING, isMoving);
            renderState.addGeckolibData(DataTickets.SPRINTING, isSprinting);
            renderState.addGeckolibData(DataTickets.IS_CROUCHING, isCrouching);
            renderState.addGeckolibData(DataTickets.SWINGING_ARM, isAttacking);
            renderState.addGeckolibData(DataTickets.ENTITY_BODY_YAW, state.bodyRot);
            renderState.addGeckolibData(DataTickets.ENTITY_YAW, state.yRot);
            renderState.addGeckolibData(DataTickets.ENTITY_PITCH, state.xRot);
            renderState.addGeckolibData(IS_AWARE, isAware);
            renderState.addGeckolibData(IS_HOWLING, isHowling);

            int seed = Math.abs((int) state.id);
            Identifier furOverride = FUR_OVERRIDE.get();
            renderState.addGeckolibData(
                    DireFormModel.FUR_TEXTURE,
                    furOverride != null ? furOverride : FUR_VARIANTS[seed % FUR_VARIANTS.length]
            );
            renderState.addGeckolibData(PATTERN_TEXTURE, PATTERN_VARIANTS[(seed / 7) % PATTERN_VARIANTS.length]);
            renderState.addGeckolibData(EYES_TEXTURE, EYE_VARIANTS[(seed / 49) % EYE_VARIANTS.length]);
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
        if (renderState.hasGeckolibData(DataTickets.ENTITY_YAW)) {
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
        render(state, poseStack, submitNodeCollector, partialTick, null);
    }

    public static void render(
            AvatarRenderState state,
            PoseStack poseStack,
            SubmitNodeCollector submitNodeCollector,
            float partialTick,
            @Nullable Identifier furTextureOverride
    ) {
        DireFormRenderer renderer = getInstance();
        DireFormAnimatable animatable = DireFormAnimatable.INSTANCE;

        poseStack.pushPose();

        float scale = state.scale;
        poseStack.scale(scale, scale, scale);
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - state.bodyRot));

        FUR_OVERRIDE.set(furTextureOverride);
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
        }

        poseStack.popPose();
    }
}
