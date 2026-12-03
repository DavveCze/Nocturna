package cz.wolfyr.nocturna.core.quest;

import cz.wolfyr.nocturna.core.attachment.PlayerQuests;
import cz.wolfyr.nocturna.core.attachment.PlayerQuests.TransformationOrigin;
import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Pure visibility rules implementing the "completed + 1" rule:
 * only completed quests and at most one next available step (or explicit choiceGroup alternatives) are visible.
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
        Set<Identifier> completed = state.getCompletedQuests();
        KarmaAlignment currentAlignment = state.getAlignment();
        boolean karmaPhaseCompleted = hasCompletedTerminalKarmaQuest(allQuests, completed);

        // 1. Add all completed quests in definition order
        for (QuestDefinition def : allQuests) {
            if (completed.contains(def.id())) {
                result.add(new VisibleQuest(def, QuestStatus.COMPLETED, def.targetCount()));
            }
        }

        // 2. Find the next available quest(s) whose prerequisites are met
        List<QuestDefinition> nextCandidates = new ArrayList<>();
        for (QuestDefinition def : allQuests) {
            if (completed.contains(def.id()) || isChoiceGroupSatisfied(def, allQuests, state)) {
                continue;
            }
            if (karmaPhaseCompleted && def.requiredAlignment().isPresent()) {
                // Once any terminal karma quest is completed, do not start another karma branch
                continue;
            }
            if (arePrerequisitesMet(def, allQuests, state)) {
                nextCandidates.add(def);
            }
        }

        if (nextCandidates.isEmpty()) {
            return result;
        }

        // 3. Enforce "history + one current step" (with explicit choiceGroup exception)
        if (!karmaPhaseCompleted) {
            boolean hasKarmaGated = nextCandidates.stream().anyMatch(q -> q.requiredAlignment().isPresent());
            if (hasKarmaGated) {
                KarmaAlignment targetBranch = state.getLockedBranch().orElse(currentAlignment);
                for (QuestDefinition candidate : nextCandidates) {
                    if (candidate.requiredAlignment().isPresent() && candidate.requiredAlignment().get() == targetBranch) {
                        boolean suspended = state.getLockedBranch().isPresent() && state.getLockedBranch().get() != currentAlignment;
                        QuestStatus status = suspended ? QuestStatus.SUSPENDED : QuestStatus.AVAILABLE;
                        result.add(new VisibleQuest(candidate, status, state.getProgress(candidate.id())));
                        return result;
                    }
                }
            }
        }

        // Non-karma step (or common endgame continuation): at most one step, or all alternatives of its choiceGroup
        for (QuestDefinition candidate : nextCandidates) {
            if (candidate.requiredAlignment().isEmpty()) {
                Optional<Identifier> group = candidate.choiceGroup();
                result.add(new VisibleQuest(candidate, QuestStatus.AVAILABLE, state.getProgress(candidate.id())));
                if (group.isPresent()) {
                    for (QuestDefinition sibling : nextCandidates) {
                        if (!sibling.id().equals(candidate.id())
                                && sibling.requiredAlignment().isEmpty()
                                && sibling.choiceGroup().equals(group)) {
                            result.add(new VisibleQuest(sibling, QuestStatus.AVAILABLE, state.getProgress(sibling.id())));
                        }
                    }
                }
                break;
            }
        }

        return result;
    }

    public static boolean hasCompletedTerminalKarmaQuest(List<QuestDefinition> allQuests, Set<Identifier> completed) {
        for (QuestDefinition def : allQuests) {
            if (def.requiredAlignment().isPresent()
                    && completed.contains(def.id())
                    && isTerminalKarmaQuest(def, allQuests)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isTerminalKarmaQuest(QuestDefinition karmaQuest, List<QuestDefinition> allQuests) {
        for (QuestDefinition other : allQuests) {
            if (other.requiredAlignment().isEmpty() && other.prerequisites().contains(karmaQuest.id())) {
                return true;
            }
        }
        return false;
    }

    public static boolean arePrerequisitesMet(QuestDefinition def, Set<Identifier> completed) {
        if (def.prerequisites().isEmpty()) {
            return true;
        }
        if (def.prerequisiteMode() == QuestDefinition.PrerequisiteMode.ANY) {
            for (Identifier prereq : def.prerequisites()) {
                if (completed.contains(prereq)) {
                    return true;
                }
            }
            return false;
        }
        return completed.containsAll(def.prerequisites());
    }

    public static boolean arePrerequisitesMet(
            QuestDefinition def,
            List<QuestDefinition> allQuests,
            PlayerQuests state
    ) {
        Set<Identifier> completed = state.getCompletedQuests();
        if (arePrerequisitesMet(def, completed)) {
            return true;
        }
        if (state.getFirstTransformationOrigin().map(TransformationOrigin.LEGACY_RECOVERY::equals).orElse(false)
                && def.prerequisiteMode() == QuestDefinition.PrerequisiteMode.ANY
                && !def.prerequisites().isEmpty()) {
            boolean allInTransformationOriginGroup = true;
            boolean prereqsOfGroupMet = false;
            for (Identifier prereqId : def.prerequisites()) {
                QuestDefinition prereqDef = findQuest(allQuests, prereqId);
                if (prereqDef == null || !prereqDef.choiceGroup().map(NocturnaConstants.CHOICE_TRANSFORMATION_ORIGIN::equals).orElse(false)) {
                    allInTransformationOriginGroup = false;
                    break;
                }
                if (arePrerequisitesMet(prereqDef, completed)) {
                    prereqsOfGroupMet = true;
                }
            }
            return allInTransformationOriginGroup && prereqsOfGroupMet;
        }
        return false;
    }

    public static boolean isChoiceGroupSatisfied(
            QuestDefinition def,
            List<QuestDefinition> allQuests,
            Set<Identifier> completed
    ) {
        if (def.choiceGroup().isEmpty()) {
            return false;
        }
        Identifier group = def.choiceGroup().get();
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

    public static boolean isChoiceGroupSatisfied(
            QuestDefinition def,
            List<QuestDefinition> allQuests,
            PlayerQuests state
    ) {
        if (isChoiceGroupSatisfied(def, allQuests, state.getCompletedQuests())) {
            return true;
        }
        return state.getFirstTransformationOrigin().map(TransformationOrigin.LEGACY_RECOVERY::equals).orElse(false)
                && def.choiceGroup().map(NocturnaConstants.CHOICE_TRANSFORMATION_ORIGIN::equals).orElse(false);
    }

    private static QuestDefinition findQuest(List<QuestDefinition> allQuests, Identifier questId) {
        for (QuestDefinition def : allQuests) {
            if (def.id().equals(questId)) {
                return def;
            }
        }
        return null;
    }
}
