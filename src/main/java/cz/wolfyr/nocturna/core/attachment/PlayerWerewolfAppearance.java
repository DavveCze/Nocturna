package cz.wolfyr.nocturna.core.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import cz.wolfyr.nocturna.core.appearance.WerewolfAppearanceOptions;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

import java.util.Objects;
import java.util.Optional;
import java.util.Random;

/**
 * Immutable public player attachment storing a werewolf player's cosmetic appearance
 * shared across both Wolf Form and Dire Form.
 *
 * <p>Persistence via {@link #MAP_CODEC} is tolerant of missing fields or unknown/removed
 * identifiers (falling back to {@link #DEFAULT}), whereas C2S network updates must be
 * validated strictly via {@link #tryCreateStrict(String, String, String, String, String)}.
 */
public final class PlayerWerewolfAppearance {

    public static final PlayerWerewolfAppearance DEFAULT = new PlayerWerewolfAppearance(
            WerewolfAppearanceOptions.DEFAULT_FUR,
            WerewolfAppearanceOptions.DEFAULT_FUR_TINT,
            WerewolfAppearanceOptions.DEFAULT_PATTERN,
            WerewolfAppearanceOptions.DEFAULT_PATTERN_TINT,
            WerewolfAppearanceOptions.DEFAULT_EYE
    );

    public static final MapCodec<PlayerWerewolfAppearance> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.optionalFieldOf("fur", DEFAULT.furId).forGetter(PlayerWerewolfAppearance::furId),
            Codec.STRING.optionalFieldOf("fur_tint", DEFAULT.furTintId).forGetter(PlayerWerewolfAppearance::furTintId),
            Codec.STRING.optionalFieldOf("pattern", DEFAULT.patternId).forGetter(PlayerWerewolfAppearance::patternId),
            Codec.STRING.optionalFieldOf("pattern_tint", DEFAULT.patternTintId).forGetter(PlayerWerewolfAppearance::patternTintId),
            Codec.STRING.optionalFieldOf("eyes", DEFAULT.eyeId).forGetter(PlayerWerewolfAppearance::eyeId)
    ).apply(instance, PlayerWerewolfAppearance::fromPersisted));

    public static final Codec<PlayerWerewolfAppearance> CODEC = MAP_CODEC.codec();

    public static final StreamCodec<ByteBuf, PlayerWerewolfAppearance> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(64), PlayerWerewolfAppearance::furId,
            ByteBufCodecs.stringUtf8(64), PlayerWerewolfAppearance::furTintId,
            ByteBufCodecs.stringUtf8(64), PlayerWerewolfAppearance::patternId,
            ByteBufCodecs.stringUtf8(64), PlayerWerewolfAppearance::patternTintId,
            ByteBufCodecs.stringUtf8(64), PlayerWerewolfAppearance::eyeId,
            PlayerWerewolfAppearance::fromPersisted
    );

    private final String furId;
    private final String furTintId;
    private final String patternId;
    private final String patternTintId;
    private final String eyeId;

    private PlayerWerewolfAppearance(
            String furId,
            String furTintId,
            String patternId,
            String patternTintId,
            String eyeId
    ) {
        this.furId = furId;
        this.furTintId = furTintId;
        this.patternId = patternId;
        this.patternTintId = patternTintId;
        this.eyeId = eyeId;
    }

    /**
     * Tolerant factory for disk persistence and S2C attachment sync.
     * Unknown, null, or removed identifiers fall back safely to canonical defaults.
     */
    public static PlayerWerewolfAppearance fromPersisted(
            String furId,
            String furTintId,
            String patternId,
            String patternTintId,
            String eyeId
    ) {
        return new PlayerWerewolfAppearance(
                WerewolfAppearanceOptions.sanitizeFur(furId),
                WerewolfAppearanceOptions.sanitizeFurTint(furTintId),
                WerewolfAppearanceOptions.sanitizePattern(patternId),
                WerewolfAppearanceOptions.sanitizePatternTint(patternTintId),
                WerewolfAppearanceOptions.sanitizeEye(eyeId)
        );
    }

    /**
     * Strict factory for server-side validation of C2S save requests.
     * Returns {@link Optional#empty()} if any identifier is unknown or invalid.
     */
    public static Optional<PlayerWerewolfAppearance> tryCreateStrict(
            String furId,
            String furTintId,
            String patternId,
            String patternTintId,
            String eyeId
    ) {
        if (!WerewolfAppearanceOptions.isValidCombination(furId, furTintId, patternId, patternTintId, eyeId)) {
            return Optional.empty();
        }
        return Optional.of(new PlayerWerewolfAppearance(furId, furTintId, patternId, patternTintId, eyeId));
    }

    public static PlayerWerewolfAppearance random(Random random) {
        return new PlayerWerewolfAppearance(
                WerewolfAppearanceOptions.randomFur(random),
                WerewolfAppearanceOptions.randomFurTint(random),
                WerewolfAppearanceOptions.randomPattern(random),
                WerewolfAppearanceOptions.randomPatternTint(random),
                WerewolfAppearanceOptions.randomEye(random)
        );
    }

    public String furId() {
        return furId;
    }

    public String furTintId() {
        return furTintId;
    }

    public String patternId() {
        return patternId;
    }

    public String patternTintId() {
        return patternTintId;
    }

    public String eyeId() {
        return eyeId;
    }

    public PlayerWerewolfAppearance withFur(String newFurId) {
        return new PlayerWerewolfAppearance(
                WerewolfAppearanceOptions.sanitizeFur(newFurId),
                this.furTintId, this.patternId, this.patternTintId, this.eyeId
        );
    }

    public PlayerWerewolfAppearance withFurTint(String newFurTintId) {
        return new PlayerWerewolfAppearance(
                this.furId, WerewolfAppearanceOptions.sanitizeFurTint(newFurTintId),
                this.patternId, this.patternTintId, this.eyeId
        );
    }

    public PlayerWerewolfAppearance withPattern(String newPatternId) {
        return new PlayerWerewolfAppearance(
                this.furId, this.furTintId,
                WerewolfAppearanceOptions.sanitizePattern(newPatternId),
                this.patternTintId, this.eyeId
        );
    }

    public PlayerWerewolfAppearance withPatternTint(String newPatternTintId) {
        return new PlayerWerewolfAppearance(
                this.furId, this.furTintId, this.patternId,
                WerewolfAppearanceOptions.sanitizePatternTint(newPatternTintId),
                this.eyeId
        );
    }

    public PlayerWerewolfAppearance withEye(String newEyeId) {
        return new PlayerWerewolfAppearance(
                this.furId, this.furTintId, this.patternId, this.patternTintId,
                WerewolfAppearanceOptions.sanitizeEye(newEyeId)
        );
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof PlayerWerewolfAppearance that)) return false;
        return furId.equals(that.furId)
                && furTintId.equals(that.furTintId)
                && patternId.equals(that.patternId)
                && patternTintId.equals(that.patternTintId)
                && eyeId.equals(that.eyeId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(furId, furTintId, patternId, patternTintId, eyeId);
    }

    @Override
    public String toString() {
        return "PlayerWerewolfAppearance{" +
                "fur='" + furId + '\'' +
                ", furTint='" + furTintId + '\'' +
                ", pattern='" + patternId + '\'' +
                ", patternTint='" + patternTintId + '\'' +
                ", eye='" + eyeId + '\'' +
                '}';
    }
}
