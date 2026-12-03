package cz.wolfyr.nocturna.core.entity;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class WildWerewolfRulesTest {

    @Test
    void staysHumanDuringDayWithoutProvocation() {
        assertFalse(WildWerewolfRules.shouldBeDireForm(true, 6000L, 0, false, false));
        assertFalse(WildWerewolfRules.shouldBeDireForm(true, 1000L, 0, false, false));
    }

    @Test
    void transformsToDireFormOnFullMoonNightInOverworld() {
        assertTrue(WildWerewolfRules.shouldBeDireForm(true, 18000L, 0, false, false));
        assertFalse(WildWerewolfRules.shouldBeDireForm(true, 18000L, 1, false, false));
        assertFalse(WildWerewolfRules.shouldBeDireForm(false, 18000L, 0, false, false));
    }

    @Test
    void transformsImmediatelyWhenProvokedBySilverOrHasTarget() {
        assertTrue(WildWerewolfRules.shouldBeDireForm(true, 6000L, 4, true, false));
        assertTrue(WildWerewolfRules.shouldBeDireForm(true, 6000L, 4, false, true));
    }

    @Test
    void infectionChanceAndEligibility() {
        assertTrue(WildWerewolfRules.canInfectTarget(true, false, false, 0.10D));
        assertTrue(WildWerewolfRules.canInfectTarget(true, false, false, 0.34D));
        assertFalse(WildWerewolfRules.canInfectTarget(true, false, false, 0.35D));
        assertFalse(WildWerewolfRules.canInfectTarget(false, false, false, 0.10D));
        assertFalse(WildWerewolfRules.canInfectTarget(true, true, false, 0.10D));
        assertFalse(WildWerewolfRules.canInfectTarget(true, false, true, 0.10D));
    }

    @Test
    void villageSpawnReplacementRespectsLimits() {
        assertTrue(WildWerewolfRules.canReplaceVillageSpawn(true, false, false, false, 0.05D));
        assertFalse(WildWerewolfRules.canReplaceVillageSpawn(false, false, false, false, 0.05D));
        assertFalse(WildWerewolfRules.canReplaceVillageSpawn(true, true, false, false, 0.05D));
        assertFalse(WildWerewolfRules.canReplaceVillageSpawn(true, false, true, false, 0.05D));
        assertFalse(WildWerewolfRules.canReplaceVillageSpawn(true, false, false, true, 0.05D));
        assertFalse(WildWerewolfRules.canReplaceVillageSpawn(true, false, false, false, 0.10D));
    }

    @Test
    void biomeVariantMappingFallsBackToPale() {
        assertEquals(WildWerewolfRules.WerewolfVariant.ASHEN,
                WildWerewolfRules.WerewolfVariant.fromBiomePath("snowy_taiga"));
        assertEquals(WildWerewolfRules.WerewolfVariant.BLACK,
                WildWerewolfRules.WerewolfVariant.fromBiomePath("old_growth_pine_taiga"));
        assertEquals(WildWerewolfRules.WerewolfVariant.CHESTNUT,
                WildWerewolfRules.WerewolfVariant.fromBiomePath("taiga"));
        assertEquals(WildWerewolfRules.WerewolfVariant.WOODS,
                WildWerewolfRules.WerewolfVariant.fromBiomePath("dark_forest"));
        assertEquals(WildWerewolfRules.WerewolfVariant.PALE,
                WildWerewolfRules.WerewolfVariant.fromBiomePath("plains"));
    }

    @Test
    void clampLoadedHealthPreservesDamagedNpcAndClampsAboveMax() {
        assertEquals(12.5F, WildWerewolfRules.clampLoadedHealth(12.5F, 30.0D), 0.001F);
        assertEquals(30.0F, WildWerewolfRules.clampLoadedHealth(45.0F, 30.0D), 0.001F);
        assertEquals(0.0F, WildWerewolfRules.clampLoadedHealth(0.0F, 30.0D), 0.001F);
    }
}
