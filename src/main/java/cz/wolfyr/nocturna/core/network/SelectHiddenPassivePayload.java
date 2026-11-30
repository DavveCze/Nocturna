package cz.wolfyr.nocturna.core.network;

import cz.wolfyr.nocturna.core.quest.QuestService;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> Server packet requesting to select one of the unlocked hidden passive skills.
 */
public record SelectHiddenPassivePayload(Identifier passiveId) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<SelectHiddenPassivePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "select_hidden_passive"));

    public static final StreamCodec<ByteBuf, SelectHiddenPassivePayload> STREAM_CODEC =
            StreamCodec.composite(Identifier.STREAM_CODEC, SelectHiddenPassivePayload::passiveId, SelectHiddenPassivePayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SelectHiddenPassivePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                QuestService.selectHiddenPassive(player, payload.passiveId());
            }
        });
    }
}
