package cz.wolfyr.nocturna.core.codex;

import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Pure, deterministic rules for unlocking codex pages based on completed quests and karma alignment.
 */
public final class CodexPageRules {

    private CodexPageRules() {}

    /**
     * Returns all unlocked pages from {@code allPages} in their original order.
     * Locked pages are omitted to avoid spoiling future content.
     */
    public static List<CodexPageDefinition> getUnlockedPages(
            List<CodexPageDefinition> allPages,
            Set<Identifier> completedQuests,
            KarmaAlignment alignment
    ) {
        return getUnlockedPages(allPages, completedQuests, alignment, Set.of());
    }

    /**
     * Returns all unlocked pages from {@code allPages} in their original order,
     * preserving any pages that were previously unlocked even if karma later changed.
     * Locked pages are omitted to avoid spoiling future content.
     */
    public static List<CodexPageDefinition> getUnlockedPages(
            List<CodexPageDefinition> allPages,
            Set<Identifier> completedQuests,
            KarmaAlignment alignment,
            Set<Identifier> previouslyUnlockedPages
    ) {
        List<CodexPageDefinition> unlocked = new ArrayList<>();
        for (CodexPageDefinition page : allPages) {
            if (isUnlocked(page, completedQuests, alignment, previouslyUnlockedPages)) {
                unlocked.add(page);
            }
        }
        return List.copyOf(unlocked);
    }

    /**
     * Returns pages that became newly unlocked after transitioning from {@code previousCompletedQuests}
     * to {@code currentCompletedQuests}.
     */
    public static List<CodexPageDefinition> getNewlyUnlockedPages(
            List<CodexPageDefinition> allPages,
            Set<Identifier> previousCompletedQuests,
            Set<Identifier> currentCompletedQuests,
            KarmaAlignment alignment
    ) {
        return getNewlyUnlockedPages(allPages, previousCompletedQuests, currentCompletedQuests, alignment, Set.of());
    }

    /**
     * Returns pages that became newly unlocked after transitioning from {@code previousCompletedQuests}
     * to {@code currentCompletedQuests}, excluding pages already in {@code previouslyUnlockedPages}.
     */
    public static List<CodexPageDefinition> getNewlyUnlockedPages(
            List<CodexPageDefinition> allPages,
            Set<Identifier> previousCompletedQuests,
            Set<Identifier> currentCompletedQuests,
            KarmaAlignment alignment,
            Set<Identifier> previouslyUnlockedPages
    ) {
        List<CodexPageDefinition> newlyUnlocked = new ArrayList<>();
        for (CodexPageDefinition page : allPages) {
            if (!isUnlocked(page, previousCompletedQuests, alignment, previouslyUnlockedPages)
                    && isUnlocked(page, currentCompletedQuests, alignment, previouslyUnlockedPages)) {
                newlyUnlocked.add(page);
            }
        }
        return List.copyOf(newlyUnlocked);
    }

    public static boolean isUnlocked(
            CodexPageDefinition page,
            Set<Identifier> completedQuests,
            KarmaAlignment alignment
    ) {
        return isUnlocked(page, completedQuests, alignment, Set.of());
    }

    public static boolean isUnlocked(
            CodexPageDefinition page,
            Set<Identifier> completedQuests,
            KarmaAlignment alignment,
            Set<Identifier> previouslyUnlockedPages
    ) {
        if (previouslyUnlockedPages.contains(page.id())) {
            return true;
        }
        if (page.requiredAlignment().isPresent() && page.requiredAlignment().get() != alignment) {
            return false;
        }
        if (page.requiredAnyQuest().isEmpty()) {
            return true;
        }
        for (Identifier questId : page.requiredAnyQuest()) {
            if (completedQuests.contains(questId)) {
                return true;
            }
        }
        return false;
    }
}
