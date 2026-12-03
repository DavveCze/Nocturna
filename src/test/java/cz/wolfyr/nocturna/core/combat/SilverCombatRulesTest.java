package cz.wolfyr.nocturna.core.combat;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SilverCombatRulesTest {

    @Test
    void silverSensitivityCoversBothWildWerewolfAndWerewolfArchetype() {
        assertTrue(SilverCombatRules.isSilverSensitiveTarget(true, false));
        assertTrue(SilverCombatRules.isSilverSensitiveTarget(false, true));
        assertTrue(SilverCombatRules.isSilverSensitiveTarget(true, true));
        assertFalse(SilverCombatRules.isSilverSensitiveTarget(false, false));
    }

    @Test
    void werewolfHitBySilverWeaponReceivesMultipliedDamage() {
        float base = 6.0F;
        float result = SilverCombatRules.applySilverWeakness(base, true, true);
        assertEquals(base * NocturnaConstants.WEREWOLF_SILVER_DAMAGE_MULTIPLIER, result, 0.0001F);
    }

    @Test
    void werewolfHitByNormalWeaponReceivesUnchangedDamage() {
        float base = 6.0F;
        float result = SilverCombatRules.applySilverWeakness(base, true, false);
        assertEquals(base, result, 0.0001F);
    }

    @Test
    void humanHitBySilverWeaponReceivesUnchangedDamage() {
        float base = 6.0F;
        float result = SilverCombatRules.applySilverWeakness(base, false, true);
        assertEquals(base, result, 0.0001F);
    }

    @Test
    void zeroOrNegativeDamageIsNotMultiplied() {
        assertEquals(0.0F, SilverCombatRules.applySilverWeakness(0.0F, true, true), 0.0001F);
        assertEquals(-3.0F, SilverCombatRules.applySilverWeakness(-3.0F, true, true), 0.0001F);
    }
}
