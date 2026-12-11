package cz.wolfyr.nocturna.core.skill;

import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Pure, archetype-agnostic rules for resolving and cycling unlocked active abilities.
 */
public final class AbilitySelectionRules {

    private AbilitySelectionRules() {}

    public static List<Identifier> getUnlockedCyclableAbilities(
            Set<Identifier> unlockedAbilities,
            List<Identifier> cyclableOrder
    ) {
        List<Identifier> result = new ArrayList<>();
        for (Identifier id : cyclableOrder) {
            if (unlockedAbilities.contains(id)) {
                result.add(id);
            }
        }
        return result;
    }

    public static Optional<Identifier> resolveActiveAbilityToActivate(
            Optional<Identifier> currentSelection,
            Set<Identifier> unlockedAbilities,
            List<Identifier> cyclableOrder
    ) {
        List<Identifier> unlocked = getUnlockedCyclableAbilities(unlockedAbilities, cyclableOrder);
        if (unlocked.isEmpty()) {
            return Optional.empty();
        }
        if (currentSelection.isPresent() && unlocked.contains(currentSelection.get())) {
            return currentSelection;
        }
        return Optional.of(unlocked.get(0));
    }

    public static Optional<Identifier> cycleSelectedActiveAbility(
            Optional<Identifier> currentSelection,
            Set<Identifier> unlockedAbilities,
            List<Identifier> cyclableOrder
    ) {
        List<Identifier> unlocked = getUnlockedCyclableAbilities(unlockedAbilities, cyclableOrder);
        if (unlocked.isEmpty()) {
            return Optional.empty();
        }
        if (currentSelection.isEmpty()) {
            return Optional.of(unlocked.get(0));
        }
        int idx = unlocked.indexOf(currentSelection.get());
        if (idx < 0) {
            return Optional.of(unlocked.get(0));
        }
        return Optional.of(unlocked.get((idx + 1) % unlocked.size()));
    }
}
