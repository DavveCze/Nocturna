package cz.wolfyr.nocturna.core.quest;

import cz.wolfyr.nocturna.core.attachment.PlayerQuests;
import cz.wolfyr.nocturna.core.karma.KarmaAlignment;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Pure visibility rules implementing the "completed + 1" rule:
 * only completed quests and at most one next available step (or branch choices) are visible.
 * Future quests are never spoiled.
 */
public final class QuestVisibilityRules {

    public enum QuestStatus {
        COMPLETED,
        AVAILABLE,
        SUSPENDED
    }

    public record VisibleQuest(QuestDefinition definition, QuestStatus status, int currentProgress) {}

    private QuestVisibilityRules() {}

    public static List<VisibleQuest> getVisibleQuests(List<QuestDefinition> allQuests, PlayerQuests state) {
        List<VisibleQuest> result = new ArrayList<>();
        Set<net.minecraft.resources.Identifier> completed = state.getCompletedQuests();
        KarmaAlignment currentAlignment = state.getAlignment();

        // 1. Add all completed quests in definition order
        for (QuestDefinition def : allQuests) {
            if (completed.contains(def.id())) {
                result.add(new VisibleQuest(def, QuestStatus.COMPLETED, def.targetCount()));
            }
        }

        // 2. Find the next available quest(s) whose prerequisites are met
        List<QuestDefinition> nextCandidates = new ArrayList<>();
        for (QuestDefinition def : allQuests) {
            if (completed.contains(def.id()) || isChoiceGroupSatisfied(def, allQuests, completed)) {
                continue;
            }
            if (arePrerequisitesMet(def, completed)) {
                nextCandidates.add(def);
            }
        }

        if (nextCandidates.isEmpty()) {
            return result;
        }

        // 3. Filter/resolve karma-gated vs non-karma-gated candidates
        boolean hasKarmaGated = nextCandidates.stream().anyMatch(q -> q.requiredAlignment().isPresent());
        if (hasKarmaGated) {
            KarmaAlignment targetBranch = state.getLockedBranch().orElse(currentAlignment);
            for (QuestDefinition candidate : nextCandidates) {
                if (candidate.requiredAlignment().isPresent() && candidate.requiredAlignment().get() == targetBranch) {
                    boolean suspended = state.getLockedBranch().isPresent() && state.getLockedBranch().get() != currentAlignment;
                    QuestStatus status = suspended ? QuestStatus.SUSPENDED : QuestStatus.AVAILABLE;
                    result.add(new VisibleQuest(candidate, status, state.getProgress(candidate.id())));
                    break; // At most 1 active karma step; do not hide non-karma endgame continuations
                }
            }
        }

        // Non-karma branching (e.g. a | b) or common endgame continuation
        for (QuestDefinition candidate : nextCandidates) {
            if (candidate.requiredAlignment().isEmpty()) {
                result.add(new VisibleQuest(candidate, QuestStatus.AVAILABLE, state.getProgress(candidate.id())));
            }
        }

        return result;
    }

    public static boolean arePrerequisitesMet(QuestDefinition def, Set<net.minecraft.resources.Identifier> completed) {
        if (def.prerequisites().isEmpty()) {
            return true;
        }
        if (def.prerequisiteMode() == QuestDefinition.PrerequisiteMode.ANY) {
            for (net.minecraft.resources.Identifier prereq : def.prerequisites()) {
                if (completed.contains(prereq)) {
                    return true;
                }
            }
            return false;
        }
        return completed.containsAll(def.prerequisites());
    }

    public static boolean isChoiceGroupSatisfied(
            QuestDefinition def,
            List<QuestDefinition> allQuests,
            Set<net.minecraft.resources.Identifier> completed
    ) {
        if (def.choiceGroup().isEmpty()) {
            return false;
        }
        net.minecraft.resources.Identifier group = def.choiceGroup().get();
        for (QuestDefinition other : allQuests) {
            if (!other.id().equals(def.id())
                    && other.choiceGroup().isPresent()
                    && other.choiceGroup().get().equals(group)
                    && completed.contains(other.id())) {
                return true;
            }
        }
        return false;
    }
}
