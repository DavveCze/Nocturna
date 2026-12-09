package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class HunterTankSpecializationTest {

    @BeforeAll
    static void registerTrees() {
        HunterSkills.register();
    }

    @Test
    void fullSixTierDefenseTankPathCosts16Sp() {
        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(16);

        List<net.minecraft.resources.Identifier> path = List.of(
                HunterSkills.CONDITIONING,
                HunterSkills.POISON_TOLERANCE,
                HunterSkills.TOUGH,
                HunterSkills.BLAST_PADDING,
                HunterSkills.BRACED_STANCE,
                HunterSkills.IRON_WILL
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
        assertTrue(prog.hasAbility(HunterSkills.IRON_WILL));
    }

    @Test
    void defenseTankGroupConflictsWithDefenseDefender() {
        var tree = HunterSkills.getTree();
        assertTrue(tree.getMutuallyExclusiveGroupSets().contains(Set.of(
                HunterSkills.GROUP_DEFENSE_TANK,
                HunterSkills.GROUP_DEFENSE_DEFENDER
        )));

        assertTrue(tree.areGroupsConflicting(HunterSkills.GROUP_DEFENSE_TANK, HunterSkills.GROUP_DEFENSE_DEFENDER));
        assertFalse(tree.areGroupsConflicting(HunterSkills.GROUP_DEFENSE_TANK, HunterSkills.GROUP_DEFENSE_TANK));

        for (var id : List.of(
                HunterSkills.TOUGH,
                HunterSkills.BLAST_PADDING,
                HunterSkills.BRACED_STANCE,
                HunterSkills.IRON_WILL
        )) {
            assertEquals(HunterSkills.GROUP_DEFENSE_TANK,
                    HunterSkills.get(id).orElseThrow().exclusiveGroup().orElseThrow());
        }
    }

    @Test
    void toughArmorIsCappedAndEquipmentDependent() {
        assertEquals(0.0D, SkillService.computeToughArmorBonus(4, false), 0.001D);
        assertEquals(0.0D, SkillService.computeToughArmorBonus(0, true), 0.001D);
        assertEquals(2.0D, SkillService.computeToughArmorBonus(2, true), 0.001D);
        assertEquals(4.0D, SkillService.computeToughArmorBonus(4, true), 0.001D);
        assertEquals(SkillService.HUNTER_TOUGH_ARMOR_CAP, SkillService.computeToughArmorBonus(10, true), 0.001D);
    }

    @Test
    void blastPaddingReducesExplosionDamageWithoutImmunity() {
        assertEquals(10.0F, SkillService.applyHunterBlastPadding(10.0F, false), 0.001F);
        float reduced = SkillService.applyHunterBlastPadding(10.0F, true);
        assertEquals(6.0F, reduced, 0.001F);
        assertTrue(reduced > 0.0F);
    }

    @Test
    void bracedStanceRequiresCrouchingAndNotSprinting() {
        assertTrue(SkillService.isBracedStanceActive(true, true, true, false));
        assertFalse(SkillService.isBracedStanceActive(true, true, false, false));
        assertFalse(SkillService.isBracedStanceActive(true, true, true, true));
        assertFalse(SkillService.isBracedStanceActive(false, true, true, false));
    }

    @Test
    void ironWillIsCyclableActiveWithCooldownAndPartialDamageReduction() {
        assertTrue(HunterSkills.getTree().getCyclableActiveAbilities().contains(HunterSkills.IRON_WILL));

        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        PlayerProgression unlocked = PlayerProgression.DEFAULT.unlockAbility(HunterSkills.IRON_WILL);

        assertEquals(SkillService.ActivationResult.SUCCESS,
                SkillService.validateActivation(hunter, unlocked, HunterSkills.IRON_WILL));

        PlayerProgression onCooldown = unlocked.setCooldown(HunterSkills.IRON_WILL, SkillService.IRON_WILL_COOLDOWN_TICKS);
        assertEquals(SkillService.ActivationResult.ON_COOLDOWN,
                SkillService.validateActivation(hunter, onCooldown, HunterSkills.IRON_WILL));

        float reduced = SkillService.applyIronWillDamageReduction(10.0F, true);
        assertEquals(6.5F, reduced, 0.001F);
        assertTrue(reduced > 0.0F);
    }
}
