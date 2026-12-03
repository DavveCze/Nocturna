package cz.wolfyr.nocturna.core.weapon;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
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

        // Zero incoming damage does not consume block hits or damage quota
        WeaponRules.BlockOutcome zeroHit = WeaponRules.evaluateBlock(warHammer, 0.0F, 0.0F, 0);
        assertFalse(zeroHit.exhausted());
        assertEquals(0.0F, zeroHit.resultingDamage(), 0.001F);
        assertEquals(0, zeroHit.newBlockedHits());
        assertEquals(0.0F, zeroHit.newBlockedDamage(), 0.001F);
    }

    @Test
    void testDamageMultiplierPreservesPriorReductions() {
        // Suppose original damage was 20.0, reduced by prior stages (silver/armor/block) to 8.0
        float currentAfterArmor = 8.0F;
        float multiplier = WeaponRules.calculateDamageMultiplier(
                new WeaponRequirement(WeaponAccess.HUNTER_EXCLUSIVE, WeaponStyle.TWO_HANDED, false, 1.0F, false, 0.0F, 0.0F, 0.0F, 0),
                false, false, true, false
        ); // 0.5 * 0.75 = 0.375
        float result = WeaponRules.applyDamageMultiplier(currentAfterArmor, multiplier);
        assertEquals(3.0F, result, 0.001F);
    }

    @Test
    void testFrontalAttackDirectionAndMissingVectors() {
        net.minecraft.world.phys.Vec3 defenderPos = new net.minecraft.world.phys.Vec3(0.0, 64.0, 0.0);
        net.minecraft.world.phys.Vec3 defenderEye = new net.minecraft.world.phys.Vec3(0.0, 65.62, 0.0);
        net.minecraft.world.phys.Vec3 lookSouth = new net.minecraft.world.phys.Vec3(0.0, 0.0, 1.0);

        // Attack from front (+Z) -> blockable
        assertTrue(WeaponRules.isFrontalAttack(defenderPos, defenderEye, lookSouth, lookSouth,
                new net.minecraft.world.phys.Vec3(0.0, 64.0, 3.0)));
        // Attack from behind (-Z) -> NOT blockable
        assertFalse(WeaponRules.isFrontalAttack(defenderPos, defenderEye, lookSouth, lookSouth,
                new net.minecraft.world.phys.Vec3(0.0, 64.0, -3.0)));
        // Missing source position (environmental damage) -> NOT blockable
        assertFalse(WeaponRules.isFrontalAttack(defenderPos, defenderEye, lookSouth, lookSouth, null));
        // Zero-length vector at exact defender position -> NOT blockable
        assertFalse(WeaponRules.isFrontalAttack(defenderPos, defenderEye, lookSouth, lookSouth, defenderEye));
    }

    @Test
    void testCleaveBaseUsesOriginalDamageAndAttackerWeaponRestrictionsOnly() {
        WeaponRequirement greatsword = WeaponRequirement.hunter(
                WeaponStyle.TWO_HANDED, true, 0.0F, true, 0.0F, 1.30F, 12.0F, 4
        );

        // Trained hunter, no offhand -> attacker/weapon multiplier = 1.0 (undead bonus excluded from base)
        float trainedMult = WeaponRules.calculateAttackerWeaponMultiplier(greatsword, false, true, false);
        assertEquals(1.0F, trainedMult, 0.001F);
        assertEquals(6.0F, WeaponRules.calculateCleaveBaseDamage(12.0F, trainedMult), 0.001F);

        // Untrained non-hunter with offhand -> 0.50 * 0.75 = 0.375 applied once; 50% cleave = 2.25
        float untrainedOffhandMult = WeaponRules.calculateAttackerWeaponMultiplier(greatsword, false, false, true);
        assertEquals(0.375F, untrainedOffhandMult, 0.001F);
        assertEquals(2.25F, WeaponRules.calculateCleaveBaseDamage(12.0F, untrainedOffhandMult), 0.001F);

        // Target-specific undead multiplier evaluated separately per target
        assertEquals(1.30F, WeaponRules.calculateTargetWeaponMultiplier(greatsword, true), 0.001F);
        assertEquals(1.0F, WeaponRules.calculateTargetWeaponMultiplier(greatsword, false), 0.001F);
    }
}
