package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.combat.SilverCombatRules;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class HunterHeavySpecializationTest {

    @BeforeAll
    static void registerTrees() {
        HunterSkills.register();
    }

    @Test
    void fullSixTierAttackHeavyPathCosts16Sp() {
        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(16);

        List<net.minecraft.resources.Identifier> path = List.of(
                HunterSkills.WEAPON_COATINGS,
                HunterSkills.HUNTER_ARMS,
                HunterSkills.HEAVY_WEAPONS,
                HunterSkills.WEIGHTED_STRIKE,
                HunterSkills.BOMBAHAWK,
                HunterSkills.BERSERK
        );

        int[] expectedCosts = {1, 2, 2, 3, 3, 5};
        int totalCost = 0;

        for (int i = 0; i < path.size(); i++) {
            var abilityId = path.get(i);
            var def = HunterSkills.get(abilityId).orElseThrow();
            assertEquals(expectedCosts[i], def.cost());
            totalCost += def.cost();

            assertEquals(SkillService.UnlockResult.SUCCESS, SkillService.validateUnlock(hunter, prog, abilityId));
            prog = prog.unlockAbility(abilityId).addSkillPoints(-def.cost());
        }

        assertEquals(16, totalCost);
        assertEquals(0, prog.getSkillPoints());
        assertTrue(prog.hasAbility(HunterSkills.BERSERK));
    }

    @Test
    void attackHeavyGroupIsConfiguredAndMutuallyExclusiveWithLightAndMarksman() {
        var tree = HunterSkills.getTree();
        assertEquals(Set.of(Set.of(
                HunterSkills.GROUP_ATTACK_HEAVY,
                HunterSkills.GROUP_ATTACK_LIGHT,
                HunterSkills.GROUP_ATTACK_MARKSMAN
        )), tree.getMutuallyExclusiveGroupSets());

        assertTrue(tree.areGroupsConflicting(HunterSkills.GROUP_ATTACK_HEAVY, HunterSkills.GROUP_ATTACK_LIGHT));
        assertTrue(tree.areGroupsConflicting(HunterSkills.GROUP_ATTACK_HEAVY, HunterSkills.GROUP_ATTACK_MARKSMAN));
        assertFalse(tree.areGroupsConflicting(HunterSkills.GROUP_ATTACK_HEAVY, HunterSkills.GROUP_ATTACK_HEAVY));

        for (var id : List.of(
                HunterSkills.HEAVY_WEAPONS,
                HunterSkills.WEIGHTED_STRIKE,
                HunterSkills.BOMBAHAWK,
                HunterSkills.BERSERK
        )) {
            assertEquals(HunterSkills.GROUP_ATTACK_HEAVY,
                    HunterSkills.get(id).orElseThrow().exclusiveGroup().orElseThrow());
        }
    }

    @Test
    void weightedStrikeAppliesOnlyOnFullyChargedHeavyAttacksAndIsCapped() {
        // Fast/spam attack (< 0.9F) gets zero bonus
        float spam = SilverCombatRules.resolveHunterCombatDamage(
                10.0F, false, false, null, false, false, true, true, 0.85F);
        assertEquals(10.0F, spam, 0.001F);

        // Non-heavy weapon gets zero bonus even at 1.0F
        float nonHeavy = SilverCombatRules.resolveHunterCombatDamage(
                10.0F, false, false, null, false, false, true, false, 1.0F);
        assertEquals(10.0F, nonHeavy, 0.001F);

        // Fully charged heavy attack (>= 0.9F) gets +20%
        float charged = SilverCombatRules.resolveHunterCombatDamage(
                10.0F, false, false, null, false, false, true, true, 0.9F);
        assertEquals(12.0F, charged, 0.001F);

        // High base damage is capped at +4.0F
        float capped = SilverCombatRules.resolveHunterCombatDamage(
                50.0F, false, false, null, false, false, true, true, 1.0F);
        assertEquals(54.0F, capped, 0.001F);
    }

    @Test
    void bombahawkAndBerserkAreCyclableActivesWithCooldownValidation() {
        var cyclables = HunterSkills.getTree().getCyclableActiveAbilities();
        assertTrue(cyclables.contains(HunterSkills.BOMBAHAWK));
        assertTrue(cyclables.contains(HunterSkills.BERSERK));

        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        PlayerProgression unlocked = PlayerProgression.DEFAULT
                .unlockAbility(HunterSkills.BOMBAHAWK)
                .unlockAbility(HunterSkills.BERSERK);

        assertEquals(SkillService.ActivationResult.SUCCESS,
                SkillService.validateActivation(hunter, unlocked, HunterSkills.BOMBAHAWK));
        assertEquals(SkillService.ActivationResult.SUCCESS,
                SkillService.validateActivation(hunter, unlocked, HunterSkills.BERSERK));

        PlayerProgression onCooldown = unlocked
                .setCooldown(HunterSkills.BOMBAHAWK, SkillService.BOMBAHAWK_COOLDOWN_TICKS)
                .setCooldown(HunterSkills.BERSERK, SkillService.BERSERK_COOLDOWN_TICKS);

        assertEquals(SkillService.ActivationResult.ON_COOLDOWN,
                SkillService.validateActivation(hunter, onCooldown, HunterSkills.BOMBAHAWK));
        assertEquals(SkillService.ActivationResult.ON_COOLDOWN,
                SkillService.validateActivation(hunter, onCooldown, HunterSkills.BERSERK));
    }
}
