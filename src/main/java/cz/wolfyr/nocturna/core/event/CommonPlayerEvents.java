package cz.wolfyr.nocturna.core.event;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.transformation.TransformationManager;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Common player lifecycle events ensuring safe persistence and state integrity across death/respawn and login.
 */
public final class CommonPlayerEvents {

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Ensure modifiers are cleaned up on respawned player entity
            TransformationManager.removeWolfFormModifiers(player);

            // Ensure transformation data reflects human form
            PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
            if (!trans.isHuman()) {
                player.setData(ModAttachments.TRANSFORMATION, trans.resetFormOnDeath());
            }

            // Sync attachments to client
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

            // Explicitly sync both attachments to newly logged-in client
            player.syncData(ModAttachments.TRANSFORMATION);
            player.syncData(ModAttachments.PROGRESSION);
        }
    }
}
