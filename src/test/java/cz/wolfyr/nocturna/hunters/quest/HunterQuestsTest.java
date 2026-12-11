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
    void registersFiveCoreAndBecomingQuestsWithExactSpAndXpTotals() {
        List<QuestDefinition> coreAndBecoming = List.of(
                HunterQuests.CALL_OF_THE_ORDER,
                HunterQuests.HUNTERS_OATH,
                HunterQuests.SILVER_AND_STEEL,
                HunterQuests.VILLAGE_WATCH,
                HunterQuests.FIRST_CONTRACT
        ).stream().map(id -> QuestService.getQuest(id).orElseThrow()).toList();
        assertEquals(5, coreAndBecoming.size());
        assertEquals(5, coreAndBecoming.stream().mapToInt(QuestDefinition::skillPointReward).sum());
        assertEquals(350, coreAndBecoming.stream().mapToInt(QuestDefinition::xpReward).sum());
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
        assertEquals(3, silverAndSteel.targetCount());
        assertTrue(QuestService.canProgressQuest(villageWatch, afterSilver, hunter, HunterQuests.ALL));
        assertEquals(8, villageWatch.targetCount());

        PlayerQuests afterWatch = afterSilver.withCompletedQuest(HunterQuests.VILLAGE_WATCH);
        assertTrue(QuestService.canProgressQuest(firstContract, afterWatch, hunter, HunterQuests.ALL));

        PlayerQuests afterAll = afterWatch.withCompletedQuest(HunterQuests.FIRST_CONTRACT);
        assertFalse(QuestService.canProgressQuest(firstContract, afterAll, hunter, HunterQuests.ALL));
    }

    @Test
    void registersAll19HunterQuestsWith15SpSinglePlaythroughBudget() {
        assertEquals(19, HunterQuests.ALL.size());
        assertEquals(19, QuestService.getQuestsForArchetype(NocturnaConstants.ARCHETYPE_HUNTER).size());

        int becomingSp = List.of(
                HunterQuests.CALL_OF_THE_ORDER,
                HunterQuests.HUNTERS_OATH
        ).stream().mapToInt(id -> QuestService.getQuest(id).orElseThrow().skillPointReward()).sum();
        assertEquals(2, becomingSp);

        int coreSp = List.of(
                HunterQuests.SILVER_AND_STEEL,
                HunterQuests.VILLAGE_WATCH,
                HunterQuests.FIRST_CONTRACT
        ).stream().mapToInt(id -> QuestService.getQuest(id).orElseThrow().skillPointReward()).sum();
        assertEquals(3, coreSp);

        int protectorSp = List.of(
                HunterQuests.SHIELD_OF_THE_VILLAGE,
                HunterQuests.FIELD_MEDIC,
                HunterQuests.SWORN_GUARDIAN
        ).stream().mapToInt(id -> QuestService.getQuest(id).orElseThrow().skillPointReward()).sum();
        assertEquals(3, protectorSp);

        int endgameSp = List.of(
                HunterQuests.HEAVY_ARMAMENT,
                HunterQuests.SHADOW_STALKER,
                HunterQuests.ELITE_CONTRACT,
                HunterQuests.MASTER_OF_THE_ORDER,
                HunterQuests.BULWARK_AGAINST_THE_NIGHT
        ).stream().mapToInt(id -> QuestService.getQuest(id).orElseThrow().skillPointReward()).sum();
        assertEquals(7, endgameSp);

        assertEquals(15, becomingSp + coreSp + protectorSp + endgameSp);
    }

    @Test
    void karmaGatingAndAnyPrerequisiteEndgameUnlockWork() {
        PlayerTransformation hunter = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        PlayerQuests afterCore = PlayerQuests.DEFAULT
                .withCompletedQuest(HunterQuests.CALL_OF_THE_ORDER)
                .withCompletedQuest(HunterQuests.HUNTERS_OATH)
                .withCompletedQuest(HunterQuests.SILVER_AND_STEEL)
                .withCompletedQuest(HunterQuests.VILLAGE_WATCH)
                .withCompletedQuest(HunterQuests.FIRST_CONTRACT);

        QuestDefinition shield = QuestService.getQuest(HunterQuests.SHIELD_OF_THE_VILLAGE).orElseThrow();
        QuestDefinition coin = QuestService.getQuest(HunterQuests.COIN_AND_STEEL).orElseThrow();
        QuestDefinition noMercy = QuestService.getQuest(HunterQuests.NO_MERCY).orElseThrow();

        assertEquals(cz.wolfyr.nocturna.core.karma.KarmaAlignment.GOOD, shield.requiredAlignment().orElseThrow());
        assertEquals(cz.wolfyr.nocturna.core.karma.KarmaAlignment.NEUTRAL, coin.requiredAlignment().orElseThrow());
        assertEquals(cz.wolfyr.nocturna.core.karma.KarmaAlignment.EVIL, noMercy.requiredAlignment().orElseThrow());

        QuestDefinition heavyArmament = QuestService.getQuest(HunterQuests.HEAVY_ARMAMENT).orElseThrow();
        assertEquals(QuestDefinition.PrerequisiteMode.ANY, heavyArmament.prerequisiteMode());
        assertFalse(QuestService.canProgressQuest(heavyArmament, afterCore, hunter, HunterQuests.ALL));

        PlayerQuests afterProtectorCapstone = afterCore.withCompletedQuest(HunterQuests.SWORN_GUARDIAN);
        assertTrue(QuestService.canProgressQuest(heavyArmament, afterProtectorCapstone, hunter, HunterQuests.ALL));
        assertEquals(3, heavyArmament.targetCount());

        // Verify deepened mid/late-game target counts
        assertEquals(6, shield.targetCount());
        assertEquals(4, QuestService.getQuest(HunterQuests.FIELD_MEDIC).orElseThrow().targetCount());
        assertEquals(5, coin.targetCount());
        assertEquals(5, QuestService.getQuest(HunterQuests.TOOLS_OF_THE_TRADE).orElseThrow().targetCount());
        assertEquals(6, QuestService.getQuest(HunterQuests.SEASONED_BLADE).orElseThrow().targetCount());
        assertEquals(6, noMercy.targetCount());
        assertEquals(6, QuestService.getQuest(HunterQuests.SILVER_PURGE).orElseThrow().targetCount());
        assertEquals(10, QuestService.getQuest(HunterQuests.SHADOW_STALKER).orElseThrow().targetCount());
        assertEquals(8, QuestService.getQuest(HunterQuests.MASTER_OF_THE_ORDER).orElseThrow().targetCount());

        // Repeat completion never awards duplicate SP
        assertFalse(QuestService.canProgressQuest(
                QuestService.getQuest(HunterQuests.FIRST_CONTRACT).orElseThrow(),
                afterCore,
                hunter,
                HunterQuests.ALL
        ));
    }

    @Test
    void hunterCodexPagesAreRegisteredAndResolvable() {
        cz.wolfyr.nocturna.hunters.codex.HunterCodexPages.register();
        var pages = cz.wolfyr.nocturna.core.codex.CodexPageRegistry.getPagesForArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        assertEquals(4, pages.size());
        assertEquals(cz.wolfyr.nocturna.hunters.codex.HunterCodexPages.HUNTER_ORDER, pages.get(0).id());
    }
}
