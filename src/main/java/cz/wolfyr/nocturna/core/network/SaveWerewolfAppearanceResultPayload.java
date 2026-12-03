package cz.wolfyr.nocturna.core.network;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Server -> Client payload confirming or rejecting a {@link SaveWerewolfAppearancePayload}.
 */
public record SaveWerewolfAppearanceResultPayload(
        long requestId,
        boolean accepted,
        String reasonCode
) implements CustomPacketPayload {

    public static final CustomPacketPayload.Type<SaveWerewolfAppearanceResultPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "save_werewolf_appearance_result"));

    public static final StreamCodec<ByteBuf, SaveWerewolfAppearanceResultPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, SaveWerewolfAppearanceResultPayload::requestId,
            ByteBufCodecs.BOOL, SaveWerewolfAppearanceResultPayload::accepted,
            ByteBufCodecs.stringUtf8(64), SaveWerewolfAppearanceResultPayload::reasonCode,
            SaveWerewolfAppearanceResultPayload::new
    );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(SaveWerewolfAppearanceResultPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.getDist() == Dist.CLIENT) {
                ClientHandler.handleResult(payload.requestId(), payload.accepted(), payload.reasonCode());
            }
        });
    }

    private static final class ClientHandler {
        private static void handleResult(long requestId, boolean accepted, String reasonCode) {
            cz.wolfyr.nocturna.client.gui.WerewolfAppearanceScreen.handleServerSaveResult(requestId, accepted, reasonCode);
        }
    }
}
