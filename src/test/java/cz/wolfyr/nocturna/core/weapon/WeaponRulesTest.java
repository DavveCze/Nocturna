package cz.wolfyr.nocturna.core.weapon;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WeaponRulesTest {

    @Test
    void hunterExclusiveWeaponDealsHalfDamageWithoutHunterArchetype() {
        WeaponRequirement nodachi = WeaponRequirement.hunter(WeaponStyle.LIGHT, false, 0.25F, false, 0.0F, 1.0F, 12.0F, 3);

        float untrained = WeaponRules.calculateDamageMultiplier(nodachi, false, false, false, false);
        float trained = WeaponRules.calculateDamageMultiplier(nodachi, false, true, false, false);
        float creative = WeaponRules.calculateDamageMultiplier(nodachi, true, false, false, false);

        assertEquals(0.50F, untrained, 0.001F);
        assertEquals(1.00F, trained, 0.001F);
        assertEquals(1.00F, creative, 0.001F);
        assertTrue(WeaponRules.shouldShowHunterWarning(nodachi, false, false));
        assertFalse(WeaponRules.shouldShowHunterWarning(nodachi, false, true));
        assertFalse(WeaponRules.shouldShowHunterWarning(nodachi, true, false));
    }

    @Test
    void twoHandedWeaponWithOffhandAppliesQuarterPenalty() {
        WeaponRequirement twoHandedSword = WeaponRequirement.universalBlocking(WeaponStyle.TWO_HANDED, false, 18.0F, 4);

        float withOffhand = WeaponRules.calculateDamageMultiplier(twoHandedSword, false, false, true, false);
        float emptyOffhand = WeaponRules.calculateDamageMultiplier(twoHandedSword, false, false, false, false);

        assertEquals(0.75F, withOffhand, 0.001F);
        assertEquals(1.00F, emptyOffhand, 0.001F);
    }

    @Test
    void twoHandedHunterWeaponStacksBothPenaltiesForUntrainedPlayer() {
        WeaponRequirement warHammer = WeaponRequirement.hunter(WeaponStyle.TWO_HANDED, true, 0.0F, false, 1.4F, 1.0F, 28.0F, 5);

        float stacked = WeaponRules.calculateDamageMultiplier(warHammer, false, false, true, false);
        assertEquals(0.375F, stacked, 0.001F);
    }

    @Test
    void fistBoxerDealsTripleDamageToUndeadAndSpirits() {
        WeaponRequirement silverFistBoxer = WeaponRequirement.hunter(WeaponStyle.LIGHT, true, 0.0F, false, 0.0F, 3.0F, 0.0F, 0);

        float vsUndeadTrained = WeaponRules.calculateDamageMultiplier(silverFistBoxer, false, true, false, true);
        float vsLivingTrained = WeaponRules.calculateDamageMultiplier(silverFistBoxer, false, true, false, false);

        assertEquals(3.0F, vsUndeadTrained, 0.001F);
        assertEquals(1.0F, vsLivingTrained, 0.001F);
        assertTrue(silverFistBoxer.silver());
        assertFalse(silverFistBoxer.canBlock());
    }

    @Test
    void blockQuotaExhaustsOnMaxHitsOrMaxDamageWhicheverComesFirst() {
        WeaponRequirement nodachi = WeaponRequirement.hunter(WeaponStyle.LIGHT, false, 0.25F, false, 0.0F, 1.0F, 12.0F, 3);
        WeaponRequirement warHammer = WeaponRequirement.hunter(WeaponStyle.TWO_HANDED, false, 0.0F, false, 1.4F, 1.0F, 28.0F, 5);

        // Nodachi: 3 small hits of 2.0 dmg -> exhausted by hit count (3) before 12.0 dmg
        WeaponRules.BlockOutcome n1 = WeaponRules.evaluateBlock(nodachi, 2.0F, 0.0F, 0);
        assertFalse(n1.exhausted());
        assertEquals(0.5F, n1.resultingDamage(), 0.001F);

        WeaponRules.BlockOutcome n2 = WeaponRules.evaluateBlock(nodachi, 2.0F, n1.newBlockedDamage(), n1.newBlockedHits());
        assertFalse(n2.exhausted());

        WeaponRules.BlockOutcome n3 = WeaponRules.evaluateBlock(nodachi, 2.0F, n2.newBlockedDamage(), n2.newBlockedHits());
        assertTrue(n3.exhausted());
        assertEquals(3, n3.newBlockedHits());

        // War Hammer: 1 massive hit of 30.0 dmg -> exhausted by damage (28.0) on first hit
        WeaponRules.BlockOutcome w1 = WeaponRules.evaluateBlock(warHammer, 30.0F, 0.0F, 0);
        assertTrue(w1.exhausted());
        assertEquals(7.5F, w1.resultingDamage(), 0.001F);
    }
}
