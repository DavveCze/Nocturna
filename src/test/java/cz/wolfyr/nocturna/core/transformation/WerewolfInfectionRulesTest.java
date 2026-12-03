package cz.wolfyr.nocturna.core.transformation;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WerewolfInfectionRulesTest {

    @Test
    void triggersForHumanWithWolfGiftInOverworldOnFullMoonNight() {
        assertTrue(WerewolfInfectionRules.shouldTriggerFirstTransformation(
                false, true, true, true, true));
    }

    @Test
    void doesNotTriggerIfAlreadyWerewolf() {
        assertFalse(WerewolfInfectionRules.shouldTriggerFirstTransformation(
                true, true, true, true, true));
    }

    @Test
    void doesNotTriggerWithoutWolfGift() {
        assertFalse(WerewolfInfectionRules.shouldTriggerFirstTransformation(
                false, false, true, true, true));
    }

    @Test
    void doesNotTriggerOutsideOverworld() {
        assertFalse(WerewolfInfectionRules.shouldTriggerFirstTransformation(
                false, true, false, true, true));
    }

    @Test
    void doesNotTriggerDuringDay() {
        assertFalse(WerewolfInfectionRules.shouldTriggerFirstTransformation(
                false, true, true, false, true));
    }

    @Test
    void doesNotTriggerOnNonFullMoonNight() {
        assertFalse(WerewolfInfectionRules.shouldTriggerFirstTransformation(
                false, true, true, true, false));
    }

    @Test
    void elixirInfectionRespectsChanceThreshold() {
        assertTrue(WerewolfInfectionRules.rollElixirInfection(0.0, 0.5));
        assertTrue(WerewolfInfectionRules.rollElixirInfection(0.499, 0.5));
        assertFalse(WerewolfInfectionRules.rollElixirInfection(0.5, 0.5));
        assertFalse(WerewolfInfectionRules.rollElixirInfection(0.99, 0.5));
    }

    @Test
    void firstTransformationDamageIsSixtyPercentOfMaxHealth() {
        assertEquals(12.0F, WerewolfInfectionRules.calculateFirstTransformationDamage(20.0F, 0.60F), 0.001F);
        assertEquals(0.0F, WerewolfInfectionRules.calculateFirstTransformationDamage(0.0F, 0.60F), 0.001F);
    }

    @Test
    void notWorthyWhenDyingWithWolfGiftOrRejectionDamage() {
        assertTrue(WerewolfInfectionRules.isNotWorthyOnDeath(true, false, false, -1L, 5L, false, false));
        assertTrue(WerewolfInfectionRules.isNotWorthyOnDeath(false, true, false, -1L, 8L, true, true));
    }

    @Test
    void notWorthyWhenDyingDuringFirstFullMoonNight() {
        assertTrue(WerewolfInfectionRules.isNotWorthyOnDeath(false, false, true, 8L, 8L, true, true));
    }

    @Test
    void worthyWhenDyingOnLaterDayAfterFirstFullMoon() {
        assertFalse(WerewolfInfectionRules.isNotWorthyOnDeath(false, false, true, 8L, 9L, true, false));
        assertFalse(WerewolfInfectionRules.isNotWorthyOnDeath(false, false, true, 8L, 16L, true, true));
        assertFalse(WerewolfInfectionRules.isNotWorthyOnDeath(false, false, true, 8L, 8L, false, true));
    }

    @Test
    void doesNotTriggerForAnyExistingArchetype() {
        // Even if infected earlier, gaining another archetype prevents overwriting it
        assertFalse(WerewolfInfectionRules.shouldTriggerFirstTransformation(true, true, true, true, true, -1L, 8L));
    }

    @Test
    void finiteInfectionDurationReachesFirstEligibleFullMoonAtEdgeTimings() {
        // Infected during full moon night on day 0 (12500): day 0 is skipped, next eligible is day 8 night (day 8 * 24000 + 12500 = 204500)
        long infectedOnFullMoon = 12500L;
        int durationFullMoon = WerewolfInfectionRules.calculateWolfGiftDurationTicks(infectedOnFullMoon);
        assertTrue(durationFullMoon > WerewolfInfectionRules.WOLF_GIFT_DURATION_TICKS);
        assertTrue(infectedOnFullMoon + durationFullMoon > 8L * 24000L + MoonPhaseHelper.NIGHT_START);
        assertTrue(durationFullMoon < 240000); // Finite, not permanent

        // Infected on day 1 morning (24000): 168000 ticks would expire at day 8 morning (192000), before night (204500)
        long infectedDay1Morning = 24000L;
        int durationDay1 = WerewolfInfectionRules.calculateWolfGiftDurationTicks(infectedDay1Morning);
        assertTrue(infectedDay1Morning + durationDay1 > 8L * 24000L + MoonPhaseHelper.NIGHT_START);

        // Infected on day 4 (96000): default 168000 ticks easily reaches day 8 night (204500)
        assertEquals(WerewolfInfectionRules.WOLF_GIFT_DURATION_TICKS,
                WerewolfInfectionRules.calculateWolfGiftDurationTicks(4L * 24000L));
    }
}
