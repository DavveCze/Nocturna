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

class HunterLightAndMarksmanTest {

    @BeforeAll
    static void registerTrees() {
        HunterSkills.register();
    }

    @Test
    void fullSixTierAttackLightPathCosts16Sp() {
        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(16);

        List<Identifier> path = List.of(
                HunterSkills.WEAPON_COATINGS,
                HunterSkills.HUNTER_ARMS,
                HunterSkills.LIGHT_WEAPONS,
                HunterSkills.BACKSTAB,
                HunterSkills.HUNTER_CLOAK,
                HunterSkills.DECOY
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
        assertTrue(prog.hasAbility(HunterSkills.DECOY));
    }

    @Test
    void fullSixTierAttackMarksmanPathCosts16Sp() {
        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(16);

        List<Identifier> path = List.of(
                HunterSkills.WEAPON_COATINGS,
                HunterSkills.HUNTER_ARMS,
                HunterSkills.CROSSBOW_HANDLING,
                HunterSkills.MEASURED_SHOT,
                HunterSkills.MARKER,
                HunterSkills.PIERCING_SHOT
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
        assertTrue(prog.hasAbility(HunterSkills.PIERCING_SHOT));
    }

    @Test
    void attackSpecializationsAreMutuallyExclusiveAcrossHeavyLightAndMarksman() {
        var tree = HunterSkills.getTree();
        assertTrue(tree.getMutuallyExclusiveGroupSets().contains(Set.of(
                HunterSkills.GROUP_ATTACK_HEAVY,
                HunterSkills.GROUP_ATTACK_LIGHT,
                HunterSkills.GROUP_ATTACK_MARKSMAN
        )));

        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        PlayerProgression base = PlayerProgression.DEFAULT
                .withSkillPoints(20)
                .unlockAbility(HunterSkills.WEAPON_COATINGS)
                .unlockAbility(HunterSkills.HUNTER_ARMS);

        // Choosing Light locks Heavy and Marksman
        PlayerProgression choseLight = base.unlockAbility(HunterSkills.LIGHT_WEAPONS);
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(hunter, choseLight, HunterSkills.HEAVY_WEAPONS));
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(hunter, choseLight, HunterSkills.CROSSBOW_HANDLING));

        // Choosing Marksman locks Heavy and Light
        PlayerProgression choseMarksman = base.unlockAbility(HunterSkills.CROSSBOW_HANDLING);
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(hunter, choseMarksman, HunterSkills.HEAVY_WEAPONS));
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(hunter, choseMarksman, HunterSkills.LIGHT_WEAPONS));

        // Choosing Heavy locks Light and Marksman
        PlayerProgression choseHeavy = base.unlockAbility(HunterSkills.HEAVY_WEAPONS);
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(hunter, choseHeavy, HunterSkills.LIGHT_WEAPONS));
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(hunter, choseHeavy, HunterSkills.CROSSBOW_HANDLING));
    }

    @Test
    void backstabAngleAndCappedDamageMath() {
        // Target at (0, 0) looking +Z (0, 1). Attacker behind target at (0, -2) -> backstab
        assertTrue(HunterSpecializationRules.isBackstabPosition(0, -2, 0, 0, 0, 1));
        // Attacker directly in front at (0, +2) -> not backstab
        assertFalse(HunterSpecializationRules.isBackstabPosition(0, 2, 0, 0, 0, 1));
        // Attacker directly to the side at (2, 0) -> dot == 0 -> not backstab
        assertFalse(HunterSpecializationRules.isBackstabPosition(2, 0, 0, 0, 0, 1));

        // +35% uncapped: 10.0 -> 13.5
        assertEquals(13.5F, HunterSpecializationRules.applyBackstabBonus(10.0F, true, true, true), 0.001F);
        // Capped at +6.0F: 30.0 -> 36.0
        assertEquals(36.0F, HunterSpecializationRules.applyBackstabBonus(30.0F, true, true, true), 0.001F);
        // Non-melee or not from behind -> unchanged
        assertEquals(10.0F, HunterSpecializationRules.applyBackstabBonus(10.0F, true, false, true), 0.001F);
        assertEquals(10.0F, HunterSpecializationRules.applyBackstabBonus(10.0F, true, true, false), 0.001F);
    }

    @Test
    void marksmanAndSilverArrowCappedDamageMath() {
        // Crossbow Handling: +10%, cap +3.0F
        assertEquals(11.0F, HunterSpecializationRules.applyCrossbowHandlingBonus(10.0F, true, true), 0.001F);
        assertEquals(53.0F, HunterSpecializationRules.applyCrossbowHandlingBonus(50.0F, true, true), 0.001F);

        // Measured Shot: >= 12 blocks -> +25%, cap +5.0F
        assertEquals(10.0F, HunterSpecializationRules.applyMeasuredShotBonus(10.0F, true, true, 11.9D), 0.001F);
        assertEquals(12.5F, HunterSpecializationRules.applyMeasuredShotBonus(10.0F, true, true, 12.0D), 0.001F);
        assertEquals(35.0F, HunterSpecializationRules.applyMeasuredShotBonus(30.0F, true, true, 25.0D), 0.001F);

        // Marker: +15%
        assertEquals(11.5F, HunterSpecializationRules.applyMarkerBonus(10.0F, true), 0.001F);
        assertEquals(10.0F, HunterSpecializationRules.applyMarkerBonus(10.0F, false), 0.001F);

        // Piercing Shot: +35%, cap +6.0F
        assertEquals(13.5F, HunterSpecializationRules.applyPiercingShotBonus(10.0F, true), 0.001F);
        assertEquals(36.0F, HunterSpecializationRules.applyPiercingShotBonus(30.0F, true), 0.001F);

        // Silver Arrow: applies silver weakness once, never double-dips
        assertEquals(10.0F * NocturnaConstants.WEREWOLF_SILVER_DAMAGE_MULTIPLIER,
                HunterSpecializationRules.applySilverArrowDamage(10.0F, true, false), 0.001F);
        assertEquals(10.0F,
                HunterSpecializationRules.applySilverArrowDamage(10.0F, true, true), 0.001F);
        assertEquals(10.0F,
                HunterSpecializationRules.applySilverArrowDamage(10.0F, false, false), 0.001F);
    }

    @Test
    void lightAndMarksmanActivesAreCyclableWithCooldownValidation() {
        var cyclables = HunterSkills.getTree().getCyclableActiveAbilities();
        assertTrue(cyclables.contains(HunterSkills.HUNTER_CLOAK));
        assertTrue(cyclables.contains(HunterSkills.DECOY));
        assertTrue(cyclables.contains(HunterSkills.MARKER));
        assertTrue(cyclables.contains(HunterSkills.PIERCING_SHOT));

        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        PlayerProgression unlocked = PlayerProgression.DEFAULT
                .unlockAbility(HunterSkills.HUNTER_CLOAK)
                .unlockAbility(HunterSkills.DECOY)
                .unlockAbility(HunterSkills.MARKER)
                .unlockAbility(HunterSkills.PIERCING_SHOT);

        for (Identifier active : List.of(HunterSkills.HUNTER_CLOAK, HunterSkills.DECOY, HunterSkills.MARKER, HunterSkills.PIERCING_SHOT)) {
            assertEquals(SkillService.ActivationResult.SUCCESS, SkillService.validateActivation(hunter, unlocked, active));
            PlayerProgression onCd = unlocked.setCooldown(active, 100);
            assertEquals(SkillService.ActivationResult.ON_COOLDOWN, SkillService.validateActivation(hunter, onCd, active));
        }
    }
}
