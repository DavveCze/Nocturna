package cz.wolfyr.nocturna.hunters.quest;

import cz.wolfyr.nocturna.core.attachment.PlayerQuests;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.quest.QuestDefinition;
import cz.wolfyr.nocturna.core.quest.QuestService;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.werewolves.quest.WerewolfQuests;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class HunterQuestsTest {

    @BeforeAll
    static void registerQuests() {
        WerewolfQuests.register();
        HunterQuests.register();
    }

    @Test
    void registersFiveHunterQuestsWithExactSpAndXpTotals() {
        List<QuestDefinition> quests = QuestService.getQuestsForArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        assertEquals(5, quests.size());
        assertEquals(5, quests.stream().mapToInt(QuestDefinition::skillPointReward).sum());
        assertEquals(350, quests.stream().mapToInt(QuestDefinition::xpReward).sum());
    }

    @Test
    void becomingQuestsAllowVanillaPlayerAndRejectWerewolf() {
        PlayerTransformation vanilla = PlayerTransformation.DEFAULT;
        PlayerTransformation werewolf = PlayerTransformation.DEFAULT
                .withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
        PlayerQuests emptyQuests = PlayerQuests.DEFAULT;

        QuestDefinition callOfOrder = QuestService.getQuest(HunterQuests.CALL_OF_THE_ORDER).orElseThrow();
        QuestDefinition huntersOath = QuestService.getQuest(HunterQuests.HUNTERS_OATH).orElseThrow();

        assertTrue(QuestService.canProgressQuest(callOfOrder, emptyQuests, vanilla, HunterQuests.ALL));
        assertFalse(QuestService.canProgressQuest(callOfOrder, emptyQuests, werewolf, HunterQuests.ALL));

        PlayerQuests afterCall = emptyQuests.withCompletedQuest(HunterQuests.CALL_OF_THE_ORDER);
        assertTrue(QuestService.canProgressQuest(huntersOath, afterCall, vanilla, HunterQuests.ALL));
        assertFalse(QuestService.canProgressQuest(huntersOath, afterCall, werewolf, HunterQuests.ALL));
        // Cannot repeat completed quest
        assertFalse(QuestService.canProgressQuest(callOfOrder, afterCall, vanilla, HunterQuests.ALL));
    }

    @Test
    void coreQuestsRequireHunterArchetypeAndPrerequisites() {
        PlayerTransformation vanilla = PlayerTransformation.DEFAULT;
        PlayerTransformation werewolf = PlayerTransformation.DEFAULT
                .withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
        PlayerTransformation hunter = PlayerTransformation.DEFAULT
                .withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);

        PlayerQuests afterBecoming = PlayerQuests.DEFAULT
                .withCompletedQuest(HunterQuests.CALL_OF_THE_ORDER)
                .withCompletedQuest(HunterQuests.HUNTERS_OATH);

        QuestDefinition silverAndSteel = QuestService.getQuest(HunterQuests.SILVER_AND_STEEL).orElseThrow();
        QuestDefinition villageWatch = QuestService.getQuest(HunterQuests.VILLAGE_WATCH).orElseThrow();
        QuestDefinition firstContract = QuestService.getQuest(HunterQuests.FIRST_CONTRACT).orElseThrow();

        assertFalse(QuestService.canProgressQuest(silverAndSteel, afterBecoming, vanilla, HunterQuests.ALL));
        assertFalse(QuestService.canProgressQuest(silverAndSteel, afterBecoming, werewolf, HunterQuests.ALL));
        assertTrue(QuestService.canProgressQuest(silverAndSteel, afterBecoming, hunter, HunterQuests.ALL));
        assertFalse(QuestService.canProgressQuest(villageWatch, afterBecoming, hunter, HunterQuests.ALL));

        PlayerQuests afterSilver = afterBecoming.withCompletedQuest(HunterQuests.SILVER_AND_STEEL);
        assertTrue(QuestService.canProgressQuest(villageWatch, afterSilver, hunter, HunterQuests.ALL));
        assertEquals(5, villageWatch.targetCount());

        PlayerQuests afterWatch = afterSilver.withCompletedQuest(HunterQuests.VILLAGE_WATCH);
        assertTrue(QuestService.canProgressQuest(firstContract, afterWatch, hunter, HunterQuests.ALL));

        PlayerQuests afterAll = afterWatch.withCompletedQuest(HunterQuests.FIRST_CONTRACT);
        assertFalse(QuestService.canProgressQuest(firstContract, afterAll, hunter, HunterQuests.ALL));
    }
}
