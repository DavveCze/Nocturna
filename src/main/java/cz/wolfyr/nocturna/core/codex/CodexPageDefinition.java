package cz.wolfyr.nocturna.core.codex;

import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import net.minecraft.resources.Identifier;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Immutable definition of an unlockable lore/guide page in an archetype's codex.
 */
public record CodexPageDefinition(
        Identifier id,
        Identifier archetypeId,
        String titleKey,
        String bodyKey,
        Set<Identifier> requiredAnyQuest,
        Optional<KarmaAlignment> requiredAlignment
) {
    public CodexPageDefinition {
        Objects.requireNonNull(id, "id cannot be null");
        Objects.requireNonNull(archetypeId, "archetypeId cannot be null");
        Objects.requireNonNull(titleKey, "titleKey cannot be null");
        Objects.requireNonNull(bodyKey, "bodyKey cannot be null");
        requiredAnyQuest = Set.copyOf(Objects.requireNonNull(requiredAnyQuest, "requiredAnyQuest cannot be null"));
        Objects.requireNonNull(requiredAlignment, "requiredAlignment cannot be null");
    }
}
