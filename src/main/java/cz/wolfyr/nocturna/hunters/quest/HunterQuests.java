package cz.wolfyr.nocturna.hunters.quest;

import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import cz.wolfyr.nocturna.core.quest.QuestDefinition;
import cz.wolfyr.nocturna.core.quest.QuestDefinition.PrerequisiteMode;
import cz.wolfyr.nocturna.core.quest.QuestService;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Hunter storyline quest definitions (Becoming + Core).
 */
public final class HunterQuests {

    // Becoming
    public static final Identifier CALL_OF_THE_ORDER = id("call_of_the_order");
    public static final Identifier HUNTERS_OATH = id("hunters_oath");

    // Core
    public static final Identifier SILVER_AND_STEEL = id("silver_and_steel");
    public static final Identifier VILLAGE_WATCH = id("village_watch");
    public static final Identifier FIRST_CONTRACT = id("first_contract");

    public static final List<QuestDefinition> ALL = List.of(
            becomingQuest(CALL_OF_THE_ORDER, Set.of(), PrerequisiteMode.ALL, 1, 25, 1, Optional.empty()),
            becomingQuest(HUNTERS_OATH, Set.of(CALL_OF_THE_ORDER), PrerequisiteMode.ALL, 1, 50, 1, Optional.empty()),
            quest(SILVER_AND_STEEL, Set.of(HUNTERS_OATH), PrerequisiteMode.ALL, Optional.empty(), 1, 75, 1, List.of()),
            quest(VILLAGE_WATCH, Set.of(SILVER_AND_STEEL), PrerequisiteMode.ALL, Optional.empty(), 5, 100, 1, List.of()),
            quest(FIRST_CONTRACT, Set.of(VILLAGE_WATCH), PrerequisiteMode.ALL, Optional.empty(), 1, 100, 1, List.of())
    );

    private HunterQuests() {}

    public static void register() {
        QuestService.registerArchetypeQuests(NocturnaConstants.ARCHETYPE_HUNTER, ALL);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, path);
    }

    private static QuestDefinition becomingQuest(
            Identifier id,
            Set<Identifier> prerequisites,
            PrerequisiteMode mode,
            int targetCount,
            int xpReward,
            int spReward,
            Optional<Identifier> choiceGroup
    ) {
        return new QuestDefinition(
                id,
                NocturnaConstants.ARCHETYPE_HUNTER,
                prerequisites,
                mode,
                Optional.empty(),
                targetCount,
                xpReward,
                spReward,
                List.of(),
                true,
                choiceGroup
        );
    }

    private static QuestDefinition quest(
            Identifier id,
            Set<Identifier> prerequisites,
            PrerequisiteMode mode,
            Optional<KarmaAlignment> requiredAlignment,
            int targetCount,
            int xpReward,
            int spReward,
            List<Identifier> unlockedPassives
    ) {
        return new QuestDefinition(
                id,
                NocturnaConstants.ARCHETYPE_HUNTER,
                prerequisites,
                mode,
                requiredAlignment,
                targetCount,
                xpReward,
                spReward,
                unlockedPassives,
                false,
                Optional.empty()
        );
    }
}
