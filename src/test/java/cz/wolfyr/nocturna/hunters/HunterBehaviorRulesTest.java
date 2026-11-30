package cz.wolfyr.nocturna.hunters;

import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import cz.wolfyr.nocturna.core.quest.QuestDefinition;
import cz.wolfyr.nocturna.werewolves.quest.WerewolfQuests;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class HunterBehaviorRulesTest {

    @Test
    void alwaysAttacksIfPlayerAttackedHunter() {
        assertTrue(HunterBehaviorRules.shouldAttackPlayer(false, false, false, KarmaAlignment.GOOD, true));
        assertTrue(HunterBehaviorRules.shouldAttackPlayer(true, false, true, KarmaAlignment.GOOD, true));
    }

    @Test
    void neverAttacksNonWerewolfUnlessProvoked() {
        assertFalse(HunterBehaviorRules.shouldAttackPlayer(false, false, false, KarmaAlignment.EVIL, false));
        assertFalse(HunterBehaviorRules.shouldAttackPlayer(false, false, false, KarmaAlignment.NEUTRAL, false));
    }

    @Test
    void alwaysAttacksTransformedWerewolfEvenWithCamouflage() {
        assertTrue(HunterBehaviorRules.shouldAttackPlayer(true, true, true, KarmaAlignment.GOOD, false));
        assertTrue(HunterBehaviorRules.shouldAttackPlayer(true, true, false, KarmaAlignment.NEUTRAL, false));
    }

    @Test
    void respectsCamouflageInHumanForm() {
        assertFalse(HunterBehaviorRules.shouldAttackPlayer(true, false, true, KarmaAlignment.EVIL, false));
        assertFalse(HunterBehaviorRules.shouldAttackPlayer(true, false, true, KarmaAlignment.GOOD, false));
    }

    @Test
    void attacksEvilWerewolfInHumanFormWithoutCamouflage() {
        assertTrue(HunterBehaviorRules.shouldAttackPlayer(true, false, false, KarmaAlignment.EVIL, false));
        assertFalse(HunterBehaviorRules.shouldAttackPlayer(true, false, false, KarmaAlignment.GOOD, false));
        assertFalse(HunterBehaviorRules.shouldAttackPlayer(true, false, false, KarmaAlignment.NEUTRAL, false));
    }

    @Test
    void canHireHunterRules() {
        assertTrue(HunterBehaviorRules.canHireHunter(false, false, false));
        assertFalse(HunterBehaviorRules.canHireHunter(false, false, true));
        assertFalse(HunterBehaviorRules.canHireHunter(true, true, false));
        assertTrue(HunterBehaviorRules.canHireHunter(true, false, false));

        assertTrue(HunterBehaviorRules.canHireHunter(true, false, true, KarmaAlignment.EVIL, false));
        assertTrue(HunterBehaviorRules.canHireHunter(true, false, false, KarmaAlignment.GOOD, false));
        assertFalse(HunterBehaviorRules.canHireHunter(true, false, false, KarmaAlignment.EVIL, false));
    }

    @Test
    void hunterQuestsHaveExpectedTargets() {
        QuestDefinition gainedPower = WerewolfQuests.ALL.stream()
                .filter(q -> q.id().equals(WerewolfQuests.IVE_GAINED_MORE_POWER))
                .findFirst()
                .orElseThrow();
        assertEquals(5, gainedPower.targetCount());

        QuestDefinition warIsNear = WerewolfQuests.ALL.stream()
                .filter(q -> q.id().equals(WerewolfQuests.WAR_IS_NEAR))
                .findFirst()
                .orElseThrow();
        assertEquals(3, warIsNear.targetCount());
    }
}
