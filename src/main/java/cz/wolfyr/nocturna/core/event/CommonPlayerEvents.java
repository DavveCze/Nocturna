package cz.wolfyr.nocturna.core.event;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.transformation.TransformationManager;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.core.skill.SkillService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Common player lifecycle events ensuring safe persistence and state integrity across death/respawn and login.
 */
public final class CommonPlayerEvents {

    @SubscribeEvent
    public static void onEntitySize(EntityEvent.Size event) {
        if (event.getEntity() instanceof Player player) {
            // Guard against calling syncData during ServerPlayer.<init> when network connection is not yet attached
            if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection == null) {
                return;
            }
            PlayerTransformation trans = player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
            if (trans != null) {
                if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)) {
                    if (event.getPose() == Pose.CROUCHING) {
                        event.setNewSize(EntityDimensions.scalable(0.6F, 0.65F).withEyeHeight(0.55F));
                    } else {
                        event.setNewSize(EntityDimensions.scalable(0.6F, 0.85F).withEyeHeight(0.7F));
                    }
                } else if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)) {
                    if (event.getPose() == Pose.CROUCHING) {
                        event.setNewSize(EntityDimensions.scalable(0.9F, 1.5F).withEyeHeight(1.3F));
                    } else if (player.isSprinting()) {
                        // Sprint: slightly lower camera to match the four-legged run posture
                        event.setNewSize(EntityDimensions.scalable(0.9F, 2.4F).withEyeHeight(1.85F));
                    } else {
                        event.setNewSize(EntityDimensions.scalable(0.9F, 2.4F).withEyeHeight(2.2F));
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Ensure modifiers are cleaned up on respawned player entity
            TransformationManager.removeWolfFormModifiers(player);
            TransformationManager.removeDireFormModifiers(player);
            TransformationManager.clearPlayerTransientData(player);
            SkillService.removeBestialRageModifiers(player);

            // Ensure transformation data reflects human form
            PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
            if (!trans.isHuman()) {
                player.setData(ModAttachments.TRANSFORMATION, trans.resetFormOnDeath());
            }

            // Re-apply passive skill modifiers
            SkillService.applyPassiveModifiers(player);

            // Sync attachments to client
            player.refreshDimensions();
            player.syncData(ModAttachments.TRANSFORMATION);
            player.syncData(ModAttachments.PROGRESSION);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Never re-initialize or zero out progression here.
            // Attachments are automatically restored from disk by NeoForge.
            PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
            if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)) {
                // Restore transient attribute modifiers when rejoining in wolf form
                TransformationManager.applyWolfFormModifiers(player);
            } else if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)) {
                // Restore transient attribute modifiers when rejoining in dire form
                TransformationManager.applyDireFormModifiers(player);
            } else {
                TransformationManager.removeWolfFormModifiers(player);
                TransformationManager.removeDireFormModifiers(player);
            }

            // Restore passive skill bonuses
            SkillService.applyPassiveModifiers(player);

            // Explicitly sync both attachments to newly logged-in client and refresh dimensions
            player.refreshDimensions();
            player.syncData(ModAttachments.TRANSFORMATION);
            player.syncData(ModAttachments.PROGRESSION);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TransformationManager.removeWolfFormModifiers(player);
            TransformationManager.removeDireFormModifiers(player);
            TransformationManager.clearPlayerTransientData(player);
            SkillService.removeBestialRageModifiers(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TransformationManager.tickDireFormEffects(player);
            TransformationManager.tickDireFormSkyStare(player);
            TransformationManager.updateDireCrouchReach(player);
            SkillService.tickPassiveEffects(player);
            tickPlayerCooldowns(player);
        }
    }

    private static void tickPlayerCooldowns(ServerPlayer player) {
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        if (!prog.hasAnyCooldown()) {
            return;
        }

        int activeTimerBefore = prog.getCooldown(cz.wolfyr.nocturna.core.skill.WerewolfSkills.BESTIAL_RAGE_TIMER);
        PlayerProgression ticked = prog.tickCooldowns();
        int activeTimerAfter = ticked.getCooldown(cz.wolfyr.nocturna.core.skill.WerewolfSkills.BESTIAL_RAGE_TIMER);

        // Remove transient modifiers when active duration expires
        if (activeTimerBefore > 0 && activeTimerAfter == 0) {
            SkillService.removeBestialRageModifiers(player);
        }

        player.setData(ModAttachments.PROGRESSION, ticked);

        // Network optimization: do not sync every tick (20x/s).
        // Synchronize only when a cooldown expires or once per second (player.tickCount % 20 == 0).
        boolean anyExpired = prog.getCooldowns().size() != ticked.getCooldowns().size();
        boolean periodicSecondSync = (player.tickCount % 20 == 0);

        if (anyExpired || periodicSecondSync) {
            player.syncData(ModAttachments.PROGRESSION);
        }
    }
}
