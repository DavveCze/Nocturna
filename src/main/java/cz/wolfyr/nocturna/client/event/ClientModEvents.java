package cz.wolfyr.nocturna.client.event;

import cz.wolfyr.nocturna.client.key.NocturnaKeyMappings;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

public final class ClientModEvents {

    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(NocturnaKeyMappings.TOGGLE_FORM);
        event.register(NocturnaKeyMappings.TOGGLE_DIRE_FORM);
        event.register(NocturnaKeyMappings.OPEN_SKILL_TREE);
        event.register(NocturnaKeyMappings.ACTIVATE_ABILITY);
    }

    private ClientModEvents() {}
}
