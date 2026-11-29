package cz.wolfyr.nocturna.core.event;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.transformation.TransformationManager;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.core.skill.SkillService;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityDimensions;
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
            if (trans != null && trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)) {
                event.setNewSize(EntityDimensions.scalable(0.6F, 0.85F).withEyeHeight(0.7F));
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Ensure modifiers are cleaned up on respawned player entity
            TransformationManager.removeWolfFormModifiers(player);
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
            } else {
                TransformationManager.removeWolfFormModifiers(player);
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
            SkillService.removeBestialRageModifiers(player);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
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
