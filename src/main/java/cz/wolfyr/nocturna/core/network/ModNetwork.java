package cz.wolfyr.nocturna.core.network;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

public final class ModNetwork {

    @SubscribeEvent
    public static void registerPayloadHandlers(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1.0.1");
        registrar.playToServer(
                ToggleFormPayload.TYPE,
                ToggleFormPayload.STREAM_CODEC,
                ToggleFormPayload::handle
        );
        registrar.playToServer(
                UnlockAbilityPayload.TYPE,
                UnlockAbilityPayload.STREAM_CODEC,
                UnlockAbilityPayload::handle
        );
        registrar.playToServer(
                ActivateAbilityPayload.TYPE,
                ActivateAbilityPayload.STREAM_CODEC,
                ActivateAbilityPayload::handle
        );
        registrar.playToServer(
                CycleActiveAbilityPayload.TYPE,
                CycleActiveAbilityPayload.STREAM_CODEC,
                CycleActiveAbilityPayload::handle
        );
        registrar.playToClient(
                HowlAnimationPayload.TYPE,
                HowlAnimationPayload.STREAM_CODEC,
                HowlAnimationPayload::handle
        );
        registrar.playToServer(
                SwitchKarmaBranchPayload.TYPE,
                SwitchKarmaBranchPayload.STREAM_CODEC,
                SwitchKarmaBranchPayload::handle
        );
        registrar.playToServer(
                SelectHiddenPassivePayload.TYPE,
                SelectHiddenPassivePayload.STREAM_CODEC,
                SelectHiddenPassivePayload::handle
        );
        registrar.playToServer(
                SaveWerewolfAppearancePayload.TYPE,
                SaveWerewolfAppearancePayload.STREAM_CODEC,
                SaveWerewolfAppearancePayload::handle
        );
        registrar.playToClient(
                SaveWerewolfAppearanceResultPayload.TYPE,
                SaveWerewolfAppearanceResultPayload.STREAM_CODEC,
                SaveWerewolfAppearanceResultPayload::handle
        );
    }

    private ModNetwork() {}
}
