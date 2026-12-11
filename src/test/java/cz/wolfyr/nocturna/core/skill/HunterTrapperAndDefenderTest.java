package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.combat.HunterSpecializationRules;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class HunterTrapperAndDefenderTest {

    @BeforeAll
    static void registerTrees() {
        HunterSkills.register();
    }

    @Test
    void fullSixTierSupportTrapperPathCosts16Sp() {
        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(16);

        List<Identifier> path = List.of(
                HunterSkills.FIELD_PREPARATION,
                HunterSkills.EFFICIENT_SUPPLIES,
                HunterSkills.TRANSFORMATION_SENSOR,
                HunterSkills.MINES,
                HunterSkills.GAS_TRAP,
                HunterSkills.BANE_TRAP
        );
        int[] expectedCosts = {1, 2, 2, 3, 3, 5};
        int totalCost = 0;

        for (int i = 0; i < path.size(); i++) {
            Identifier id = path.get(i);
            AbilityDefinition def = HunterSkills.get(id).orElseThrow();
            assertEquals(expectedCosts[i], def.cost());
            totalCost += def.cost();
            assertEquals(SkillService.UnlockResult.SUCCESS, SkillService.validateUnlock(hunter, prog, id));
            prog = prog.unlockAbility(id).addSkillPoints(-def.cost());
        }

        assertEquals(16, totalCost);
        assertEquals(0, prog.getSkillPoints());
        assertTrue(prog.hasAbility(HunterSkills.BANE_TRAP));
    }

    @Test
    void fullSixTierDefenseDefenderPathCosts16Sp() {
        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(16);

        List<Identifier> path = List.of(
                HunterSkills.CONDITIONING,
                HunterSkills.POISON_TOLERANCE,
                HunterSkills.WATCHFUL_GUARD,
                HunterSkills.COVERING_GUARD,
                HunterSkills.INTERPOSE,
                HunterSkills.SANCTUARY
        );
        int[] expectedCosts = {1, 2, 2, 3, 3, 5};
        int totalCost = 0;

        for (int i = 0; i < path.size(); i++) {
            Identifier id = path.get(i);
            AbilityDefinition def = HunterSkills.get(id).orElseThrow();
            assertEquals(expectedCosts[i], def.cost());
            totalCost += def.cost();
            assertEquals(SkillService.UnlockResult.SUCCESS, SkillService.validateUnlock(hunter, prog, id));
            prog = prog.unlockAbility(id).addSkillPoints(-def.cost());
        }

        assertEquals(16, totalCost);
        assertEquals(0, prog.getSkillPoints());
        assertTrue(prog.hasAbility(HunterSkills.SANCTUARY));
    }

    @Test
    void exclusiveGroupConflictsEnforceAlchemistVsTrapperAndTankVsDefender() {
        var tree = HunterSkills.getTree();
        assertTrue(tree.getMutuallyExclusiveGroupSets().contains(Set.of(
                HunterSkills.GROUP_SUPPORT_ALCHEMIST,
                HunterSkills.GROUP_SUPPORT_TRAPPER
        )));
        assertTrue(tree.getMutuallyExclusiveGroupSets().contains(Set.of(
                HunterSkills.GROUP_DEFENSE_TANK,
                HunterSkills.GROUP_DEFENSE_DEFENDER
        )));

        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);

        // Support: Trapper vs Alchemist
        PlayerProgression supportBase = PlayerProgression.DEFAULT
                .withSkillPoints(20)
                .unlockAbility(HunterSkills.FIELD_PREPARATION)
                .unlockAbility(HunterSkills.EFFICIENT_SUPPLIES);

        PlayerProgression choseTrapper = supportBase.unlockAbility(HunterSkills.TRANSFORMATION_SENSOR);
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(hunter, choseTrapper, HunterSkills.EFFICIENT_BREWING));

        PlayerProgression choseAlchemist = supportBase.unlockAbility(HunterSkills.EFFICIENT_BREWING);
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(hunter, choseAlchemist, HunterSkills.TRANSFORMATION_SENSOR));

        // Defense: Defender vs Tank
        PlayerProgression defenseBase = PlayerProgression.DEFAULT
                .withSkillPoints(20)
                .unlockAbility(HunterSkills.CONDITIONING)
                .unlockAbility(HunterSkills.POISON_TOLERANCE);

        PlayerProgression choseDefender = defenseBase.unlockAbility(HunterSkills.WATCHFUL_GUARD);
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(hunter, choseDefender, HunterSkills.TOUGH));

        PlayerProgression choseTank = defenseBase.unlockAbility(HunterSkills.TOUGH);
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(hunter, choseTank, HunterSkills.WATCHFUL_GUARD));
    }

    @Test
    void cappedTrapAndGuardMathHold() {
        // Mines: capped at 8.0F at point blank, reduced by distance, 0 beyond 4.0 blocks
        assertEquals(HunterSpecializationRules.MINES_DAMAGE_CAP,
                HunterSpecializationRules.computeMinesDamage(0.0D), 0.001F);
        float midMine = HunterSpecializationRules.computeMinesDamage(2.0D);
        assertTrue(midMine > 0.0F && midMine < HunterSpecializationRules.MINES_DAMAGE_CAP);
        assertEquals(0.0F, HunterSpecializationRules.computeMinesDamage(4.1D), 0.001F);
        assertEquals(0.0F, HunterSpecializationRules.computeMinesDamage(-1.0D), 0.001F);

        // Bane Trap: base 6.0F vs regular hostiles, capped 10.0F vs supernatural/silver-sensitive targets
        assertEquals(6.0F, HunterSpecializationRules.computeBaneTrapDamage(false), 0.001F);
        assertEquals(10.0F, HunterSpecializationRules.computeBaneTrapDamage(true), 0.001F);
        assertTrue(HunterSpecializationRules.computeBaneTrapDamage(true) <= HunterSpecializationRules.BANE_TRAP_DAMAGE_CAP);

        // Watchful Guard: -10% incoming projectile damage only with shield or armor
        assertEquals(9.0F,
                HunterSpecializationRules.applyWatchfulGuardProjectileReduction(10.0F, true, true, true), 0.001F);
        assertEquals(10.0F,
                HunterSpecializationRules.applyWatchfulGuardProjectileReduction(10.0F, true, true, false), 0.001F);
        assertEquals(10.0F,
                HunterSpecializationRules.applyWatchfulGuardProjectileReduction(10.0F, true, false, true), 0.001F);
        assertEquals(10.0F,
                HunterSpecializationRules.applyWatchfulGuardProjectileReduction(10.0F, false, true, true), 0.001F);
    }

    @Test
    void trapperAndDefenderActivesAreCyclableWithCooldownValidation() {
        var cyclables = HunterSkills.getTree().getCyclableActiveAbilities();
        List<Identifier> newActives = List.of(
                HunterSkills.MINES,
                HunterSkills.GAS_TRAP,
                HunterSkills.BANE_TRAP,
                HunterSkills.COVERING_GUARD,
                HunterSkills.INTERPOSE,
                HunterSkills.SANCTUARY
        );

        for (Identifier active : newActives) {
            assertTrue(cyclables.contains(active), "Expected cyclable active: " + active);
        }

        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        PlayerProgression unlocked = PlayerProgression.DEFAULT;
        for (Identifier active : newActives) {
            unlocked = unlocked.unlockAbility(active);
        }

        for (Identifier active : newActives) {
            assertEquals(SkillService.ActivationResult.SUCCESS,
                    SkillService.validateActivation(hunter, unlocked, active));
            PlayerProgression onCooldown = unlocked.setCooldown(active, 100);
            assertEquals(SkillService.ActivationResult.ON_COOLDOWN,
                    SkillService.validateActivation(hunter, onCooldown, active));
        }
    }
}
