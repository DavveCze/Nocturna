package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class SkillServiceTest {

    private final PlayerTransformation werewolf = PlayerTransformation.DEFAULT
            .withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
    private final PlayerTransformation human = PlayerTransformation.DEFAULT;

    @Test
    @DisplayName("Non-werewolf players are rejected immediately")
    void testNonWerewolfRejected() {
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(10);
        SkillService.UnlockResult result = SkillService.validateUnlock(human, prog, WerewolfSkills.STRENGTH_1);
        assertEquals(SkillService.UnlockResult.NOT_WEREWOLF, result);
    }

    @Test
    @DisplayName("Unknown ability ID is rejected")
    void testUnknownAbilityRejected() {
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(10);
        Identifier unknown = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf/laser_eyes");
        SkillService.UnlockResult result = SkillService.validateUnlock(werewolf, prog, unknown);
        assertEquals(SkillService.UnlockResult.UNKNOWN_ABILITY, result);
    }

    @Test
    @DisplayName("Already unlocked ability is rejected as duplicate")
    void testAlreadyUnlockedRejected() {
        PlayerProgression prog = PlayerProgression.DEFAULT
                .withSkillPoints(10)
                .unlockAbility(WerewolfSkills.STRENGTH_1);

        SkillService.UnlockResult result = SkillService.validateUnlock(werewolf, prog, WerewolfSkills.STRENGTH_1);
        assertEquals(SkillService.UnlockResult.ALREADY_UNLOCKED, result);
    }

    @Test
    @DisplayName("Unlocking without required parent prerequisite is rejected")
    void testMissingParentRejected() {
        // DIRE_FORM requires STRENGTH_1
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(10);
        SkillService.UnlockResult result = SkillService.validateUnlock(werewolf, prog, WerewolfSkills.DIRE_FORM);
        assertEquals(SkillService.UnlockResult.MISSING_PARENT, result);
    }

    @Test
    @DisplayName("Unlocking without enough skill points is rejected")
    void testNotEnoughPointsRejected() {
        // STRENGTH_1 costs 1 SP, player has 0
        PlayerProgression prog = PlayerProgression.DEFAULT.withSkillPoints(0);
        SkillService.UnlockResult result = SkillService.validateUnlock(werewolf, prog, WerewolfSkills.STRENGTH_1);
        assertEquals(SkillService.UnlockResult.NOT_ENOUGH_POINTS, result);
    }

    @Test
    @DisplayName("Full sequential attack branch progression from Strength I to Strength II")
    void testAttackProgressionChain() {
        PlayerProgression current = PlayerProgression.DEFAULT.withSkillPoints(5);

        // 1. Unlock STRENGTH_1 (cost 1)
        SkillService.UnlockResult res1 = SkillService.validateUnlock(werewolf, current, WerewolfSkills.STRENGTH_1);
        assertEquals(SkillService.UnlockResult.SUCCESS, res1);
        current = current.addSkillPoints(-1).unlockAbility(WerewolfSkills.STRENGTH_1);
        assertEquals(4, current.getSkillPoints());
        assertTrue(current.hasAbility(WerewolfSkills.STRENGTH_1));

        // 2. Unlock DIRE_FORM (cost 2, requires STRENGTH_1)
        SkillService.UnlockResult res2 = SkillService.validateUnlock(werewolf, current, WerewolfSkills.DIRE_FORM);
        assertEquals(SkillService.UnlockResult.SUCCESS, res2);
        current = current.addSkillPoints(-2).unlockAbility(WerewolfSkills.DIRE_FORM);
        assertEquals(2, current.getSkillPoints());
        assertTrue(current.hasAbility(WerewolfSkills.DIRE_FORM));

        // 3. Unlock STRENGTH_2 (cost 2, requires DIRE_FORM)
        SkillService.UnlockResult res3 = SkillService.validateUnlock(werewolf, current, WerewolfSkills.STRENGTH_2);
        assertEquals(SkillService.UnlockResult.SUCCESS, res3);
        current = current.addSkillPoints(-2).unlockAbility(WerewolfSkills.STRENGTH_2);
        assertEquals(0, current.getSkillPoints());
        assertTrue(current.hasAbility(WerewolfSkills.STRENGTH_2));

        // 4. Try STRENGTH_3 (cost 3, player has 0 SP) -> should fail with NOT_ENOUGH_POINTS
        SkillService.UnlockResult res4 = SkillService.validateUnlock(werewolf, current, WerewolfSkills.STRENGTH_3);
        assertEquals(SkillService.UnlockResult.NOT_ENOUGH_POINTS, res4);
    }

    @Test
    @DisplayName("Multi-parent dependency: Hyper Armor requires both Armor III and Wither Reduction")
    void testMultiParentRequirement() {
        // 1. Player has Armor III but NOT Wither Reduction
        PlayerProgression p1 = PlayerProgression.DEFAULT
                .withSkillPoints(10)
                .unlockAbility(WerewolfSkills.ARMOR_3);

        SkillService.UnlockResult res1 = SkillService.validateUnlock(werewolf, p1, WerewolfSkills.HYPER_ARMOR);
        assertEquals(SkillService.UnlockResult.MISSING_PARENT, res1);

        // 2. Player has Wither Reduction but NOT Armor III
        PlayerProgression p2 = PlayerProgression.DEFAULT
                .withSkillPoints(10)
                .unlockAbility(WerewolfSkills.WITHER_REDUCTION);

        SkillService.UnlockResult res2 = SkillService.validateUnlock(werewolf, p2, WerewolfSkills.HYPER_ARMOR);
        assertEquals(SkillService.UnlockResult.MISSING_PARENT, res2);

        // 3. Player has both Armor III and Wither Reduction and 5 SP
        PlayerProgression p3 = PlayerProgression.DEFAULT
                .withSkillPoints(5)
                .unlockAbility(WerewolfSkills.ARMOR_3)
                .unlockAbility(WerewolfSkills.WITHER_REDUCTION);

        SkillService.UnlockResult res3 = SkillService.validateUnlock(werewolf, p3, WerewolfSkills.HYPER_ARMOR);
        assertEquals(SkillService.UnlockResult.SUCCESS, res3);
    }
}
