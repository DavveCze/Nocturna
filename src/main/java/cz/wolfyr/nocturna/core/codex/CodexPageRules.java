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
        List<CodexPageDefinition> unlocked = new ArrayList<>();
        for (CodexPageDefinition page : allPages) {
            if (isUnlocked(page, completedQuests, alignment)) {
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
        List<CodexPageDefinition> newlyUnlocked = new ArrayList<>();
        for (CodexPageDefinition page : allPages) {
            if (!isUnlocked(page, previousCompletedQuests, alignment)
                    && isUnlocked(page, currentCompletedQuests, alignment)) {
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
