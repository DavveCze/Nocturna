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
 * Server -> Client payload sent when a player in Dire Form howls at the night sky.
 * Triggers the howling animation on the client renderer for the specified entity.
 */
public record HowlAnimationPayload(int entityId) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<HowlAnimationPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "howl_animation"));

    public static final StreamCodec<ByteBuf, HowlAnimationPayload> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.VAR_INT,
                    HowlAnimationPayload::entityId,
                    HowlAnimationPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(HowlAnimationPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (FMLEnvironment.getDist() == Dist.CLIENT) {
                ClientHandler.triggerHowl(payload.entityId());
            }
        });
    }

    private static final class ClientHandler {
        private static void triggerHowl(int entityId) {
            cz.wolfyr.nocturna.client.renderer.DireFormRenderer.triggerHowl(entityId, 40);
        }
    }
}
