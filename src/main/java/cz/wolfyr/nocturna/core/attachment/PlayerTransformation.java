package cz.wolfyr.nocturna.core.attachment;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;

import java.util.Objects;
import java.util.Optional;

/**
 * Public player data attachment holding archetype and active transformation form.
 * Synchronized to all tracking clients to enable rendering custom models.
 */
public final class PlayerTransformation {
    public static final PlayerTransformation DEFAULT = new PlayerTransformation(Optional.empty(), NocturnaConstants.FORM_HUMAN);

    public static final MapCodec<PlayerTransformation> MAP_CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Identifier.CODEC.optionalFieldOf("archetype").forGetter(PlayerTransformation::getArchetypeId),
            Identifier.CODEC.optionalFieldOf("form", NocturnaConstants.FORM_HUMAN).forGetter(PlayerTransformation::getActiveFormId)
    ).apply(instance, PlayerTransformation::new));

    public static final Codec<PlayerTransformation> CODEC = MAP_CODEC.codec();

    public static final StreamCodec<ByteBuf, PlayerTransformation> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(Identifier.STREAM_CODEC), PlayerTransformation::getArchetypeId,
            Identifier.STREAM_CODEC, PlayerTransformation::getActiveFormId,
            PlayerTransformation::new
    );

    private final Optional<Identifier> archetypeId;
    private final Identifier activeFormId;

    public PlayerTransformation(Optional<Identifier> archetypeId, Identifier activeFormId) {
        this.archetypeId = Objects.requireNonNull(archetypeId, "archetypeId cannot be null");
        this.activeFormId = Objects.requireNonNull(activeFormId, "activeFormId cannot be null");
    }

    public Optional<Identifier> getArchetypeId() {
        return archetypeId;
    }

    public Identifier getActiveFormId() {
        return activeFormId;
    }

    public boolean hasArchetype() {
        return archetypeId.isPresent();
    }

    public boolean isArchetype(Identifier expected) {
        return archetypeId.map(id -> id.equals(expected)).orElse(false);
    }

    public boolean isForm(Identifier expected) {
        return activeFormId.equals(expected);
    }

    public boolean isHuman() {
        return activeFormId.equals(NocturnaConstants.FORM_HUMAN);
    }

    public PlayerTransformation withArchetype(Identifier newArchetype) {
        return new PlayerTransformation(Optional.ofNullable(newArchetype), this.activeFormId);
    }

    public PlayerTransformation withoutArchetype() {
        return new PlayerTransformation(Optional.empty(), NocturnaConstants.FORM_HUMAN);
    }

    public PlayerTransformation withForm(Identifier newForm) {
        return new PlayerTransformation(this.archetypeId, newForm);
    }

    /**
     * Resets active form to human on respawn while preserving chosen archetype.
     */
    public PlayerTransformation resetFormOnDeath() {
        return new PlayerTransformation(this.archetypeId, NocturnaConstants.FORM_HUMAN);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PlayerTransformation that = (PlayerTransformation) o;
        return archetypeId.equals(that.archetypeId) && activeFormId.equals(that.activeFormId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(archetypeId, activeFormId);
    }

    @Override
    public String toString() {
        return "PlayerTransformation{" +
                "archetype=" + archetypeId.map(Identifier::toString).orElse("none") +
                ", form=" + activeFormId +
                '}';
    }
}
