package cz.wolfyr.nocturna.core.combat;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DaggerCombatRulesTest {

    @Test
    void mainHandUsePassesToOffhandWhenDualWieldingDaggers() {
        assertTrue(DaggerCombatRules.shouldPassMainHandUse(true, true));
        assertFalse(DaggerCombatRules.shouldPassMainHandUse(true, false));
        assertFalse(DaggerCombatRules.shouldPassMainHandUse(false, true));
    }

    @Test
    void shortRightClickInOffhandWithDaggerTriggersOffhandStrike() {
        assertTrue(DaggerCombatRules.isDualWieldOffhandStrike(0, true, true));
        assertTrue(DaggerCombatRules.isDualWieldOffhandStrike(7, true, true));
    }

    @Test
    void heldEightTicksOrMoreDoesNotTriggerOffhandStrike() {
        assertFalse(DaggerCombatRules.isDualWieldOffhandStrike(8, true, true));
        assertFalse(DaggerCombatRules.isDualWieldOffhandStrike(15, true, true));
    }

    @Test
    void mainHandUseOrNonDaggerOffhandDoesNotTriggerOffhandStrike() {
        assertFalse(DaggerCombatRules.isDualWieldOffhandStrike(3, false, true));
        assertFalse(DaggerCombatRules.isDualWieldOffhandStrike(3, true, false));
    }

    @Test
    void heldEightTicksOrMoreTriggersThrownAttack() {
        assertFalse(DaggerCombatRules.isThrownAttack(7));
        assertTrue(DaggerCombatRules.isThrownAttack(8));
        assertTrue(DaggerCombatRules.isThrownAttack(20));
    }

    @Test
    void thrownDamageAppliesSilverMultiplierOnlyToWerewolves() {
        assertEquals(5.0F * cz.wolfyr.nocturna.core.util.NocturnaConstants.WEREWOLF_SILVER_DAMAGE_MULTIPLIER, DaggerCombatRules.computeThrownDamage(5.0F, true, true), 0.001F);
        assertEquals(5.0F, DaggerCombatRules.computeThrownDamage(5.0F, false, true), 0.001F);
        assertEquals(5.0F, DaggerCombatRules.computeThrownDamage(5.0F, true, false), 0.001F);
    }

    @Test
    void offhandDamageAppliesSilverMultiplierOnlyToWerewolves() {
        assertEquals(4.0F * cz.wolfyr.nocturna.core.util.NocturnaConstants.WEREWOLF_SILVER_DAMAGE_MULTIPLIER, DaggerCombatRules.computeOffhandDamage(4.0F, true, true), 0.001F);
        assertEquals(4.0F, DaggerCombatRules.computeOffhandDamage(4.0F, false, true), 0.001F);
    }
}
