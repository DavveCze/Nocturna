package cz.wolfyr.nocturna.core.network;

import cz.wolfyr.nocturna.core.skill.SkillService;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> Server packet payload requesting cycling to the next unlocked active ability.
 */
public record CycleActiveAbilityPayload() implements CustomPacketPayload {
    public static final CycleActiveAbilityPayload INSTANCE = new CycleActiveAbilityPayload();

    public static final CustomPacketPayload.Type<CycleActiveAbilityPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "cycle_active_ability"));

    public static final StreamCodec<ByteBuf, CycleActiveAbilityPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(CycleActiveAbilityPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SkillService.cycleSelectedActiveAbility(player);
            }
        });
    }
}
