package cz.wolfyr.nocturna.core.skill;

import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Pure, testable rules for werewolf Defense, Core, and Pack abilities
 * as well as active ability selection and cycling.
 */
public final class WerewolfAbilityRules {

    public static float applyPoisonWitherMultiplier(
            float incomingDamage,
            boolean isPoison,
            boolean isWither,
            boolean hasPoison1,
            boolean hasPoison2,
            boolean hasWitherReduction
    ) {
        if (incomingDamage <= 0.0F) {
            return incomingDamage;
        }
        if (isPoison) {
            if (hasPoison2) {
                return 0.0F;
            }
            if (hasPoison1) {
                return incomingDamage * 0.5F;
            }
        }
        if (isWither && hasWitherReduction) {
            return incomingDamage * 0.4F;
        }
        return incomingDamage;
    }

    /**
     * Applies only the stronger active defensive reduction (never stacks them).
     * Hyper Armor: -50% normal damage (* 0.50F), -25% against silver (* 0.75F).
     * Survival Instinct: -30% (* 0.70F).
     */
    public static float applyDefensiveAbilityReduction(
            float incomingDamage,
            boolean hyperArmorActive,
            boolean survivalInstinctActive,
            boolean isSilverAttack
    ) {
        if (incomingDamage <= 0.0F) {
            return incomingDamage;
        }
        float multiplier = 1.0F;
        if (hyperArmorActive) {
            multiplier = Math.min(multiplier, isSilverAttack ? 0.75F : 0.50F);
        }
        if (survivalInstinctActive) {
            multiplier = Math.min(multiplier, 0.70F);
        }
        return incomingDamage * multiplier;
    }

    public static boolean shouldTriggerSurvivalInstinct(float currentHealth, float maxHealth, boolean cooldownReady) {
        if (!cooldownReady || maxHealth <= 0.0F || currentHealth <= 0.0F) {
            return false;
        }
        return (currentHealth / maxHealth) <= 0.15F;
    }

    public static int calculatePackSpiritStacks(int nearbyAllies) {
        return Math.min(4, Math.max(0, nearbyAllies));
    }

    public static List<Identifier> getUnlockedCyclableAbilities(Set<Identifier> unlockedAbilities) {
        return AbilitySelectionRules.getUnlockedCyclableAbilities(
                unlockedAbilities,
                WerewolfSkills.CYCLABLE_ACTIVE_ABILITIES
        );
    }

    public static Optional<Identifier> resolveActiveAbilityToActivate(
            Optional<Identifier> currentSelection,
            Set<Identifier> unlockedAbilities
    ) {
        return AbilitySelectionRules.resolveActiveAbilityToActivate(
                currentSelection,
                unlockedAbilities,
                WerewolfSkills.CYCLABLE_ACTIVE_ABILITIES
        );
    }

    public static Optional<Identifier> cycleSelectedActiveAbility(
            Optional<Identifier> currentSelection,
            Set<Identifier> unlockedAbilities
    ) {
        return AbilitySelectionRules.cycleSelectedActiveAbility(
                currentSelection,
                unlockedAbilities,
                WerewolfSkills.CYCLABLE_ACTIVE_ABILITIES
        );
    }

    private WerewolfAbilityRules() {}
}
