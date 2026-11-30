package cz.wolfyr.nocturna.core.quest;

import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Immutable definition of a quest step in an archetype's storyline.
 */
public record QuestDefinition(
        Identifier id,
        Identifier archetypeId,
        Set<Identifier> prerequisites,
        PrerequisiteMode prerequisiteMode,
        Optional<KarmaAlignment> requiredAlignment,
        int targetCount,
        int xpReward,
        int skillPointReward,
        List<Identifier> hiddenPassiveChoices
) {
    public enum PrerequisiteMode {
        ALL,
        ANY
    }

    public QuestDefinition {
        prerequisites = Set.copyOf(prerequisites);
        hiddenPassiveChoices = List.copyOf(hiddenPassiveChoices);
        targetCount = Math.max(1, targetCount);
        xpReward = Math.max(0, xpReward);
        skillPointReward = Math.max(0, skillPointReward);
    }
}
