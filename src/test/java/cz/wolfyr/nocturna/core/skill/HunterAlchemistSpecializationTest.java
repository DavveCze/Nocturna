package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class HunterAlchemistSpecializationTest {

    @BeforeAll
    static void registerTrees() {
        HunterSkills.register();
    }

    @Test
    void fullSixTierSupportAlchemistPathCosts16Sp() {
        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(16);

        List<net.minecraft.resources.Identifier> path = List.of(
                HunterSkills.FIELD_PREPARATION,
                HunterSkills.EFFICIENT_SUPPLIES,
                HunterSkills.EFFICIENT_BREWING,
                HunterSkills.ANTIDOTES,
                HunterSkills.FIELD_TRIAGE,
                HunterSkills.MASTER_BREW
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
        assertTrue(prog.hasAbility(HunterSkills.MASTER_BREW));
    }

    @Test
    void supportAlchemistGroupConflictsWithSupportTrapper() {
        var tree = HunterSkills.getTree();
        assertTrue(tree.getMutuallyExclusiveGroupSets().contains(Set.of(
                HunterSkills.GROUP_SUPPORT_ALCHEMIST,
                HunterSkills.GROUP_SUPPORT_TRAPPER
        )));

        assertTrue(tree.areGroupsConflicting(HunterSkills.GROUP_SUPPORT_ALCHEMIST, HunterSkills.GROUP_SUPPORT_TRAPPER));
        assertFalse(tree.areGroupsConflicting(HunterSkills.GROUP_SUPPORT_ALCHEMIST, HunterSkills.GROUP_SUPPORT_ALCHEMIST));

        for (var id : List.of(
                HunterSkills.EFFICIENT_BREWING,
                HunterSkills.ANTIDOTES,
                HunterSkills.FIELD_TRIAGE,
                HunterSkills.MASTER_BREW
        )) {
            assertEquals(HunterSkills.GROUP_SUPPORT_ALCHEMIST,
                    HunterSkills.get(id).orElseThrow().exclusiveGroup().orElseThrow());
        }
    }

    @Test
    void alchemistActivesAreCyclableAndValidateCooldowns() {
        var cyclables = HunterSkills.getTree().getCyclableActiveAbilities();
        assertTrue(cyclables.contains(HunterSkills.ANTIDOTES));
        assertTrue(cyclables.contains(HunterSkills.FIELD_TRIAGE));
        assertTrue(cyclables.contains(HunterSkills.MASTER_BREW));

        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        PlayerProgression unlocked = PlayerProgression.DEFAULT
                .unlockAbility(HunterSkills.ANTIDOTES)
                .unlockAbility(HunterSkills.FIELD_TRIAGE)
                .unlockAbility(HunterSkills.MASTER_BREW);

        assertEquals(SkillService.ActivationResult.SUCCESS,
                SkillService.validateActivation(hunter, unlocked, HunterSkills.ANTIDOTES));
        assertEquals(SkillService.ActivationResult.SUCCESS,
                SkillService.validateActivation(hunter, unlocked, HunterSkills.FIELD_TRIAGE));
        assertEquals(SkillService.ActivationResult.SUCCESS,
                SkillService.validateActivation(hunter, unlocked, HunterSkills.MASTER_BREW));

        PlayerProgression onCooldown = unlocked
                .setCooldown(HunterSkills.ANTIDOTES, SkillService.ANTIDOTES_BASE_COOLDOWN_TICKS)
                .setCooldown(HunterSkills.FIELD_TRIAGE, SkillService.FIELD_TRIAGE_BASE_COOLDOWN_TICKS)
                .setCooldown(HunterSkills.MASTER_BREW, SkillService.MASTER_BREW_BASE_COOLDOWN_TICKS);

        assertEquals(SkillService.ActivationResult.ON_COOLDOWN,
                SkillService.validateActivation(hunter, onCooldown, HunterSkills.ANTIDOTES));
        assertEquals(SkillService.ActivationResult.ON_COOLDOWN,
                SkillService.validateActivation(hunter, onCooldown, HunterSkills.FIELD_TRIAGE));
        assertEquals(SkillService.ActivationResult.ON_COOLDOWN,
                SkillService.validateActivation(hunter, onCooldown, HunterSkills.MASTER_BREW));
    }

    @Test
    void boundedCooldownHealAndTargetRadiusRulesHold() {
        assertEquals(400, SkillService.computeAlchemistCooldown(400, false));
        assertEquals(320, SkillService.computeAlchemistCooldown(400, true));

        assertEquals(4.0F, SkillService.computeFieldTriageHeal(false), 0.001F);
        assertEquals(6.0F, SkillService.computeFieldTriageHeal(true), 0.001F);
        assertTrue(SkillService.computeFieldTriageHeal(true) <= SkillService.FIELD_TRIAGE_HEAL_CAP);

        assertEquals(8.0D, SkillService.MASTER_BREW_RADIUS, 0.001D);
        assertEquals(4, SkillService.MASTER_BREW_MAX_TARGETS);
    }
}
