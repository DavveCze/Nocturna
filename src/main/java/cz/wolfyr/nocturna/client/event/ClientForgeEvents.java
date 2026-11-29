package cz.wolfyr.nocturna.client.event;

import cz.wolfyr.nocturna.client.key.NocturnaKeyMappings;
import cz.wolfyr.nocturna.client.renderer.WolfFormRenderer;
import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.network.ToggleFormPayload;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

@EventBusSubscriber(modid = NocturnaConstants.MODID, value = Dist.CLIENT)
public final class ClientForgeEvents {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        // Process key press to toggle form
        while (NocturnaKeyMappings.TOGGLE_FORM.consumeClick()) {
            ClientPacketDistributor.sendToServer(new ToggleFormPayload());
        }

        // Process key press to open skill tree screen
        while (NocturnaKeyMappings.OPEN_SKILL_TREE.consumeClick()) {
            PlayerTransformation trans = mc.player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
            if (trans != null && trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
                mc.setScreen(new cz.wolfyr.nocturna.client.gui.SkillTreeScreen());
            } else {
                mc.player.sendOverlayMessage(
                        net.minecraft.network.chat.Component.translatable("message.nocturna.not_werewolf")
                );
            }
        }

        // Process key press to activate ability (defaults to Bestial Rage for attack branch)
        while (NocturnaKeyMappings.ACTIVATE_ABILITY.consumeClick()) {
            ClientPacketDistributor.sendToServer(
                    new cz.wolfyr.nocturna.core.network.ActivateAbilityPayload(cz.wolfyr.nocturna.core.skill.WerewolfSkills.BESTIAL_RAGE)
            );
        }

        // Keep local player dimensions refreshed if form changed
        PlayerTransformation trans = mc.player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
        boolean isWolf = trans != null && trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF);
        boolean currentBbIsWolf = mc.player.getBbHeight() < 1.0F;
        if (isWolf != currentBbIsWolf) {
            mc.player.refreshDimensions();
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

        if (isWolf) {
            // Cancel vanilla humanoid player rendering
            event.setCanceled(true);

            // Ensure dimensions on client reflect wolf form
            if (player.getBbHeight() > 1.0F) {
                player.refreshDimensions();
            }

            // Render custom AdultWolfModel with our werewolf wolf texture
            WolfFormRenderer.renderWolf(renderState, event.getPoseStack(), event.getSubmitNodeCollector());
        } else {
            // Reverted to human: ensure dimensions and eye height are restored if still small
            if (player.getBbHeight() < 1.0F) {
                player.refreshDimensions();
            }
        }
    }

    private ClientForgeEvents() {}
}
