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
 * Client -> Server packet requesting to switch the player's locked karma branch
 * to their current karma alignment when a quest is SUSPENDED.
 */
public record SwitchKarmaBranchPayload() implements CustomPacketPayload {

    public static final SwitchKarmaBranchPayload INSTANCE = new SwitchKarmaBranchPayload();

    public static final CustomPacketPayload.Type<SwitchKarmaBranchPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "switch_karma_branch"));

    public static final StreamCodec<ByteBuf, SwitchKarmaBranchPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SwitchKarmaBranchPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                QuestService.switchKarmaBranch(player);
            }
        });
    }
}
