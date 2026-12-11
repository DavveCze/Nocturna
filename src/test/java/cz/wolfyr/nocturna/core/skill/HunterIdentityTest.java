package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.progression.ProgressionMath;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HunterIdentityTest {

    @Test
    void hunterSkillTreeIsRegisteredWithCoreSkills() {
        assertTrue(SkillRegistry.isRegistered(NocturnaConstants.ARCHETYPE_HUNTER));
        ArchetypeSkillTree tree = SkillRegistry.getTree(NocturnaConstants.ARCHETYPE_HUNTER).orElseThrow();
        assertEquals(34, tree.getAllSkills().size());
        assertTrue(tree.getInnateCoreSkills().isEmpty());
        assertEquals(16, tree.getCyclableActiveAbilities().size());
    }

    @Test
    void hunterTransformationStaysHumanWithoutWerewolfTimers() {
        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        assertTrue(hunter.isArchetype(NocturnaConstants.ARCHETYPE_HUNTER));
        assertFalse(hunter.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF));
        assertTrue(hunter.isHuman());
        assertEquals(NocturnaConstants.FORM_HUMAN, hunter.getActiveFormId());

        PlayerTransformation cleared = PlayerTransformation.DEFAULT;
        assertFalse(cleared.hasArchetype());
        assertTrue(cleared.isHuman());
    }

    @Test
    void killXpRuleSupportsBothHunterAndWerewolf() {
        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        assertEquals(10, ProgressionMath.calculateKillXp(hunter, true, false, false, false));
        assertEquals(0, ProgressionMath.calculateKillXp(hunter, false, false, false, false));

        PlayerTransformation werewolfHuman = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
        assertEquals(0, ProgressionMath.calculateKillXp(werewolfHuman, true, false, false, false));

        PlayerTransformation werewolfWolf = werewolfHuman.withForm(NocturnaConstants.FORM_WEREWOLF_WOLF);
        assertEquals(10, ProgressionMath.calculateKillXp(werewolfWolf, true, false, false, false));
        assertTrue(ProgressionMath.calculateKillXp(werewolfWolf, true, true, false, false) > 10);
        assertEquals(15, ProgressionMath.calculateKillXp(werewolfWolf, true, false, true, true));

        assertEquals(0, ProgressionMath.calculateKillXp(PlayerTransformation.DEFAULT, true, false, false, false));
    }

    @Test
    void werewolfSkillTreeRemainsIntact() {
        assertTrue(SkillRegistry.isRegistered(NocturnaConstants.ARCHETYPE_WEREWOLF));
        ArchetypeSkillTree werewolf = SkillRegistry.getTree(NocturnaConstants.ARCHETYPE_WEREWOLF).orElseThrow();
        assertFalse(werewolf.getAllSkills().isEmpty());
        assertEquals(3, werewolf.getInnateCoreSkills().size());
        assertTrue(werewolf.getSkill(WerewolfSkills.WOLF_FORM).isPresent());
    }
}
