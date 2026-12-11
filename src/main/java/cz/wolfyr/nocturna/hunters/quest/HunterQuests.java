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

    // Karma Branch: Protector (GOOD)
    public static final Identifier SHIELD_OF_THE_VILLAGE = id("shield_of_the_village");
    public static final Identifier FIELD_MEDIC = id("field_medic");
    public static final Identifier SWORN_GUARDIAN = id("sworn_guardian");

    // Karma Branch: Mercenary (NEUTRAL)
    public static final Identifier COIN_AND_STEEL = id("coin_and_steel");
    public static final Identifier TOOLS_OF_THE_TRADE = id("tools_of_the_trade");
    public static final Identifier SEASONED_BLADE = id("seasoned_blade");

    // Karma Branch: Inquisitor (EVIL)
    public static final Identifier NO_MERCY = id("no_mercy");
    public static final Identifier SILVER_PURGE = id("silver_purge");
    public static final Identifier BANE_OF_THE_NIGHT = id("bane_of_the_night");

    // Endgame (ANY Karma capstone)
    public static final Identifier HEAVY_ARMAMENT = id("heavy_armament");
    public static final Identifier SHADOW_STALKER = id("shadow_stalker");
    public static final Identifier ELITE_CONTRACT = id("elite_contract");
    public static final Identifier MASTER_OF_THE_ORDER = id("master_of_the_order");
    public static final Identifier BULWARK_AGAINST_THE_NIGHT = id("bulwark_against_the_night");

    public static final List<QuestDefinition> ALL = List.of(
            becomingQuest(CALL_OF_THE_ORDER, Set.of(), PrerequisiteMode.ALL, 1, 25, 1, Optional.empty()),
            becomingQuest(HUNTERS_OATH, Set.of(CALL_OF_THE_ORDER), PrerequisiteMode.ALL, 1, 50, 1, Optional.empty()),
            quest(SILVER_AND_STEEL, Set.of(HUNTERS_OATH), PrerequisiteMode.ALL, Optional.empty(), 3, 75, 1, List.of()),
            quest(VILLAGE_WATCH, Set.of(SILVER_AND_STEEL), PrerequisiteMode.ALL, Optional.empty(), 8, 100, 1, List.of()),
            quest(FIRST_CONTRACT, Set.of(VILLAGE_WATCH), PrerequisiteMode.ALL, Optional.empty(), 1, 100, 1, List.of()),

            // Protector (GOOD)
            quest(SHIELD_OF_THE_VILLAGE, Set.of(FIRST_CONTRACT), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.GOOD), 6, 150, 1, List.of()),
            quest(FIELD_MEDIC, Set.of(SHIELD_OF_THE_VILLAGE), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.GOOD), 4, 150, 1, List.of()),
            quest(SWORN_GUARDIAN, Set.of(FIELD_MEDIC), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.GOOD), 1, 200, 1, List.of()),

            // Mercenary (NEUTRAL)
            quest(COIN_AND_STEEL, Set.of(FIRST_CONTRACT), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.NEUTRAL), 5, 120, 1, List.of()),
            quest(TOOLS_OF_THE_TRADE, Set.of(COIN_AND_STEEL), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.NEUTRAL), 5, 150, 1, List.of()),
            quest(SEASONED_BLADE, Set.of(TOOLS_OF_THE_TRADE), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.NEUTRAL), 6, 200, 1, List.of()),

            // Inquisitor (EVIL)
            quest(NO_MERCY, Set.of(FIRST_CONTRACT), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.EVIL), 6, 150, 1, List.of()),
            quest(SILVER_PURGE, Set.of(NO_MERCY), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.EVIL), 6, 150, 1, List.of()),
            quest(BANE_OF_THE_NIGHT, Set.of(SILVER_PURGE), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.EVIL), 1, 200, 1, List.of()),

            // Endgame
            quest(HEAVY_ARMAMENT, Set.of(SWORN_GUARDIAN, SEASONED_BLADE, BANE_OF_THE_NIGHT), PrerequisiteMode.ANY, Optional.empty(), 3, 200, 1, List.of()),
            quest(SHADOW_STALKER, Set.of(HEAVY_ARMAMENT), PrerequisiteMode.ALL, Optional.empty(), 10, 200, 1, List.of()),
            quest(ELITE_CONTRACT, Set.of(SHADOW_STALKER), PrerequisiteMode.ALL, Optional.empty(), 1, 250, 1, List.of()),
            quest(MASTER_OF_THE_ORDER, Set.of(ELITE_CONTRACT), PrerequisiteMode.ALL, Optional.empty(), 8, 300, 2, List.of()),
            quest(BULWARK_AGAINST_THE_NIGHT, Set.of(MASTER_OF_THE_ORDER), PrerequisiteMode.ALL, Optional.empty(), 1, 400, 2, List.of())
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
