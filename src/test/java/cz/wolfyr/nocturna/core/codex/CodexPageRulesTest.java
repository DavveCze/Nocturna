package cz.wolfyr.nocturna.core.codex;

import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.werewolves.codex.WerewolfCodexPages;
import cz.wolfyr.nocturna.werewolves.quest.WerewolfQuests;
import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CodexPageRulesTest {

    @Test
    void newPlayerOnlySeesAlwaysUnlockedIntroPage() {
        List<CodexPageDefinition> unlocked = CodexPageRules.getUnlockedPages(
                WerewolfCodexPages.ALL,
                Set.of(),
                KarmaAlignment.NEUTRAL
        );

        assertEquals(1, unlocked.size());
        assertEquals(WerewolfCodexPages.INTRO_CURSE, unlocked.get(0).id());
    }

    @Test
    void completingQuestsUnlocksPagesInFixedOrderWithoutSpoilers() {
        Set<Identifier> completed = Set.of(
                WerewolfQuests.NEXT_FULLMOON,
                WerewolfQuests.SATURE_YOUR_HUNGER
        );

        List<CodexPageDefinition> unlocked = CodexPageRules.getUnlockedPages(
                WerewolfCodexPages.ALL,
                completed,
                KarmaAlignment.NEUTRAL
        );

        assertEquals(List.of(
                WerewolfCodexPages.INTRO_CURSE,
                WerewolfCodexPages.FULLMOON_AND_FORMS,
                WerewolfCodexPages.KARMA_BALANCE
        ), unlocked.stream().map(CodexPageDefinition::id).toList());
    }

    @Test
    void alignmentFilterRestrictsPageToMatchingKarma() {
        CodexPageDefinition goodOnlyPage = new CodexPageDefinition(
                Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "good_only"),
                NocturnaConstants.ARCHETYPE_WEREWOLF,
                "title",
                "body",
                Set.of(),
                Optional.of(KarmaAlignment.GOOD)
        );

        assertTrue(CodexPageRules.getUnlockedPages(List.of(goodOnlyPage), Set.of(), KarmaAlignment.NEUTRAL).isEmpty());
        assertTrue(CodexPageRules.getUnlockedPages(List.of(goodOnlyPage), Set.of(), KarmaAlignment.EVIL).isEmpty());
        assertEquals(1, CodexPageRules.getUnlockedPages(List.of(goodOnlyPage), Set.of(), KarmaAlignment.GOOD).size());
    }

    @Test
    void getNewlyUnlockedPagesDetectsOnlyNewlyEarnedEntries() {
        Set<Identifier> before = Set.of(WerewolfQuests.NEXT_FULLMOON);
        Set<Identifier> after = Set.of(WerewolfQuests.NEXT_FULLMOON, WerewolfQuests.FIND_VILLAGE_WEREWOLF);

        List<CodexPageDefinition> newlyUnlocked = CodexPageRules.getNewlyUnlockedPages(
                WerewolfCodexPages.ALL,
                before,
                after,
                KarmaAlignment.NEUTRAL
        );

        assertEquals(1, newlyUnlocked.size());
        assertEquals(WerewolfCodexPages.LOST_VILLAGE_PAGE, newlyUnlocked.get(0).id());
    }

    @Test
    void previouslyUnlockedPageStaysUnlockedAfterKarmaChanges() {
        CodexPageDefinition goodOnlyPage = new CodexPageDefinition(
                Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "good_only_lore"),
                NocturnaConstants.ARCHETYPE_WEREWOLF,
                "title",
                "body",
                Set.of(),
                Optional.of(KarmaAlignment.GOOD)
        );

        List<CodexPageDefinition> unlockedAtEvil = CodexPageRules.getUnlockedPages(
                List.of(goodOnlyPage),
                Set.of(),
                KarmaAlignment.EVIL,
                Set.of(goodOnlyPage.id())
        );

        assertEquals(1, unlockedAtEvil.size());
        assertEquals(goodOnlyPage.id(), unlockedAtEvil.get(0).id());
    }
}
