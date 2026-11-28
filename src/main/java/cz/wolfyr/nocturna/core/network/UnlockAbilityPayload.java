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
 * Client -> Server packet requesting to unlock an ability in the skill tree.
 * The server authoritatively validates archetype, prerequisites, and skill points.
 */
public record UnlockAbilityPayload(Identifier abilityId) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<UnlockAbilityPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "unlock_ability"));

    public static final StreamCodec<ByteBuf, UnlockAbilityPayload> STREAM_CODEC =
            StreamCodec.composite(Identifier.STREAM_CODEC, UnlockAbilityPayload::abilityId, UnlockAbilityPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(UnlockAbilityPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                SkillService.unlockAbility(player, payload.abilityId());
            }
        });
    }
}
