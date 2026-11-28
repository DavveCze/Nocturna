package cz.wolfyr.nocturna.client.event;

import cz.wolfyr.nocturna.client.key.NocturnaKeyMappings;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

public final class ClientModEvents {

    public static void onRegisterKeyMappings(RegisterKeyMappingsEvent event) {
        event.register(NocturnaKeyMappings.TOGGLE_FORM);
    }

    private ClientModEvents() {}
}
