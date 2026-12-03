package cz.wolfyr.nocturna.core.transformation;

import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.item.PendantData;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class MoonCycleAndPendantTest {

    @Test
    void testMoonPhaseHelperNightAndFullMoon() {
        assertFalse(MoonPhaseHelper.isNight(12499L));
        assertTrue(MoonPhaseHelper.isNight(12500L));
        assertTrue(MoonPhaseHelper.isNight(18000L));
        assertTrue(MoonPhaseHelper.isNight(23500L));
        assertFalse(MoonPhaseHelper.isNight(23501L));
        assertFalse(MoonPhaseHelper.isNight(24000L + 6000L));
        assertTrue(MoonPhaseHelper.isNight(24000L + 13000L));

        assertTrue(MoonPhaseHelper.isFullMoon(0));
        assertFalse(MoonPhaseHelper.isFullMoon(1));
        assertFalse(MoonPhaseHelper.isFullMoon(4));

        assertTrue(MoonPhaseHelper.isFullMoonApproaching(11000L, 0));
        assertTrue(MoonPhaseHelper.isFullMoonApproaching(12499L, 0));
        assertFalse(MoonPhaseHelper.isFullMoonApproaching(10999L, 0));
        assertFalse(MoonPhaseHelper.isFullMoonApproaching(12500L, 0));
        assertFalse(MoonPhaseHelper.isFullMoonApproaching(11500L, 1));
    }

    @Test
    void testTransformationRulesAndCreativeException() {
        // Creative bypasses all restrictions
        assertTrue(TransformationRules.canManualTransform(true, 1, false, false, false));

        // Level 1-4 Survival: locked unless voluntary_shapeshifter or pendant grant
        assertFalse(TransformationRules.canManualTransform(false, 1, true, false, false));
        assertFalse(TransformationRules.canManualTransform(false, 4, true, false, false));
        assertTrue(TransformationRules.canManualTransform(false, 2, false, false, true));
        assertTrue(TransformationRules.canManualTransform(false, 1, false, true, false));

        // Level 5+ Survival: allowed at night, locked during day without skill/pendant
        assertFalse(TransformationRules.canManualTransform(false, 5, false, false, false));
        assertTrue(TransformationRules.canManualTransform(false, 5, true, false, false));

        // Forced full moon
        assertFalse(TransformationRules.shouldForceFullMoonTransform(true, true, false, false, false));
        assertTrue(TransformationRules.shouldForceFullMoonTransform(false, true, false, false, false));
        assertFalse(TransformationRules.shouldForceFullMoonTransform(false, true, true, false, false));
        assertFalse(TransformationRules.shouldForceFullMoonTransform(false, true, false, true, false));
        assertFalse(TransformationRules.shouldForceFullMoonTransform(false, true, false, false, true));

        // Moon Servant tax
        assertTrue(TransformationRules.shouldApplyMoonServantTax(false, true, true, true, false));
        assertFalse(TransformationRules.shouldApplyMoonServantTax(false, true, false, true, false));
        assertFalse(TransformationRules.shouldApplyMoonServantTax(false, true, true, true, true));
        assertFalse(TransformationRules.shouldApplyMoonServantTax(true, true, true, true, false));
    }

    @Test
    void testArmorStripDamageAndFullMoonXp() {
        assertEquals(0, TransformationRules.calculateArmorStripDamage(0));
        assertEquals(1, TransformationRules.calculateArmorStripDamage(10));
        assertEquals(8, TransformationRules.calculateArmorStripDamage(165)); // ~5% of 165 = 8.25 -> 8
        assertEquals(18, TransformationRules.calculateArmorStripDamage(363)); // ~5% of 363 = 18.15 -> 18

        assertEquals(10, TransformationRules.calculateFullMoonXp(10, false, true));
        assertEquals(10, TransformationRules.calculateFullMoonXp(10, true, false));
        assertEquals(15, TransformationRules.calculateFullMoonXp(10, true, true));
    }

    @Test
    void testMoonPendantThreeStates() {
        UUID owner = UUID.randomUUID();
        UUID other = UUID.randomUUID();
        UUID pendant1 = UUID.randomUUID();
        UUID pendant2 = UUID.randomUUID();

        // 1. UNBOUND
        assertEquals(PendantData.PendantState.UNBOUND,
                PendantData.UNBOUND.evaluateState(owner, Optional.empty()));

        // 2. BOUND
        PendantData bound = new PendantData(Optional.of(owner), Optional.of(pendant1), true);
        assertEquals(PendantData.PendantState.BOUND,
                bound.evaluateState(owner, Optional.of(pendant1)));

        // 3. EXHAUSTED (superseded by pendant2)
        assertEquals(PendantData.PendantState.EXHAUSTED,
                bound.evaluateState(owner, Optional.of(pendant2)));
        assertEquals(PendantData.PendantState.EXHAUSTED,
                bound.evaluateState(owner, Optional.empty()));

        // 4. FOREIGN (different player)
        assertEquals(PendantData.PendantState.FOREIGN,
                bound.evaluateState(other, Optional.of(pendant1)));
    }

    @Test
    void testPendantChargeConsumptionRequiresRealSuccessfulTransform() {
        PlayerProgression prog = PlayerProgression.DEFAULT.withPendantCharges(1);

        // Failed transform or no-op (already in target form) must NOT consume charge
        assertTrue(MoonPendantRechargeTracker.consumeChargeIfTransformed(prog, false, false).isEmpty());
        assertTrue(MoonPendantRechargeTracker.consumeChargeIfTransformed(prog, true, true).isEmpty());

        // Real successful transform consumes 1 charge
        var consumed = MoonPendantRechargeTracker.consumeChargeIfTransformed(prog, false, true);
        assertTrue(consumed.isPresent());
        assertEquals(0, consumed.get().getPendantCharges());
    }

    @Test
    void testMoonPendantRechargeRequires200ConsecutiveTicksAndValidConditions() {
        var tracker = new MoonPendantRechargeTracker();
        UUID playerId = UUID.randomUUID();

        // Missing matching pendant or wrong conditions -> cannot recharge
        assertFalse(MoonPendantRechargeTracker.canRecharge(true, true, true, true, true, false, 0, 1));
        assertFalse(MoonPendantRechargeTracker.canRecharge(true, true, false, true, true, true, 0, 1));
        assertFalse(MoonPendantRechargeTracker.canRecharge(true, true, true, false, true, true, 0, 1));
        assertFalse(MoonPendantRechargeTracker.canRecharge(true, true, true, true, false, true, 0, 1));
        assertFalse(MoonPendantRechargeTracker.canRecharge(true, true, true, true, true, true, 1, 1));
        assertTrue(MoonPendantRechargeTracker.canRecharge(true, true, true, true, true, true, 0, 1));

        // 199 ticks is not enough
        for (int i = 0; i < 199; i++) {
            assertFalse(tracker.tick(playerId, true));
        }
        assertEquals(199, tracker.getTicks(playerId));

        // Interruption resets progress to 0
        assertFalse(tracker.tick(playerId, false));
        assertEquals(0, tracker.getTicks(playerId));

        // 200 consecutive ticks completes on the 200th tick
        for (int i = 0; i < 199; i++) {
            assertFalse(tracker.tick(playerId, true));
        }
        assertTrue(tracker.tick(playerId, true));
        assertEquals(0, tracker.getTicks(playerId));
    }
}
