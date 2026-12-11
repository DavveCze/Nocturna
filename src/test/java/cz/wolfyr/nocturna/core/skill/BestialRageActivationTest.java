package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BestialRageActivationTest {

    private final PlayerTransformation werewolf = PlayerTransformation.DEFAULT
            .withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
    private final PlayerTransformation human = PlayerTransformation.DEFAULT;

    @Test
    @DisplayName("Players without an archetype skill tree cannot activate Bestial Rage")
    void testNonWerewolfActivationRejected() {
        PlayerProgression prog = PlayerProgression.DEFAULT.unlockAbility(WerewolfSkills.BESTIAL_RAGE);
        SkillService.ActivationResult result = SkillService.validateActivation(
                human, prog, WerewolfSkills.BESTIAL_RAGE
        );
        assertEquals(SkillService.ActivationResult.NO_ARCHETYPE, result);
    }

    @Test
    @DisplayName("Locked Bestial Rage cannot be activated")
    void testLockedAbilityActivationRejected() {
        PlayerProgression prog = PlayerProgression.DEFAULT; // does not have bestial_rage
        SkillService.ActivationResult result = SkillService.validateActivation(
                werewolf, prog, WerewolfSkills.BESTIAL_RAGE
        );
        assertEquals(SkillService.ActivationResult.NOT_UNLOCKED, result);
    }

    @Test
    @DisplayName("Bestial Rage on cooldown is rejected")
    void testAbilityOnCooldownRejected() {
        PlayerProgression prog = PlayerProgression.DEFAULT
                .unlockAbility(WerewolfSkills.BESTIAL_RAGE)
                .setCooldown(WerewolfSkills.BESTIAL_RAGE, 450); // 22.5s remaining

        SkillService.ActivationResult result = SkillService.validateActivation(
                werewolf, prog, WerewolfSkills.BESTIAL_RAGE
        );
        assertEquals(SkillService.ActivationResult.ON_COOLDOWN, result);
    }

    @Test
    @DisplayName("Bestial Rage is successfully validated when ready (cooldown == 0)")
    void testReadyAbilityActivationSuccess() {
        PlayerProgression prog = PlayerProgression.DEFAULT
                .unlockAbility(WerewolfSkills.BESTIAL_RAGE);

        SkillService.ActivationResult result = SkillService.validateActivation(
                werewolf, prog, WerewolfSkills.BESTIAL_RAGE
        );
        assertEquals(SkillService.ActivationResult.SUCCESS, result);
    }
}
