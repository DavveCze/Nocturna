package cz.wolfyr.nocturna.hunters.entity;

import cz.wolfyr.nocturna.hunters.HunterBehaviorRules;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HunterWeaponSwitchTest {

    @Test
    void switchesToMeleeAtOrBelowFiveBlocks() {
        assertFalse(HunterBehaviorRules.shouldUseRangedWeapon(5.0D, true));
        assertFalse(HunterBehaviorRules.shouldUseRangedWeapon(2.5D, true));
        assertFalse(HunterBehaviorRules.shouldUseRangedWeapon(5.0D, false));
    }

    @Test
    void switchesToRangedAtOrAboveEightBlocks() {
        assertTrue(HunterBehaviorRules.shouldUseRangedWeapon(8.0D, false));
        assertTrue(HunterBehaviorRules.shouldUseRangedWeapon(15.0D, false));
        assertTrue(HunterBehaviorRules.shouldUseRangedWeapon(8.0D, true));
    }

    @Test
    void preservesCurrentWeaponWithinHysteresisBand() {
        assertTrue(HunterBehaviorRules.shouldUseRangedWeapon(6.5D, true));
        assertFalse(HunterBehaviorRules.shouldUseRangedWeapon(6.5D, false));
        assertTrue(HunterBehaviorRules.shouldUseRangedWeapon(5.1D, true));
        assertFalse(HunterBehaviorRules.shouldUseRangedWeapon(7.9D, false));
    }
}
