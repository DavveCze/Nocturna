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
 * Client -> Server packet payload requesting activation of the player's
 * server-authoritatively selected active ability.
 */
public record ActivateAbilityPayload() implements CustomPacketPayload {
    public static final ActivateAbilityPayload INSTANCE = new ActivateAbilityPayload();

    public static final CustomPacketPayload.Type<ActivateAbilityPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "activate_ability"));

    public static final StreamCodec<ByteBuf, ActivateAbilityPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ActivateAbilityPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SkillService.activateSelectedAbility(player);
            }
        });
    }
}
