package cz.wolfyr.nocturna.client.event;

import cz.wolfyr.nocturna.client.gui.WerewolfPreviewRenderState;
import cz.wolfyr.nocturna.client.gui.WerewolfPreviewRenderer;
import cz.wolfyr.nocturna.client.key.NocturnaKeyMappings;
import cz.wolfyr.nocturna.client.renderer.HunterRenderer;
import cz.wolfyr.nocturna.client.renderer.ThrownDaggerRenderer;
import cz.wolfyr.nocturna.client.renderer.WildWerewolfRenderer;
import cz.wolfyr.nocturna.core.entity.ModEntities;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.RegisterPictureInPictureRenderersEvent;

public final class ClientModEvents {

    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(NocturnaKeyMappings.TOGGLE_FORM);
        event.register(NocturnaKeyMappings.TOGGLE_DIRE_FORM);
        event.register(NocturnaKeyMappings.OPEN_SKILL_TREE);
        event.register(NocturnaKeyMappings.ACTIVATE_ABILITY);
        event.register(NocturnaKeyMappings.CYCLE_ABILITY);
        event.register(NocturnaKeyMappings.OPEN_APPEARANCE_EDITOR);
    }

    public static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.THROWN_DAGGER.get(), ThrownDaggerRenderer::new);
        event.registerEntityRenderer(ModEntities.WILD_WEREWOLF.get(), WildWerewolfRenderer::new);
        event.registerEntityRenderer(ModEntities.HUNTER.get(), HunterRenderer::hunter);
        event.registerEntityRenderer(ModEntities.MASTER_HUNTER.get(), HunterRenderer::masterHunter);
        event.registerEntityRenderer(ModEntities.CAMP_LEADER.get(), HunterRenderer::campLeader);
    }

    public static void onRegisterPictureInPictureRenderers(RegisterPictureInPictureRenderersEvent event) {
        event.register(WerewolfPreviewRenderState.class, WerewolfPreviewRenderer::new);
    }

    private ClientModEvents() {}
}
