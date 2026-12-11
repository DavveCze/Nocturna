package cz.wolfyr.nocturna.core.item;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;

import java.util.Optional;

/**
 * Immutable Data Component storing a finite-hit weapon coating (silver or garlic).
 */
public record WeaponCoatingData(CoatingType coatingType, int remainingHits) {

    public static final int DEFAULT_MAX_HITS = 12;
    public static final int NUGGET_HITS = 4;
    public static final int INGOT_HITS = 24;

    public static final Codec<WeaponCoatingData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            CoatingType.CODEC.fieldOf("coating_type").forGetter(WeaponCoatingData::coatingType),
            Codec.INT.fieldOf("remaining_hits").forGetter(WeaponCoatingData::remainingHits)
    ).apply(instance, WeaponCoatingData::new));

    public static final StreamCodec<ByteBuf, WeaponCoatingData> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC);

    public WeaponCoatingData {
        if (remainingHits < 0) {
            remainingHits = 0;
        }
    }

    public boolean isActive() {
        return remainingHits > 0;
    }

    /**
     * Returns the updated coating after consuming 1 hit, or empty if exhausted (0 remaining).
     */
    public Optional<WeaponCoatingData> consumeHit() {
        int next = remainingHits - 1;
        if (next <= 0) {
            return Optional.empty();
        }
        return Optional.of(new WeaponCoatingData(coatingType, next));
    }

    public enum CoatingType implements StringRepresentable {
        SILVER("silver"),
        GARLIC("garlic");

        public static final Codec<CoatingType> CODEC = StringRepresentable.fromEnum(CoatingType::values);

        private final String serializedName;

        CoatingType(String serializedName) {
            this.serializedName = serializedName;
        }

        @Override
        public String getSerializedName() {
            return serializedName;
        }
    }
}
