package cz.wolfyr.nocturna.core.network;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.attachment.PlayerWerewolfAppearance;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client -> Server payload requesting to save the sender's werewolf cosmetic appearance.
 * The target player is always derived from {@link IPayloadContext#player()}.
 */
public record SaveWerewolfAppearancePayload(
        long requestId,
        String furId,
        String furTintId,
        String patternId,
        String patternTintId,
        String eyeId
) implements CustomPacketPayload {

    public static final String REASON_SAVED = "saved";
    public static final String REASON_NOT_WEREWOLF = "not_werewolf";
    public static final String REASON_RATE_LIMITED = "rate_limited";
    public static final String REASON_INVALID = "invalid";
    public static final long SAVE_COOLDOWN_MS = 500L;

    public static final CustomPacketPayload.Type<SaveWerewolfAppearancePayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "save_werewolf_appearance"));

    public static final StreamCodec<ByteBuf, SaveWerewolfAppearancePayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, SaveWerewolfAppearancePayload::requestId,
            ByteBufCodecs.stringUtf8(64), SaveWerewolfAppearancePayload::furId,
            ByteBufCodecs.stringUtf8(64), SaveWerewolfAppearancePayload::furTintId,
            ByteBufCodecs.stringUtf8(64), SaveWerewolfAppearancePayload::patternId,
            ByteBufCodecs.stringUtf8(64), SaveWerewolfAppearancePayload::patternTintId,
            ByteBufCodecs.stringUtf8(64), SaveWerewolfAppearancePayload::eyeId,
            SaveWerewolfAppearancePayload::new
    );

    private static final Map<UUID, Long> LAST_SAVE_MS = new ConcurrentHashMap<>();

    public record SaveDecision(
            boolean accepted,
            String reasonCode,
            @Nullable PlayerWerewolfAppearance validatedAppearance
    ) {}

    public SaveWerewolfAppearancePayload(long requestId, PlayerWerewolfAppearance appearance) {
        this(
                requestId,
                appearance.furId(),
                appearance.furTintId(),
                appearance.patternId(),
                appearance.patternTintId(),
                appearance.eyeId()
        );
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void clearRateLimit(UUID playerUuid) {
        LAST_SAVE_MS.remove(playerUuid);
    }

    /**
     * Pure production validation and rate-limit evaluation for C2S appearance save requests.
     */
    public static SaveDecision evaluateSaveRequest(
            boolean isWerewolf,
            long nowMs,
            @Nullable Long lastSaveMs,
            String furId,
            String furTintId,
            String patternId,
            String patternTintId,
            String eyeId
    ) {
        if (!isWerewolf) {
            return new SaveDecision(false, REASON_NOT_WEREWOLF, null);
        }
        if (lastSaveMs != null && (nowMs - lastSaveMs) < SAVE_COOLDOWN_MS) {
            return new SaveDecision(false, REASON_RATE_LIMITED, null);
        }
        Optional<PlayerWerewolfAppearance> validated = PlayerWerewolfAppearance.tryCreateStrict(
                furId, furTintId, patternId, patternTintId, eyeId
        );
        if (validated.isEmpty()) {
            return new SaveDecision(false, REASON_INVALID, null);
        }
        return new SaveDecision(true, REASON_SAVED, validated.get());
    }

    public static void handle(SaveWerewolfAppearancePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (!(context.player() instanceof ServerPlayer player)) {
                return;
            }
            PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
            boolean isWerewolf = trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
            long nowMs = System.currentTimeMillis();
            Long lastMs = LAST_SAVE_MS.get(player.getUUID());

            SaveDecision decision = evaluateSaveRequest(
                    isWerewolf,
                    nowMs,
                    lastMs,
                    payload.furId(),
                    payload.furTintId(),
                    payload.patternId(),
                    payload.patternTintId(),
                    payload.eyeId()
            );

            if (decision.accepted() && decision.validatedAppearance() != null) {
                LAST_SAVE_MS.put(player.getUUID(), nowMs);
                player.setData(ModAttachments.WEREWOLF_APPEARANCE, decision.validatedAppearance());
                player.syncData(ModAttachments.WEREWOLF_APPEARANCE);
            }

            PacketDistributor.sendToPlayer(
                    player,
                    new SaveWerewolfAppearanceResultPayload(payload.requestId(), decision.accepted(), decision.reasonCode())
            );
        });
    }
}
