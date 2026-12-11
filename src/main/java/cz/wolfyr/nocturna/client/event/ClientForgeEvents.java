package cz.wolfyr.nocturna.client.event;

import cz.wolfyr.nocturna.client.key.NocturnaKeyMappings;
import cz.wolfyr.nocturna.client.renderer.DireFormRenderer;
import cz.wolfyr.nocturna.client.renderer.WolfFormRenderer;
import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.attachment.PlayerWerewolfAppearance;
import cz.wolfyr.nocturna.core.network.ToggleFormPayload;
import cz.wolfyr.nocturna.core.skill.SkillRegistry;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import cz.wolfyr.nocturna.core.item.ModDataComponents;
import cz.wolfyr.nocturna.core.item.WeaponCoatingData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import java.util.List;

@EventBusSubscriber(modid = NocturnaConstants.MODID, value = Dist.CLIENT)
public final class ClientForgeEvents {
    private static Identifier lastFormId = NocturnaConstants.FORM_HUMAN;
    private static boolean hadNearbyEntities = false;
    private static int awareCooldown = 0;
    /** Tracks last sprint state to trigger refreshDimensions only on sprint transition. */
    private static boolean wasSprinting = false;

    @SubscribeEvent
    public static void onPlaySound(net.neoforged.neoforge.client.event.sound.PlaySoundEvent event) {
        net.minecraft.client.resources.sounds.SoundInstance sound = event.getSound();
        if (sound == null) {
            return;
        }

        // Intercept player footstep sounds when in Dire Form.
        // Replace them with the vanilla wolf step sound at a lower pitch (0.75)
        // so the Dire Form sounds like a large, heavy beast without custom OGG files.
        String path = sound.getIdentifier().getPath();
        if (path.contains("step")) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null) {
                return;
            }

            double sx = sound.getX();
            double sy = sound.getY();
            double sz = sound.getZ();

            // Find if a Dire Form werewolf player stepped at this location
            for (Player player : mc.level.players()) {
                PlayerTransformation trans = player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
                if (trans != null && trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)) {
                    double distSq = player.distanceToSqr(sx, sy, sz);
                    // Match step sound origin within player's immediate footprint (< 2.5 blocks)
                    if (distSq < 6.25) {
                        // Use vanilla wolf step with pitch 0.75 — same sound, just deeper/heavier.
                        // SoundEvents.WOLF_STEP is a Holder; extract the SoundEvent via .value().
                        net.minecraft.sounds.SoundEvent wolfStep = SoundEvents.WOLF_STEP.value();
                        float volume = sound.getSound() != null ? sound.getVolume() : 0.15F;
                        event.setSound(new net.minecraft.client.resources.sounds.SimpleSoundInstance(
                                wolfStep,
                                sound.getSource(),
                                volume,
                                0.75F,
                                net.minecraft.util.RandomSource.create(),
                                sx, sy, sz
                        ));
                        return;
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        DireFormRenderer.tickActiveHowls();
        DireFormRenderer.tickActiveAware();
        DireFormRenderer.tickActiveAttacks();

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            hadNearbyEntities = false;
            awareCooldown = 0;
            return;
        }

        // Process key press to toggle Wolf Form
        while (NocturnaKeyMappings.TOGGLE_FORM.consumeClick()) {
            ClientPacketDistributor.sendToServer(new ToggleFormPayload(NocturnaConstants.FORM_WEREWOLF_WOLF));
        }

        // Process key press to toggle Dire Form
        while (NocturnaKeyMappings.TOGGLE_DIRE_FORM.consumeClick()) {
            ClientPacketDistributor.sendToServer(new ToggleFormPayload(NocturnaConstants.FORM_WEREWOLF_DIRE));
        }

        // Process key press to open skill tree screen
        while (NocturnaKeyMappings.OPEN_SKILL_TREE.consumeClick()) {
            PlayerTransformation trans = mc.player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
            var archetypeOpt = trans != null ? trans.getArchetypeId() : java.util.Optional.<Identifier>empty();
            if (archetypeOpt.isPresent() && SkillRegistry.isRegistered(archetypeOpt.get())) {
                mc.setScreen(new cz.wolfyr.nocturna.client.gui.SkillTreeScreen(archetypeOpt.get()));
            } else {
                mc.player.sendOverlayMessage(
                        net.minecraft.network.chat.Component.translatable("message.nocturna.no_archetype")
                );
            }
        }

        // Process key press to activate selected ability
        while (NocturnaKeyMappings.ACTIVATE_ABILITY.consumeClick()) {
            ClientPacketDistributor.sendToServer(
                    cz.wolfyr.nocturna.core.network.ActivateAbilityPayload.INSTANCE
            );
        }

        // Process key press to cycle active ability
        while (NocturnaKeyMappings.CYCLE_ABILITY.consumeClick()) {
            ClientPacketDistributor.sendToServer(
                    cz.wolfyr.nocturna.core.network.CycleActiveAbilityPayload.INSTANCE
            );
        }

        // Process key press to open werewolf appearance editor
        while (NocturnaKeyMappings.OPEN_APPEARANCE_EDITOR.consumeClick()) {
            PlayerTransformation trans = mc.player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
            if (trans != null && trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
                mc.setScreen(new cz.wolfyr.nocturna.client.gui.WerewolfAppearanceScreen());
            } else {
                mc.player.sendOverlayMessage(
                        net.minecraft.network.chat.Component.translatable("message.nocturna.not_werewolf")
                );
            }
        }

        // Refresh player dimensions whenever transformation form changes
        PlayerTransformation trans = mc.player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
        Identifier currentForm = trans != null ? trans.getActiveFormId() : NocturnaConstants.FORM_HUMAN;
        if (!currentForm.equals(lastFormId)) {
            if (NocturnaConstants.FORM_WEREWOLF_DIRE.equals(lastFormId)) {
                DireFormRenderer.clearEntityState(mc.player.getId());
            }
            lastFormId = currentForm;
            mc.player.refreshDimensions();
        }

        // Refresh eye-height when sprint state changes in Dire Form.
        // EntityEvent.Size uses isSprinting() to lower the eye position during the four-legged run,
        // so dimensions must be refreshed on each sprint transition.
        boolean isDireNow = trans != null && trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE);
        boolean sprintingNow = mc.player.isSprinting();
        if (isDireNow && sprintingNow != wasSprinting) {
            mc.player.refreshDimensions();
        }
        wasSprinting = sprintingNow;

