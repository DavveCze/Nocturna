package cz.wolfyr.nocturna.core.quest;

import cz.wolfyr.nocturna.core.attachment.PlayerQuests;
import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import cz.wolfyr.nocturna.core.karma.KarmaRules;
import cz.wolfyr.nocturna.core.quest.QuestVisibilityRules.QuestStatus;
import cz.wolfyr.nocturna.core.quest.QuestVisibilityRules.VisibleQuest;
import cz.wolfyr.nocturna.werewolves.quest.WerewolfQuests;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class KarmaAndQuestRulesTest {

    @Test
    void karmaClampingAndAlignmentResolution() {
        assertEquals(-100, KarmaRules.clampKarma(-150));
        assertEquals(100, KarmaRules.clampKarma(250));
        assertEquals(KarmaAlignment.EVIL, KarmaRules.resolveAlignment(-30));
        assertEquals(KarmaAlignment.EVIL, KarmaRules.resolveAlignment(-100));
        assertEquals(KarmaAlignment.NEUTRAL, KarmaRules.resolveAlignment(-29));
        assertEquals(KarmaAlignment.NEUTRAL, KarmaRules.resolveAlignment(0));
        assertEquals(KarmaAlignment.NEUTRAL, KarmaRules.resolveAlignment(29));
        assertEquals(KarmaAlignment.GOOD, KarmaRules.resolveAlignment(30));
        assertEquals(KarmaAlignment.GOOD, KarmaRules.resolveAlignment(100));
        assertEquals(15, KarmaRules.applyDelta(0, 15));
        assertEquals(-100, KarmaRules.applyDelta(-90, -25));
    }

    @Test
    void visibilityRuleShowsOnlyCompletedPlusOne() {
        PlayerQuests initial = PlayerQuests.DEFAULT;
        List<VisibleQuest> step0 = QuestVisibilityRules.getVisibleQuests(WerewolfQuests.ALL, initial);
        assertEquals(1, step0.size());
        assertEquals(WerewolfQuests.CRAFTED_CODEX, step0.get(0).definition().id());
        assertEquals(QuestStatus.AVAILABLE, step0.get(0).status());

        // After crafted_codex, both bite_transform and voluntary_transform are visible (a | b)
        PlayerQuests afterCodex = initial.withCompletedQuest(WerewolfQuests.CRAFTED_CODEX);
        List<VisibleQuest> step1 = QuestVisibilityRules.getVisibleQuests(WerewolfQuests.ALL, afterCodex);
        assertEquals(3, step1.size());
        assertTrue(step1.stream().anyMatch(v -> v.definition().id().equals(WerewolfQuests.BITE_TRANSFORM)));
        assertTrue(step1.stream().anyMatch(v -> v.definition().id().equals(WerewolfQuests.VOLUNTARY_TRANSFORM)));
        // Future quest next_fullmoon must NOT be visible yet
        assertFalse(step1.stream().anyMatch(v -> v.definition().id().equals(WerewolfQuests.NEXT_FULLMOON)));
    }

    @Test
    void suspendedStatusAndBranchSwitching() {
        Set<net.minecraft.resources.Identifier> completedIntro = Set.of(
                WerewolfQuests.CRAFTED_CODEX,
                WerewolfQuests.BITE_TRANSFORM,
                WerewolfQuests.NEXT_FULLMOON,
                WerewolfQuests.FIND_VILLAGE_WEREWOLF,
                WerewolfQuests.SATURE_YOUR_HUNGER
        );
        // Player locked into GOOD branch with karma +40, then karma drops to -40 (EVIL)
        PlayerQuests suspendedState = new PlayerQuests(
                -40, completedIntro, Map.of(), Optional.of(KarmaAlignment.GOOD), Optional.empty()
        );
        List<VisibleQuest> visible = QuestVisibilityRules.getVisibleQuests(WerewolfQuests.ALL, suspendedState);
        VisibleQuest last = visible.get(visible.size() - 1);
        assertEquals(WerewolfQuests.IM_NOT_A_KILLER, last.definition().id());
        assertEquals(QuestStatus.SUSPENDED, last.status());

        // Switching lockedBranch to current alignment (EVIL) un-suspends and shows EVIL branch
        PlayerQuests switched = suspendedState.withLockedBranch(Optional.of(KarmaAlignment.EVIL));
        List<VisibleQuest> visibleAfterSwitch = QuestVisibilityRules.getVisibleQuests(WerewolfQuests.ALL, switched);
        VisibleQuest lastAfterSwitch = visibleAfterSwitch.get(visibleAfterSwitch.size() - 1);
        assertEquals(WerewolfQuests.PURE_CARNAGE, lastAfterSwitch.definition().id());
        assertEquals(QuestStatus.AVAILABLE, lastAfterSwitch.status());
    }

    @Test
    void maxOneHiddenPassiveStored() {
        PlayerQuests withBeastless = PlayerQuests.DEFAULT
                .withActiveHiddenPassive(Optional.of(QuestService.PASSIVE_BEASTLESS));
        assertEquals(Optional.of(QuestService.PASSIVE_BEASTLESS), withBeastless.getActiveHiddenPassive());

        PlayerQuests switched = withBeastless
                .withActiveHiddenPassive(Optional.of(QuestService.PASSIVE_CAMOUFLAGE));
        assertEquals(Optional.of(QuestService.PASSIVE_CAMOUFLAGE), switched.getActiveHiddenPassive());
    }
}
