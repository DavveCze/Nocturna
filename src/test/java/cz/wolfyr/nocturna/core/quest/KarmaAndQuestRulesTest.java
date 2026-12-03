package cz.wolfyr.nocturna.core.quest;

import com.mojang.serialization.DataResult;
import cz.wolfyr.nocturna.core.attachment.PlayerQuests;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import cz.wolfyr.nocturna.core.karma.KarmaRules;
import cz.wolfyr.nocturna.core.quest.QuestVisibilityRules.QuestStatus;
import cz.wolfyr.nocturna.core.quest.QuestVisibilityRules.VisibleQuest;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.werewolves.quest.WerewolfQuests;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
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

    @Test
    void invalidLockedBranchInNbtProducesDataResultErrorInsteadOfException() {
        CompoundTag tag = new CompoundTag();
        tag.putString("locked_branch", "invalid_alignment");
        DataResult<PlayerQuests> parsed = PlayerQuests.CODEC.parse(NbtOps.INSTANCE, tag);
        assertTrue(parsed.isError());
    }

    @Test
    void questGraphValidationRejectsDuplicatesUnknownPrerequisitesAndCycles() {
        Identifier arch = NocturnaConstants.ARCHETYPE_WEREWOLF;
        Identifier q1 = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "test_q1");
        Identifier q2 = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "test_q2");
        Identifier missing = Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "missing_prereq");

        QuestDefinition def1 = new QuestDefinition(q1, arch, Set.of(), QuestDefinition.PrerequisiteMode.ALL, Optional.empty(), 1, 0, 0, List.of());
        assertThrows(IllegalArgumentException.class, () -> QuestService.validateQuestGraph(arch, List.of(def1, def1)));

        QuestDefinition defMissing = new QuestDefinition(q1, arch, Set.of(missing), QuestDefinition.PrerequisiteMode.ALL, Optional.empty(), 1, 0, 0, List.of());
        assertThrows(IllegalArgumentException.class, () -> QuestService.validateQuestGraph(arch, List.of(defMissing)));

        QuestDefinition cycleA = new QuestDefinition(q1, arch, Set.of(q2), QuestDefinition.PrerequisiteMode.ALL, Optional.empty(), 1, 0, 0, List.of());
        QuestDefinition cycleB = new QuestDefinition(q2, arch, Set.of(q1), QuestDefinition.PrerequisiteMode.ALL, Optional.empty(), 1, 0, 0, List.of());
        assertThrows(IllegalArgumentException.class, () -> QuestService.validateQuestGraph(arch, List.of(cycleA, cycleB)));
    }

    @Test
    void becomingQuestsAllowedForHumanWithoutArchetypeAndMutuallyExclusive() {
        WerewolfQuests.register();
        PlayerTransformation human = PlayerTransformation.DEFAULT;
        PlayerTransformation werewolf = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
        PlayerTransformation otherArchetype = PlayerTransformation.DEFAULT.withArchetype(
                Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter")
        );

        QuestDefinition craftedCodex = QuestService.getQuest(WerewolfQuests.CRAFTED_CODEX).orElseThrow();
        QuestDefinition biteTransform = QuestService.getQuest(WerewolfQuests.BITE_TRANSFORM).orElseThrow();
        QuestDefinition voluntaryTransform = QuestService.getQuest(WerewolfQuests.VOLUNTARY_TRANSFORM).orElseThrow();
        QuestDefinition nextFullmoon = QuestService.getQuest(WerewolfQuests.NEXT_FULLMOON).orElseThrow();

        // Human without archetype can complete CRAFTED_CODEX, but NOT NEXT_FULLMOON
        assertTrue(QuestService.canProgressQuest(craftedCodex, PlayerQuests.DEFAULT, human, WerewolfQuests.ALL));
        assertFalse(QuestService.canProgressQuest(craftedCodex, PlayerQuests.DEFAULT, otherArchetype, WerewolfQuests.ALL));

        PlayerQuests afterCodex = PlayerQuests.DEFAULT.withCompletedQuest(WerewolfQuests.CRAFTED_CODEX);
        assertTrue(QuestService.canProgressQuest(biteTransform, afterCodex, werewolf, WerewolfQuests.ALL));
        assertTrue(QuestService.canProgressQuest(voluntaryTransform, afterCodex, werewolf, WerewolfQuests.ALL));

        // After completing BITE_TRANSFORM, VOLUNTARY_TRANSFORM is excluded by choiceGroup
        PlayerQuests afterBite = afterCodex.withCompletedQuest(WerewolfQuests.BITE_TRANSFORM);
        assertFalse(QuestService.canProgressQuest(voluntaryTransform, afterBite, werewolf, WerewolfQuests.ALL));
        List<VisibleQuest> visibleAfterBite = QuestVisibilityRules.getVisibleQuests(WerewolfQuests.ALL, afterBite);
        assertFalse(visibleAfterBite.stream().anyMatch(v -> v.definition().id().equals(WerewolfQuests.VOLUNTARY_TRANSFORM)));
        assertTrue(visibleAfterBite.stream().anyMatch(v -> v.definition().id().equals(WerewolfQuests.NEXT_FULLMOON)));

        // NEXT_FULLMOON requires active werewolf archetype
        assertFalse(QuestService.canProgressQuest(nextFullmoon, afterBite, human, WerewolfQuests.ALL));
        assertTrue(QuestService.canProgressQuest(nextFullmoon, afterBite, werewolf, WerewolfQuests.ALL));
    }

    @Test
    void lockedBranchBlocksOtherAlignmentQuestsEvenWhenBranchMatchesCurrentAlignment() {
        WerewolfQuests.register();
        PlayerTransformation werewolf = PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
        Set<Identifier> completedIntro = Set.of(
                WerewolfQuests.CRAFTED_CODEX,
                WerewolfQuests.BITE_TRANSFORM,
                WerewolfQuests.NEXT_FULLMOON,
                WerewolfQuests.FIND_VILLAGE_WEREWOLF,
                WerewolfQuests.SATURE_YOUR_HUNGER
        );
        PlayerQuests lockedGood = new PlayerQuests(
                50, completedIntro, Map.of(), Optional.of(KarmaAlignment.GOOD), Optional.empty()
        );

        QuestDefinition goodQuest = QuestService.getQuest(WerewolfQuests.IM_NOT_A_KILLER).orElseThrow();
        QuestDefinition evilQuest = QuestService.getQuest(WerewolfQuests.PURE_CARNAGE).orElseThrow();

        assertFalse(QuestService.isSuspended(goodQuest, lockedGood));
        assertTrue(QuestService.canProgressQuest(goodQuest, lockedGood, werewolf, WerewolfQuests.ALL));

        assertTrue(QuestService.isSuspended(evilQuest, lockedGood));
        assertFalse(QuestService.canProgressQuest(evilQuest, lockedGood, werewolf, WerewolfQuests.ALL));
    }

    @Test
    void uniqueLivestockTrackingAndOathResetAndEndgameVisibilityAfterKarmaChange() {
        PlayerQuests base = PlayerQuests.DEFAULT.withProgress(WerewolfQuests.IM_NOT_A_KILLER, 5);
        assertEquals(5, base.getProgress(WerewolfQuests.IM_NOT_A_KILLER));
        PlayerQuests reset = base.withProgress(WerewolfQuests.IM_NOT_A_KILLER, 0);
        assertEquals(0, reset.getProgress(WerewolfQuests.IM_NOT_A_KILLER));

        // 4 unique livestock types vs duplicates
        Identifier cow = Identifier.fromNamespaceAndPath("minecraft", "cow");
        Identifier pig = Identifier.fromNamespaceAndPath("minecraft", "pig");
        Identifier sheep = Identifier.fromNamespaceAndPath("minecraft", "sheep");
        Identifier chicken = Identifier.fromNamespaceAndPath("minecraft", "chicken");

        PlayerQuests bred = PlayerQuests.DEFAULT
                .withBredLivestockType(cow)
                .withBredLivestockType(cow)
                .withBredLivestockType(pig)
                .withBredLivestockType(sheep);
        assertEquals(3, bred.getBredLivestockTypes().size());
        bred = bred.withBredLivestockType(chicken);
        assertEquals(4, bred.getBredLivestockTypes().size());

        // Completing GOOD branch and changing karma/branch to EVIL must NOT hide endgame quest
        Set<Identifier> completedGoodBranch = Set.of(
                WerewolfQuests.CRAFTED_CODEX,
                WerewolfQuests.BITE_TRANSFORM,
                WerewolfQuests.NEXT_FULLMOON,
                WerewolfQuests.FIND_VILLAGE_WEREWOLF,
                WerewolfQuests.SATURE_YOUR_HUNGER,
                WerewolfQuests.IM_NOT_A_KILLER,
                WerewolfQuests.I_NEED_MORE_FOOD,
                WerewolfQuests.THERE_IS_NO_SAFE_PLACE
        );
        PlayerQuests evilAfterGood = new PlayerQuests(
                -50, completedGoodBranch, Map.of(), Optional.of(KarmaAlignment.EVIL), Optional.empty()
        );
        List<VisibleQuest> visible = QuestVisibilityRules.getVisibleQuests(WerewolfQuests.ALL, evilAfterGood);
        assertTrue(visible.stream().anyMatch(v ->
                v.definition().id().equals(WerewolfQuests.I_NEED_TO_MAKE_AN_ARMY)
                        && v.status() == QuestStatus.AVAILABLE
        ));
    }
}