        // Aware trigger logic for Dire Form: triggers once when an entity enters 15-block radius
        boolean isDire = isDireNow;
        if (isDire && mc.level != null) {
            if (awareCooldown > 0) {
                awareCooldown--;
            }

            AABB box = mc.player.getBoundingBox().inflate(15.0);
            List<LivingEntity> nearby = mc.level.getEntitiesOfClass(
                    LivingEntity.class,
                    box,
                    e -> e != mc.player && e.isAlive() && !e.isSpectator()
            );
            boolean hasNearby = !nearby.isEmpty();

            // Trigger only when an entity first enters the radius and cooldown is ready
            if (hasNearby && !hadNearbyEntities && awareCooldown <= 0) {
                DireFormRenderer.triggerAware(mc.player.getId(), 48); // 48 ticks = 2.4s (matches werewolf_beast.aware length)
                awareCooldown = 200; // 10 seconds cooldown before aware can trigger again

                // In first-person camera, show an immersive warning if another player is approaching
                boolean hasPlayer = nearby.stream().anyMatch(e -> e instanceof Player);
                if (hasPlayer && mc.options.getCameraType().isFirstPerson()) {
                    mc.player.sendOverlayMessage(
                            net.minecraft.network.chat.Component.translatable("message.nocturna.player_approaching")
                    );
                }
            }

            hadNearbyEntities = hasNearby;
        } else {
            hadNearbyEntities = false;
            awareCooldown = 0;
        }
    }

    @SubscribeEvent
    public static void onRenderPlayerPre(RenderPlayerEvent.Pre<?> event) {
        AvatarRenderState renderState = event.getRenderState();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }

        Entity entity = mc.level.getEntity(renderState.id);
        if (!(entity instanceof Player player)) {
            return;
        }

        PlayerTransformation trans = player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
        boolean isWolf = trans != null && trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF);
        boolean isDire = trans != null && trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE);

        if (isWolf) {
            // Cancel vanilla humanoid player rendering
            event.setCanceled(true);

            // Ensure dimensions on client reflect wolf form
            if (player.getBbHeight() > 1.0F) {
                player.refreshDimensions();
            }

            PlayerWerewolfAppearance appearance = player.getExistingDataOrNull(ModAttachments.WEREWOLF_APPEARANCE);
            WolfFormRenderer.renderWolf(renderState, appearance, event.getPoseStack(), event.getSubmitNodeCollector());
        } else if (isDire) {
            // Cancel vanilla humanoid player rendering
            event.setCanceled(true);

            // Ensure dimensions on client reflect dire form
            if (player.getBbHeight() < 2.0F) {
                player.refreshDimensions();
            }

            PlayerWerewolfAppearance appearance = player.getExistingDataOrNull(ModAttachments.WEREWOLF_APPEARANCE);
            DireFormRenderer.render(renderState, appearance, event.getPoseStack(), event.getSubmitNodeCollector(), event.getPartialTick());
        } else {
            // Reverted to human: ensure dimensions and eye height are restored if still altered
            if (player.getBbHeight() < 1.5F || player.getBbHeight() > 2.0F) {
                player.refreshDimensions();
            }
        }
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        WeaponCoatingData coating = event.getItemStack().get(ModDataComponents.WEAPON_COATING.get());
        if (coating == null || !coating.isActive()) {
            return;
        }
        Component typeLabel = Component.translatable(
                "tooltip.nocturna.weapon.coating." + coating.coatingType().getSerializedName()
        );
        event.getToolTip().add(
                Component.translatable("tooltip.nocturna.weapon.coating", typeLabel, coating.remainingHits())
                        .withStyle(ChatFormatting.AQUA)
        );
    }

    private ClientForgeEvents() {}
}
