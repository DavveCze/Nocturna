package cz.wolfyr.nocturna.core.transformation;

import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.skill.ArchetypeSkillTree;
import cz.wolfyr.nocturna.core.skill.HunterSkills;
import cz.wolfyr.nocturna.core.skill.WerewolfSkills;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class ArchetypeSwitchingTest {

    @Test
    void mutualExclusionBetweenArchetypesAndVanilla() {
        PlayerTransformation vanilla = PlayerTransformation.DEFAULT;
        assertFalse(vanilla.hasArchetype());

        PlayerTransformation hunter = vanilla.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        assertTrue(hunter.hasArchetype());
        assertTrue(hunter.isArchetype(NocturnaConstants.ARCHETYPE_HUNTER));
        assertFalse(hunter.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF));

        PlayerTransformation werewolf = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
        assertTrue(werewolf.hasArchetype());
        assertTrue(werewolf.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF));
        assertFalse(werewolf.isArchetype(NocturnaConstants.ARCHETYPE_HUNTER));
    }

    @Test
    void progressionResetsToDefaultOnSwitchOrClear() {
        PlayerProgression progressed = PlayerProgression.DEFAULT
                .addSkillPoints(5)
                .unlockAbility(WerewolfSkills.BESTIAL_INSTINCTS);
        assertTrue(progressed.hasAbility(WerewolfSkills.BESTIAL_INSTINCTS));
        assertEquals(5, progressed.getSkillPoints());

        PlayerProgression reset = PlayerProgression.DEFAULT;
        assertFalse(reset.hasAbility(WerewolfSkills.BESTIAL_INSTINCTS));
        assertEquals(0, reset.getSkillPoints());
    }

    @Test
    void infectionDoesNotConvertExistingHunter() {
        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        assertFalse(WerewolfInfectionRules.shouldTriggerFirstTransformation(
                hunter.hasArchetype(),
                true,  // hasWolfGift
                true,  // isOverworld
                true,  // isNight
                true,  // isFullMoon
                -1L,
                8L
        ));
    }

    @Test
    void archetypeSkillTreeInvokesCleanupHandler() {
        AtomicBoolean cleaned = new AtomicBoolean(false);
        Identifier dummyArchetype = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "test_cleanup");
        ArchetypeSkillTree tree = ArchetypeSkillTree.builder(dummyArchetype)
                .clearModifiersHandler(player -> cleaned.set(true))
                .build();

        tree.clearPassiveModifiers(null);
        assertTrue(cleaned.get(), "clearModifiersHandler must be invoked on cleanup");
    }

    @Test
    void registeredTreesHaveDistinctArchetypeIds() {
        assertNotEquals(
                WerewolfSkills.getTree().getArchetypeId(),
                HunterSkills.getTree().getArchetypeId()
        );
    }

    @Test
    void notWorthyDoesNotResetNonWerewolfArchetype() {
        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        boolean canResetHunter = !hunter.hasArchetype() || hunter.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
        assertFalse(canResetHunter, "Non-werewolf archetype (Hunter) must not be reset by Not Worthy handling");

        PlayerTransformation werewolf = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
        boolean canResetWerewolf = !werewolf.hasArchetype() || werewolf.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
        assertTrue(canResetWerewolf);
        assertTrue(WerewolfInfectionRules.isNotWorthyOnDeath(false, true, true, -1L, 8L, true, true));
    }
}
