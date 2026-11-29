package cz.wolfyr.nocturna.core.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Optional;
import java.util.UUID;

/**
 * Immutable Data Component for the 3-state Moon Pendant.
 */
public record PendantData(Optional<UUID> ownerUuid, Optional<UUID> pendantId, boolean boundOnce) {

    public static final PendantData UNBOUND = new PendantData(Optional.empty(), Optional.empty(), false);

    public static final Codec<PendantData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            UUIDUtil.CODEC.optionalFieldOf("owner_uuid").forGetter(PendantData::ownerUuid),
            UUIDUtil.CODEC.optionalFieldOf("pendant_id").forGetter(PendantData::pendantId),
            Codec.BOOL.optionalFieldOf("bound_once", false).forGetter(PendantData::boundOnce)
    ).apply(instance, PendantData::new));

    public static final StreamCodec<ByteBuf, PendantData> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public enum PendantState {
        UNBOUND,
        BOUND,
        EXHAUSTED,
        FOREIGN
    }

    /**
     * Evaluates the pendant's state for a given viewer and their active pendant ID.
     */
    public PendantState evaluateState(UUID viewerUuid, Optional<UUID> activePendantId) {
        if (!boundOnce) {
            return PendantState.UNBOUND;
        }
        if (ownerUuid.isEmpty() || !ownerUuid.get().equals(viewerUuid)) {
            return PendantState.FOREIGN;
        }
        if (pendantId.isPresent() && activePendantId.isPresent() && pendantId.get().equals(activePendantId.get())) {
            return PendantState.BOUND;
        }
        return PendantState.EXHAUSTED;
    }
}
