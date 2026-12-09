package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.combat.SilverCombatRules;
import cz.wolfyr.nocturna.core.item.WeaponCoatingData;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests for Phase 22B.3: Hunter core Tier 1-2 skills, finite-hit weapon coatings,
 * poison tolerance, and Werewolf regression.
 */
class HunterCoreSkillsTest {

    @BeforeAll
    static void registerTrees() {
        WerewolfSkills.register();
        HunterSkills.register();
    }

    @Test
    void registersSixCoreTier1And2AbilitiesWithCorrectCostsAndParents() {
        assertEquals(14, HunterSkills.getAll().size());

        AbilityDefinition a01 = HunterSkills.get(HunterSkills.WEAPON_COATINGS).orElseThrow();
        assertEquals(AbilityBranch.ATTACK, a01.branch());
        assertEquals(AbilityType.PASSIVE, a01.type());
        assertEquals(1, a01.cost());
        assertTrue(a01.parents().isEmpty());

        AbilityDefinition a02 = HunterSkills.get(HunterSkills.HUNTER_ARMS).orElseThrow();
        assertEquals(AbilityBranch.ATTACK, a02.branch());
        assertEquals(AbilityType.PASSIVE, a02.type());
        assertEquals(2, a02.cost());
        assertEquals(List.of(HunterSkills.WEAPON_COATINGS), a02.parents());

        AbilityDefinition d01 = HunterSkills.get(HunterSkills.CONDITIONING).orElseThrow();
        assertEquals(AbilityBranch.DEFENSE, d01.branch());
        assertEquals(AbilityType.PASSIVE, d01.type());
        assertEquals(1, d01.cost());
        assertTrue(d01.parents().isEmpty());

        AbilityDefinition d02 = HunterSkills.get(HunterSkills.POISON_TOLERANCE).orElseThrow();
        assertEquals(AbilityBranch.DEFENSE, d02.branch());
        assertEquals(AbilityType.PASSIVE, d02.type());
        assertEquals(2, d02.cost());
        assertEquals(List.of(HunterSkills.CONDITIONING), d02.parents());

        AbilityDefinition s01 = HunterSkills.get(HunterSkills.FIELD_PREPARATION).orElseThrow();
        assertEquals(AbilityBranch.SUPPORT, s01.branch());
        assertEquals(AbilityType.PASSIVE, s01.type());
        assertEquals(1, s01.cost());
        assertTrue(s01.parents().isEmpty());

        AbilityDefinition s02 = HunterSkills.get(HunterSkills.EFFICIENT_SUPPLIES).orElseThrow();
        assertEquals(AbilityBranch.SUPPORT, s02.branch());
        assertEquals(AbilityType.PASSIVE, s02.type());
        assertEquals(2, s02.cost());
        assertEquals(List.of(HunterSkills.FIELD_PREPARATION), s02.parents());
    }

    @Test
    void weaponCoatingDecrementsAndExpiresAtZero() {
        WeaponCoatingData coating = new WeaponCoatingData(WeaponCoatingData.CoatingType.SILVER, 2);
        assertTrue(coating.isActive());

        Optional<WeaponCoatingData> afterOne = coating.consumeHit();
        assertTrue(afterOne.isPresent());
        assertEquals(1, afterOne.get().remainingHits());
        assertEquals(WeaponCoatingData.CoatingType.SILVER, afterOne.get().coatingType());

        Optional<WeaponCoatingData> afterTwo = afterOne.get().consumeHit();
        assertTrue(afterTwo.isEmpty());
    }

    @Test
    void coatedDamageResolutionIsCappedAndDoesNotDoubleDipSilver() {
        WeaponCoatingData silverCoating = new WeaponCoatingData(WeaponCoatingData.CoatingType.SILVER, 5);
        WeaponCoatingData garlicCoating = new WeaponCoatingData(WeaponCoatingData.CoatingType.GARLIC, 5);

        // Silver-coated non-silver weapon vs werewolf applies silver multiplier once
        float coatedVsWerewolf = SilverCombatRules.resolveHunterCombatDamage(
                10.0F, true, false, silverCoating, false, false);
        assertEquals(10.0F * NocturnaConstants.WEREWOLF_SILVER_DAMAGE_MULTIPLIER, coatedVsWerewolf, 0.001F);

        // Silver weapon + silver coating does NOT double-dip
        float silverAndCoating = SilverCombatRules.resolveHunterCombatDamage(
                10.0F, true, true, silverCoating, false, false);
        assertEquals(10.0F * NocturnaConstants.WEREWOLF_SILVER_DAMAGE_MULTIPLIER, silverAndCoating, 0.001F);

        // Garlic coating does not trigger silver weakness
        float garlicVsWerewolf = SilverCombatRules.resolveHunterCombatDamage(
                10.0F, true, false, garlicCoating, false, false);
        assertEquals(10.0F, garlicVsWerewolf, 0.001F);

        // Hunter Arms bonus is capped at +3.0F
        float hunterArmsHigh = SilverCombatRules.resolveHunterCombatDamage(
                100.0F, false, false, null, true, true);
        assertEquals(103.0F, hunterArmsHigh, 0.001F);
    }

    @Test
    void poisonToleranceReducesDamageWithoutImmunity() {
        assertEquals(2.0F, SkillService.applyHunterPoisonTolerance(4.0F, true), 0.001F);
        assertEquals(4.0F, SkillService.applyHunterPoisonTolerance(4.0F, false), 0.001F);
        assertEquals(0.0F, SkillService.applyHunterPoisonTolerance(0.0F, true), 0.001F);
    }

    @Test
    void werewolfSkillsRemainIntact() {
        assertEquals(31, WerewolfSkills.getAll().size());
        assertEquals(3, WerewolfSkills.getInnateCoreSkills().size());
    }
}
