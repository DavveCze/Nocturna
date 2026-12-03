package cz.wolfyr.nocturna.core.quest;

import com.mojang.serialization.DataResult;
import cz.wolfyr.nocturna.core.attachment.PlayerQuests;
import cz.wolfyr.nocturna.core.attachment.PlayerQuests.TransformationOrigin;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import cz.wolfyr.nocturna.core.quest.QuestService.MilestoneEvaluationResult;
import cz.wolfyr.nocturna.core.quest.QuestVisibilityRules.QuestStatus;
import cz.wolfyr.nocturna.core.quest.QuestVisibilityRules.VisibleQuest;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.werewolves.quest.HunterSurvivalTracker;
import cz.wolfyr.nocturna.werewolves.quest.WerewolfQuests;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class QuestStabilization20A1Test {

    private static final PlayerTransformation WEREWOLF =
            PlayerTransformation.DEFAULT.withArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
    private static final PlayerTransformation HUNTER =
            PlayerTransformation.DEFAULT.withArchetype(Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter"));

    @BeforeAll
    static void registerQuests() {
        WerewolfQuests.register();
    }

    @Test
    void transformationBeforeCodexThenCraftCodexContinuesWithoutSoftlock() {
        // First transformation occurs before CRAFTED_CODEX is completed
        PlayerQuests afterTransform = PlayerQuests.DEFAULT
                .withFirstTransformationOrigin(Optional.of(TransformationOrigin.BITE));

        // Before crafting codex, BITE_TRANSFORM cannot complete yet
        MilestoneEvaluationResult beforeCodex = QuestService.evaluateWerewolfMilestones(afterTransform, WEREWOLF);
        assertTrue(beforeCodex.completedQuestId().isEmpty());
        assertEquals(0, beforeCodex.xpAwarded());
        assertFalse(beforeCodex.quests().isCompleted(WerewolfQuests.BITE_TRANSFORM));

        // Only CRAFTED_CODEX is visible
        List<VisibleQuest> visibleBeforeCodex = QuestVisibilityRules.getVisibleQuests(WerewolfQuests.ALL, beforeCodex.quests());
        assertEquals(1, visibleBeforeCodex.size());
        assertEquals(WerewolfQuests.CRAFTED_CODEX, visibleBeforeCodex.get(0).definition().id());

        // Player crafts Codex Lycanis -> CRAFTED_CODEX completes -> re-evaluate milestones
        PlayerQuests afterCodex = beforeCodex.quests().withCompletedQuest(WerewolfQuests.CRAFTED_CODEX);
        MilestoneEvaluationResult afterCodexEval = QuestService.evaluateWerewolfMilestones(afterCodex, WEREWOLF);

        assertEquals(Optional.of(WerewolfQuests.BITE_TRANSFORM), afterCodexEval.completedQuestId());
        assertEquals(50, afterCodexEval.xpAwarded());
        assertEquals(1, afterCodexEval.skillPointsAwarded());
        assertTrue(afterCodexEval.quests().isCompleted(WerewolfQuests.BITE_TRANSFORM));
        assertFalse(afterCodexEval.quests().isCompleted(WerewolfQuests.VOLUNTARY_TRANSFORM));

        // Alternative VOLUNTARY_TRANSFORM is blocked and NEXT_FULLMOON is now available
        QuestDefinition voluntary = QuestService.getQuest(WerewolfQuests.VOLUNTARY_TRANSFORM).orElseThrow();
        QuestDefinition nextFullmoon = QuestService.getQuest(WerewolfQuests.NEXT_FULLMOON).orElseThrow();
        assertFalse(QuestService.canProgressQuest(voluntary, afterCodexEval.quests(), WEREWOLF, WerewolfQuests.ALL));
        assertTrue(QuestService.canProgressQuest(nextFullmoon, afterCodexEval.quests(), WEREWOLF, WerewolfQuests.ALL));

        List<VisibleQuest> visibleAfter = QuestVisibilityRules.getVisibleQuests(WerewolfQuests.ALL, afterCodexEval.quests());
        assertEquals(3, visibleAfter.size()); // CRAFTED_CODEX, BITE_TRANSFORM, NEXT_FULLMOON
        assertEquals(WerewolfQuests.NEXT_FULLMOON, visibleAfter.get(2).definition().id());
        assertEquals(QuestStatus.AVAILABLE, visibleAfter.get(2).status());
    }

    @Test
    void codexBeforeTransformationForBiteAndElixirSeparately() {
        PlayerQuests withCodex = PlayerQuests.DEFAULT.withCompletedQuest(WerewolfQuests.CRAFTED_CODEX);

        // Bite path
        PlayerQuests biteState = withCodex.withFirstTransformationOrigin(Optional.of(TransformationOrigin.BITE));
        MilestoneEvaluationResult biteEval = QuestService.evaluateWerewolfMilestones(biteState, WEREWOLF);
        assertEquals(Optional.of(WerewolfQuests.BITE_TRANSFORM), biteEval.completedQuestId());
        assertTrue(biteEval.quests().isCompleted(WerewolfQuests.BITE_TRANSFORM));
        assertFalse(biteEval.quests().isCompleted(WerewolfQuests.VOLUNTARY_TRANSFORM));

        // Elixir path
        PlayerQuests elixirState = withCodex.withFirstTransformationOrigin(Optional.of(TransformationOrigin.ELIXIR));
        MilestoneEvaluationResult elixirEval = QuestService.evaluateWerewolfMilestones(elixirState, WEREWOLF);
        assertEquals(Optional.of(WerewolfQuests.VOLUNTARY_TRANSFORM), elixirEval.completedQuestId());
        assertTrue(elixirEval.quests().isCompleted(WerewolfQuests.VOLUNTARY_TRANSFORM));
        assertFalse(elixirEval.quests().isCompleted(WerewolfQuests.BITE_TRANSFORM));
    }

    @Test
    void repeatedMilestoneEvaluationIsIdempotentAndGrantsRewardOnlyOnce() {
        PlayerQuests initial = PlayerQuests.DEFAULT
                .withCompletedQuest(WerewolfQuests.CRAFTED_CODEX)
                .withFirstTransformationOrigin(Optional.of(TransformationOrigin.ELIXIR));

        MilestoneEvaluationResult first = QuestService.evaluateWerewolfMilestones(initial, WEREWOLF);
        assertEquals(Optional.of(WerewolfQuests.VOLUNTARY_TRANSFORM), first.completedQuestId());
        assertEquals(50, first.xpAwarded());
        assertEquals(1, first.skillPointsAwarded());

        // Second evaluation must grant 0 XP / 0 SP and not complete anything else
        MilestoneEvaluationResult second = QuestService.evaluateWerewolfMilestones(first.quests(), WEREWOLF);
        assertTrue(second.completedQuestId().isEmpty());
        assertEquals(0, second.xpAwarded());
        assertEquals(0, second.skillPointsAwarded());
        assertEquals(first.quests().getCompletedQuests(), second.quests().getCompletedQuests());

        // Even if origin somehow got flipped to BITE, choiceGroup prevents completing BITE_TRANSFORM
        PlayerQuests tampered = second.quests().withFirstTransformationOrigin(Optional.of(TransformationOrigin.BITE));
        MilestoneEvaluationResult third = QuestService.evaluateWerewolfMilestones(tampered, WEREWOLF);
        assertTrue(third.completedQuestId().isEmpty());
        assertEquals(0, third.xpAwarded());
        assertFalse(third.quests().isCompleted(WerewolfQuests.BITE_TRANSFORM));
    }

    @Test
    void legacyWerewolfMigrationUsesNeutralRecoveryWithoutGuessingOriginOrTouchingOtherArchetypes() {
        // Legacy werewolf with CRAFTED_CODEX done, no firstTransformationOrigin, neither origin quest done
        PlayerQuests legacyWerewolf = PlayerQuests.DEFAULT.withCompletedQuest(WerewolfQuests.CRAFTED_CODEX);
        PlayerQuests migrated = QuestService.migrateLegacyWerewolfState(legacyWerewolf, WEREWOLF);

        assertEquals(Optional.of(TransformationOrigin.LEGACY_RECOVERY), migrated.getFirstTransformationOrigin());
        assertFalse(migrated.isCompleted(WerewolfQuests.BITE_TRANSFORM));
        assertFalse(migrated.isCompleted(WerewolfQuests.VOLUNTARY_TRANSFORM));

        // Re-evaluation grants no double rewards
        MilestoneEvaluationResult eval = QuestService.evaluateWerewolfMilestones(migrated, WEREWOLF);
        assertEquals(0, eval.xpAwarded());
        assertEquals(0, eval.skillPointsAwarded());

        // Both origin alternatives are closed; NEXT_FULLMOON is unlocked
        QuestDefinition bite = QuestService.getQuest(WerewolfQuests.BITE_TRANSFORM).orElseThrow();
        QuestDefinition voluntary = QuestService.getQuest(WerewolfQuests.VOLUNTARY_TRANSFORM).orElseThrow();
        QuestDefinition nextFullmoon = QuestService.getQuest(WerewolfQuests.NEXT_FULLMOON).orElseThrow();
        assertFalse(QuestService.canProgressQuest(bite, migrated, WEREWOLF, WerewolfQuests.ALL));
        assertFalse(QuestService.canProgressQuest(voluntary, migrated, WEREWOLF, WerewolfQuests.ALL));
        assertTrue(QuestService.canProgressQuest(nextFullmoon, migrated, WEREWOLF, WerewolfQuests.ALL));

        List<VisibleQuest> visible = QuestVisibilityRules.getVisibleQuests(WerewolfQuests.ALL, migrated);
        assertEquals(2, visible.size()); // CRAFTED_CODEX (completed) + NEXT_FULLMOON (available)
        assertEquals(WerewolfQuests.NEXT_FULLMOON, visible.get(1).definition().id());

        // Other archetype is never migrated and cannot progress werewolf quests
        PlayerQuests nonWerewolf = QuestService.migrateLegacyWerewolfState(legacyWerewolf, HUNTER);
        assertTrue(nonWerewolf.getFirstTransformationOrigin().isEmpty());
        assertFalse(QuestService.canProgressQuest(nextFullmoon, migrated, HUNTER, WerewolfQuests.ALL));
    }

    @Test
    void goodBranchCompletedThenKarmaChangesShowsAndAllowsOnlyOneEndgameStep() {
        Set<Identifier> completedGood = Set.of(
                WerewolfQuests.CRAFTED_CODEX,
                WerewolfQuests.BITE_TRANSFORM,
                WerewolfQuests.NEXT_FULLMOON,
                WerewolfQuests.FIND_VILLAGE_WEREWOLF,
                WerewolfQuests.SATURE_YOUR_HUNGER,
                WerewolfQuests.IM_NOT_A_KILLER,
                WerewolfQuests.I_NEED_MORE_FOOD,
                WerewolfQuests.THERE_IS_NO_SAFE_PLACE
        );
        // Karma dropped to EVIL (-50) after completing GOOD terminal quest
        PlayerQuests evilAfterGood = new PlayerQuests(
                -50, completedGood, Map.of(), Optional.of(KarmaAlignment.GOOD), Optional.empty()
        );

        // Visibility: all 8 completed + ONLY I_NEED_TO_MAKE_AN_ARMY (never PURE_CARNAGE or WHAT_HAVE_I_DONE)
        List<VisibleQuest> visible = QuestVisibilityRules.getVisibleQuests(WerewolfQuests.ALL, evilAfterGood);
        List<VisibleQuest> nonCompleted = visible.stream()
                .filter(v -> v.status() != QuestStatus.COMPLETED)
                .toList();
        assertEquals(1, nonCompleted.size());
        assertEquals(WerewolfQuests.I_NEED_TO_MAKE_AN_ARMY, nonCompleted.get(0).definition().id());
        assertEquals(QuestStatus.AVAILABLE, nonCompleted.get(0).status());

        // Server-side validation: cannot progress EVIL/NEUTRAL branches or switch karma branch after terminal quest
        QuestDefinition pureCarnage = QuestService.getQuest(WerewolfQuests.PURE_CARNAGE).orElseThrow();
        QuestDefinition whatHaveIDone = QuestService.getQuest(WerewolfQuests.WHAT_HAVE_I_DONE).orElseThrow();
        QuestDefinition makeArmy = QuestService.getQuest(WerewolfQuests.I_NEED_TO_MAKE_AN_ARMY).orElseThrow();

        assertFalse(QuestService.canProgressQuest(pureCarnage, evilAfterGood, WEREWOLF, WerewolfQuests.ALL));
        assertFalse(QuestService.canProgressQuest(whatHaveIDone, evilAfterGood, WEREWOLF, WerewolfQuests.ALL));
        assertTrue(QuestService.canProgressQuest(makeArmy, evilAfterGood, WEREWOLF, WerewolfQuests.ALL));
        assertFalse(QuestService.canSwitchKarmaBranch(evilAfterGood, WerewolfQuests.ALL));
    }

    @Test
    void unfinishedBranchAllowsExplicitBranchSwitch() {
        Set<Identifier> completedPartialGood = Set.of(
                WerewolfQuests.CRAFTED_CODEX,
                WerewolfQuests.BITE_TRANSFORM,
                WerewolfQuests.NEXT_FULLMOON,
                WerewolfQuests.FIND_VILLAGE_WEREWOLF,
                WerewolfQuests.SATURE_YOUR_HUNGER,
                WerewolfQuests.IM_NOT_A_KILLER
        );
        PlayerQuests suspendedGood = new PlayerQuests(
                -50, completedPartialGood, Map.of(), Optional.of(KarmaAlignment.GOOD), Optional.empty()
        );

        assertTrue(QuestService.canSwitchKarmaBranch(suspendedGood, WerewolfQuests.ALL));

        PlayerQuests switched = suspendedGood.withLockedBranch(Optional.of(KarmaAlignment.EVIL));
        List<VisibleQuest> visible = QuestVisibilityRules.getVisibleQuests(WerewolfQuests.ALL, switched);
        List<VisibleQuest> nonCompleted = visible.stream()
                .filter(v -> v.status() != QuestStatus.COMPLETED)
                .toList();
        assertEquals(1, nonCompleted.size());
        assertEquals(WerewolfQuests.PURE_CARNAGE, nonCompleted.get(0).definition().id());
        assertEquals(QuestStatus.AVAILABLE, nonCompleted.get(0).status());

        // Previously completed GOOD quest remains in history
        assertTrue(switched.isCompleted(WerewolfQuests.IM_NOT_A_KILLER));
    }

    @Test
    void disallowedSpeciesAndDuplicatesDoNotAdvanceUniqueLivestockProgress() {
        Set<Identifier> prereqsDone = Set.of(
                WerewolfQuests.CRAFTED_CODEX,
                WerewolfQuests.BITE_TRANSFORM,
                WerewolfQuests.NEXT_FULLMOON,
                WerewolfQuests.FIND_VILLAGE_WEREWOLF,
                WerewolfQuests.SATURE_YOUR_HUNGER,
                WerewolfQuests.IM_NOT_A_KILLER
        );
        PlayerQuests state = new PlayerQuests(
                50, prereqsDone, Map.of(), Optional.of(KarmaAlignment.GOOD), Optional.empty()
        );
        QuestDefinition foodQuest = QuestService.getQuest(WerewolfQuests.I_NEED_MORE_FOOD).orElseThrow();

        Identifier wolf = Identifier.fromNamespaceAndPath("minecraft", "wolf");
        Identifier cow = Identifier.fromNamespaceAndPath("minecraft", "cow");
        Identifier pig = Identifier.fromNamespaceAndPath("minecraft", "pig");

        // Disallowed species (e.g. wolf, isAllowedType = false) must not advance progress
        PlayerQuests afterWolf = QuestService.applyUniqueBredLivestock(
                state, foodQuest, WEREWOLF, WerewolfQuests.ALL, wolf, false
        );
        assertSame(state, afterWolf);
        assertEquals(0, afterWolf.getProgress(WerewolfQuests.I_NEED_MORE_FOOD));
        assertTrue(afterWolf.getBredLivestockTypes().isEmpty());

        // Allowed cow -> 1
        PlayerQuests afterCow = QuestService.applyUniqueBredLivestock(
                afterWolf, foodQuest, WEREWOLF, WerewolfQuests.ALL, cow, true
        );
        assertEquals(1, afterCow.getProgress(WerewolfQuests.I_NEED_MORE_FOOD));
        assertEquals(Set.of(cow), afterCow.getBredLivestockTypes());

        // Duplicate cow -> no progress
        PlayerQuests afterDuplicateCow = QuestService.applyUniqueBredLivestock(
                afterCow, foodQuest, WEREWOLF, WerewolfQuests.ALL, cow, true
        );
        assertSame(afterCow, afterDuplicateCow);
        assertEquals(1, afterDuplicateCow.getProgress(WerewolfQuests.I_NEED_MORE_FOOD));

        // Allowed pig -> 2, and NBT round-trip preserves valid progress and milestone
        PlayerQuests afterPig = QuestService.applyUniqueBredLivestock(
                afterDuplicateCow, foodQuest, WEREWOLF, WerewolfQuests.ALL, pig, true
        ).withFirstTransformationOrigin(Optional.of(TransformationOrigin.BITE));

        DataResult<Tag> encoded = PlayerQuests.CODEC.encodeStart(NbtOps.INSTANCE, afterPig);
        assertTrue(encoded.result().isPresent());
        DataResult<PlayerQuests> decoded = PlayerQuests.CODEC.parse(NbtOps.INSTANCE, encoded.result().get());
        assertTrue(decoded.result().isPresent());
        assertEquals(Set.of(cow, pig), decoded.result().get().getBredLivestockTypes());
        assertEquals(2, decoded.result().get().getProgress(WerewolfQuests.I_NEED_MORE_FOOD));
        assertEquals(Optional.of(TransformationOrigin.BITE), decoded.result().get().getFirstTransformationOrigin());
    }

    @Test
    void hunterSurvivalRequires300UninterruptedTicksAndResetsOnInterruption() {
        HunterSurvivalTracker tracker = new HunterSurvivalTracker();
        UUID playerId = UUID.randomUUID();

        // 299 ticks is not enough
        for (int i = 0; i < 299; i++) {
            assertFalse(tracker.tick(playerId, true));
        }
        assertEquals(299, tracker.getTicks(playerId));

        // Interruption (e.g. lost proximity / quest unavailable) resets to 0
        assertFalse(tracker.tick(playerId, false));
        assertEquals(0, tracker.getTicks(playerId));

        // Explicit reset (e.g. hunter killed, death, logout, dimension change) also clears progress
        for (int i = 0; i < 150; i++) {
            assertFalse(tracker.tick(playerId, true));
        }
        tracker.reset(playerId);
        assertEquals(0, tracker.getTicks(playerId));

        // Full 300 uninterrupted ticks completes on the 300th tick
        for (int i = 0; i < 299; i++) {
            assertFalse(tracker.tick(playerId, true));
        }
        assertTrue(tracker.tick(playerId, true));
        assertEquals(0, tracker.getTicks(playerId));
    }

    @Test
    void historicalDisallowedLivestockIdsDoNotCountTowardCompletionAndStaleCounterReconciles() {
        Set<Identifier> prereqsDone = Set.of(
                WerewolfQuests.CRAFTED_CODEX,
                WerewolfQuests.BITE_TRANSFORM,
                WerewolfQuests.NEXT_FULLMOON,
                WerewolfQuests.FIND_VILLAGE_WEREWOLF,
                WerewolfQuests.SATURE_YOUR_HUNGER,
                WerewolfQuests.IM_NOT_A_KILLER
        );
        QuestDefinition foodQuest = QuestService.getQuest(WerewolfQuests.I_NEED_MORE_FOOD).orElseThrow();
        Identifier cow = Identifier.fromNamespaceAndPath("minecraft", "cow");
        Identifier pig = Identifier.fromNamespaceAndPath("minecraft", "pig");
        Identifier sheep = Identifier.fromNamespaceAndPath("minecraft", "sheep");
        Identifier wolf = Identifier.fromNamespaceAndPath("minecraft", "wolf");
        Identifier horse = Identifier.fromNamespaceAndPath("minecraft", "horse");
        Set<Identifier> allowedNow = Set.of(cow, pig, sheep);

        // Legacy state has 2 valid (cow, pig) + 2 historical disallowed (wolf, horse) and inflated counter = 4
        PlayerQuests legacyState = new PlayerQuests(
                50,
                prereqsDone,
                Map.of(WerewolfQuests.I_NEED_MORE_FOOD, 4),
                Optional.of(KarmaAlignment.GOOD),
                Optional.empty(),
                Set.of(),
                Set.of(cow, pig, wolf, horse),
                Optional.of(TransformationOrigin.BITE)
        );

        // Only 2 valid species match the tag intersection -> must not complete
        assertEquals(2, QuestService.countValidBredLivestockTypes(legacyState, allowedNow::contains));

        // Reconciliation aligns stale counter from 4 down to 2 without needing a new breed event
        PlayerQuests reconciled = QuestService.reconcileUniqueBredLivestockProgress(legacyState, foodQuest, allowedNow::contains);
        assertEquals(2, reconciled.getProgress(WerewolfQuests.I_NEED_MORE_FOOD));
        assertEquals(Set.of(cow, pig, wolf, horse), reconciled.getBredLivestockTypes());

        // Adding a duplicate valid species does nothing
        PlayerQuests afterDup = QuestService.applyUniqueBredLivestock(
                reconciled, foodQuest, WEREWOLF, WerewolfQuests.ALL, cow, allowedNow::contains
        );
        assertSame(reconciled, afterDup);

        // Adding a 3rd valid species (sheep) updates progress to 3 (not 5!)
        PlayerQuests afterSheep = QuestService.applyUniqueBredLivestock(
                reconciled, foodQuest, WEREWOLF, WerewolfQuests.ALL, sheep, allowedNow::contains
        );
        assertEquals(3, afterSheep.getProgress(WerewolfQuests.I_NEED_MORE_FOOD));
        assertEquals(3, QuestService.countValidBredLivestockTypes(afterSheep, allowedNow::contains));

        // NBT round-trip preserves valid species and reconciled progress
        DataResult<Tag> encoded = PlayerQuests.CODEC.encodeStart(NbtOps.INSTANCE, afterSheep);
        assertTrue(encoded.result().isPresent());
        DataResult<PlayerQuests> decoded = PlayerQuests.CODEC.parse(NbtOps.INSTANCE, encoded.result().get());
        assertTrue(decoded.result().isPresent());
        assertEquals(3, decoded.result().get().getProgress(WerewolfQuests.I_NEED_MORE_FOOD));
        assertTrue(decoded.result().get().getBredLivestockTypes().containsAll(Set.of(cow, pig, sheep)));

        // Already completed quest is never revoked even if historical types are disallowed now
        Set<Identifier> completedSet = new java.util.HashSet<>(prereqsDone);
        completedSet.add(WerewolfQuests.I_NEED_MORE_FOOD);
        PlayerQuests alreadyCompleted = new PlayerQuests(
                50,
                completedSet,
                Map.of(WerewolfQuests.I_NEED_MORE_FOOD, 4),
                Optional.of(KarmaAlignment.GOOD),
                Optional.empty(),
                Set.of(),
                Set.of(wolf, horse),
                Optional.of(TransformationOrigin.BITE)
        );
        PlayerQuests afterReconcileCompleted = QuestService.reconcileUniqueBredLivestockProgress(
                alreadyCompleted, foodQuest, allowedNow::contains
        );
        assertSame(alreadyCompleted, afterReconcileCompleted);
        assertTrue(afterReconcileCompleted.isCompleted(WerewolfQuests.I_NEED_MORE_FOOD));
    }
}
