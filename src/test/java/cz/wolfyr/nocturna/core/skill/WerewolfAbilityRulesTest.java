package cz.wolfyr.nocturna.core.skill;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WerewolfAbilityRulesTest {

    @Test
    void poisonAndWitherReductions() {
        assertEquals(5.0F, WerewolfAbilityRules.applyPoisonWitherMultiplier(10.0F, true, false, true, false, false), 1e-4F);
        assertEquals(0.0F, WerewolfAbilityRules.applyPoisonWitherMultiplier(10.0F, true, false, true, true, false), 1e-4F);
        assertEquals(4.0F, WerewolfAbilityRules.applyPoisonWitherMultiplier(10.0F, false, true, false, false, true), 1e-4F);
        assertEquals(10.0F, WerewolfAbilityRules.applyPoisonWitherMultiplier(10.0F, false, false, true, true, true), 1e-4F);
    }

    @Test
    void defensiveAbilityReductionsDoNotStackAndRespectSilver() {
        // Hyper Armor alone vs normal = -50%
        assertEquals(5.0F, WerewolfAbilityRules.applyDefensiveAbilityReduction(10.0F, true, false, false), 1e-4F);
        // Hyper Armor alone vs silver = -25%
        assertEquals(7.5F, WerewolfAbilityRules.applyDefensiveAbilityReduction(10.0F, true, false, true), 1e-4F);
        // Survival Instinct alone = -30%
        assertEquals(7.0F, WerewolfAbilityRules.applyDefensiveAbilityReduction(10.0F, false, true, false), 1e-4F);
        // Both active vs normal -> stronger wins (-50%, not -80%)
        assertEquals(5.0F, WerewolfAbilityRules.applyDefensiveAbilityReduction(10.0F, true, true, false), 1e-4F);
        // Both active vs silver -> Survival Instinct (-30%) is stronger than Hyper Armor vs silver (-25%)
        assertEquals(7.0F, WerewolfAbilityRules.applyDefensiveAbilityReduction(10.0F, true, true, true), 1e-4F);
    }

    @Test
    void survivalInstinctTriggerThreshold() {
        assertTrue(WerewolfAbilityRules.shouldTriggerSurvivalInstinct(3.0F, 20.0F, true));
        assertFalse(WerewolfAbilityRules.shouldTriggerSurvivalInstinct(3.1F, 20.0F, true));
        assertFalse(WerewolfAbilityRules.shouldTriggerSurvivalInstinct(2.0F, 20.0F, false));
        assertFalse(WerewolfAbilityRules.shouldTriggerSurvivalInstinct(0.0F, 20.0F, true));
    }

    @Test
    void packSpiritStacksCapAtFour() {
        assertEquals(0, WerewolfAbilityRules.calculatePackSpiritStacks(-2));
        assertEquals(0, WerewolfAbilityRules.calculatePackSpiritStacks(0));
        assertEquals(3, WerewolfAbilityRules.calculatePackSpiritStacks(3));
        assertEquals(4, WerewolfAbilityRules.calculatePackSpiritStacks(4));
        assertEquals(4, WerewolfAbilityRules.calculatePackSpiritStacks(10));
    }

    @Test
    void activeAbilitySelectionAndCycling() {
        Set<Identifier> unlocked = Set.of(
                WerewolfSkills.WOLF_FORM,
                WerewolfSkills.BESTIAL_RAGE,
                WerewolfSkills.ALPHA_STRIKE
        );

        // Auto-select first unlocked when none selected
        assertEquals(Optional.of(WerewolfSkills.BESTIAL_RAGE),
                WerewolfAbilityRules.resolveActiveAbilityToActivate(Optional.empty(), unlocked));

        // Cycle forward and wrap around
        Optional<Identifier> first = WerewolfAbilityRules.cycleSelectedActiveAbility(Optional.empty(), unlocked);
        assertEquals(Optional.of(WerewolfSkills.BESTIAL_RAGE), first);

        Optional<Identifier> second = WerewolfAbilityRules.cycleSelectedActiveAbility(first, unlocked);
        assertEquals(Optional.of(WerewolfSkills.ALPHA_STRIKE), second);

        Optional<Identifier> wrapped = WerewolfAbilityRules.cycleSelectedActiveAbility(second, unlocked);
        assertEquals(Optional.of(WerewolfSkills.BESTIAL_RAGE), wrapped);
    }
}
