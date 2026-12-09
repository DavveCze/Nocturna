package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SkillRegistryTest {

    private static final Identifier TEST_ARCHETYPE =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "test_archetype_22a");
    private static final Identifier TEST_CORE =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "test_22a/core");
    private static final Identifier TEST_BRANCH_A =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "test_22a/branch_a");
    private static final Identifier TEST_BRANCH_B =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "test_22a/branch_b");
    private static final Identifier TEST_ACTIVE =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "test_22a/active_shot");

    static {
        ArchetypeSkillTree testTree = ArchetypeSkillTree.builder(TEST_ARCHETYPE)
                .addSkill(new AbilityDefinition(TEST_CORE, AbilityBranch.CORE, AbilityType.PASSIVE, 0, List.of(), 0, 0))
                .addSkill(new AbilityDefinition(TEST_BRANCH_A, AbilityBranch.ATTACK, AbilityType.PASSIVE, 2,
                        List.of(TEST_CORE), -1, 1, Optional.of("test_split_a"), ParentRequirement.ALL))
                .addSkill(new AbilityDefinition(TEST_BRANCH_B, AbilityBranch.ATTACK, AbilityType.PASSIVE, 2,
                        List.of(TEST_CORE), 1, 1, Optional.of("test_split_b"), ParentRequirement.ALL))
                .addSkill(new AbilityDefinition(TEST_ACTIVE, AbilityBranch.SUPPORT, AbilityType.ACTIVE, 3,
                        List.of(TEST_CORE), 0, 1))
                .innateCoreSkills(List.of(TEST_CORE))
                .cyclableActiveAbilities(List.of(TEST_ACTIVE))
                .mutuallyExclusiveGroupSets(Set.of(Set.of("test_split_a", "test_split_b")))
                .activeHandler(TEST_ACTIVE, player -> {})
                .build();
        SkillRegistry.register(testTree);
    }

    @Test
    @DisplayName("Werewolf skill tree is automatically registered in SkillRegistry")
    void testWerewolfRegistered() {
        assertTrue(SkillRegistry.isRegistered(NocturnaConstants.ARCHETYPE_WEREWOLF));
        ArchetypeSkillTree werewolfTree = SkillRegistry.getTree(NocturnaConstants.ARCHETYPE_WEREWOLF).orElseThrow();
        assertEquals(31, werewolfTree.getAllSkills().size());
        assertTrue(werewolfTree.hasActiveHandler(WerewolfSkills.BESTIAL_RAGE));
    }

    @Test
    @DisplayName("Second archetype skill tree supports unlock, exclusion, and active validation independently")
    void testSecondArchetypeSkillTree() {
        PlayerTransformation testTrans = PlayerTransformation.DEFAULT.withArchetype(TEST_ARCHETYPE);
        PlayerTransformation werewolfTrans = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
        PlayerTransformation unregisteredTrans = PlayerTransformation.DEFAULT.withArchetype(
                Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "unregistered_archetype")
        );

        PlayerProgression prog = PlayerProgression.DEFAULT
                .withSkillPoints(10)
                .unlockAbility(TEST_CORE);

        // Unregistered archetype is rejected with NO_ARCHETYPE
        assertEquals(SkillService.UnlockResult.NO_ARCHETYPE,
                SkillService.validateUnlock(unregisteredTrans, prog, TEST_BRANCH_A));

        // Cross-archetype skill lookup is rejected with UNKNOWN_ABILITY
        assertEquals(SkillService.UnlockResult.UNKNOWN_ABILITY,
                SkillService.validateUnlock(werewolfTrans, prog, TEST_BRANCH_A));
        assertEquals(SkillService.UnlockResult.UNKNOWN_ABILITY,
                SkillService.validateUnlock(testTrans, prog, WerewolfSkills.STRENGTH_1));

        // Valid unlock and exclusive branch exclusion on second archetype
        assertEquals(SkillService.UnlockResult.SUCCESS,
                SkillService.validateUnlock(testTrans, prog, TEST_BRANCH_A));
        PlayerProgression withBranchA = prog.unlockAbility(TEST_BRANCH_A);
        assertTrue(SkillService.isAbilityExcluded(TEST_ARCHETYPE, withBranchA, TEST_BRANCH_B));
        assertEquals(SkillService.UnlockResult.EXCLUDED_BY_BRANCH,
                SkillService.validateUnlock(testTrans, withBranchA, TEST_BRANCH_B));

        // Active ability validation and cycling on second archetype
        PlayerProgression withActive = withBranchA.unlockAbility(TEST_ACTIVE);
        assertEquals(SkillService.ActivationResult.SUCCESS,
                SkillService.validateActivation(testTrans, withActive, TEST_ACTIVE));
        assertEquals(SkillService.ActivationResult.UNKNOWN_ABILITY,
                SkillService.validateActivation(testTrans, withActive, WerewolfSkills.BESTIAL_RAGE));

        ArchetypeSkillTree testTree = SkillRegistry.getTree(TEST_ARCHETYPE).orElseThrow();
        assertEquals(Optional.of(TEST_ACTIVE), AbilitySelectionRules.cycleSelectedActiveAbility(
                Optional.empty(), withActive.getUnlockedAbilities(), testTree.getCyclableActiveAbilities()));
    }

    @Test
    @DisplayName("SkillRegistry rejects duplicate ability IDs across different archetypes")
    void testDuplicateAbilityIdAcrossArchetypesRejected() {
        Identifier otherArchetype = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "conflicting_archetype");
        ArchetypeSkillTree conflicting = ArchetypeSkillTree.builder(otherArchetype)
                .addSkill(new AbilityDefinition(WerewolfSkills.STRENGTH_1, AbilityBranch.ATTACK, AbilityType.PASSIVE, 1, List.of(), 0, 1))
                .build();

        assertThrows(IllegalArgumentException.class, () -> SkillRegistry.register(conflicting));
    }
}
