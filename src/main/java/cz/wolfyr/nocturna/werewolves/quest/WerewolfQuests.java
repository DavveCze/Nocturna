package cz.wolfyr.nocturna.werewolves.quest;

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
 * Complete Werewolf storyline quest definitions.
 */
public final class WerewolfQuests {

    public static final Identifier CRAFTED_CODEX = id("crafted_codex");
    public static final Identifier BITE_TRANSFORM = id("bite_transform");
    public static final Identifier VOLUNTARY_TRANSFORM = id("voluntary_transform");
    public static final Identifier NEXT_FULLMOON = id("next_fullmoon");
    public static final Identifier FIND_VILLAGE_WEREWOLF = id("find_village_werewolf");
    public static final Identifier SATURE_YOUR_HUNGER = id("sature_your_hunger");

    // Good branch
    public static final Identifier IM_NOT_A_KILLER = id("im_not_a_killer");
    public static final Identifier I_NEED_MORE_FOOD = id("i_need_more_food");
    public static final Identifier THERE_IS_NO_SAFE_PLACE = id("there_is_no_safe_place");

    // Neutral branch
    public static final Identifier WHAT_HAVE_I_DONE = id("what_have_i_done");
    public static final Identifier LEARN_TO_CONTROL = id("learn_to_control");
    public static final Identifier HOW_MUCH_MORE_I_CAN_DO = id("how_much_more_i_can_do");

    // Evil branch
    public static final Identifier PURE_CARNAGE = id("pure_carnage");
    public static final Identifier UNLEASH_THE_BEAST = id("unleash_the_beast");
    public static final Identifier HARBINGER_OF_THE_DEATH = id("harbinger_of_the_death");

    // Common endgame & future Hunter hooks
    public static final Identifier I_NEED_TO_MAKE_AN_ARMY = id("i_need_to_make_an_army");
    public static final Identifier IVE_GAINED_MORE_POWER = id("ive_gained_more_power");
    public static final Identifier WHO_ARE_THEY = id("who_are_they");
    public static final Identifier FIND_AND_KILL = id("find_and_kill");
    public static final Identifier WAR_IS_NEAR = id("war_is_near");

    private static final Identifier CHOICE_TRANSFORMATION_ORIGIN = NocturnaConstants.CHOICE_TRANSFORMATION_ORIGIN;

    public static final List<QuestDefinition> ALL = List.of(
            becomingQuest(CRAFTED_CODEX, Set.of(), PrerequisiteMode.ALL, 1, 25, 1, Optional.empty()),
            becomingQuest(BITE_TRANSFORM, Set.of(CRAFTED_CODEX), PrerequisiteMode.ALL, 1, 50, 1, Optional.of(CHOICE_TRANSFORMATION_ORIGIN)),
            becomingQuest(VOLUNTARY_TRANSFORM, Set.of(CRAFTED_CODEX), PrerequisiteMode.ALL, 1, 50, 1, Optional.of(CHOICE_TRANSFORMATION_ORIGIN)),
            quest(NEXT_FULLMOON, Set.of(BITE_TRANSFORM, VOLUNTARY_TRANSFORM), PrerequisiteMode.ANY, Optional.empty(), 1, 75, 1, List.of()),
            quest(FIND_VILLAGE_WEREWOLF, Set.of(NEXT_FULLMOON), PrerequisiteMode.ALL, Optional.empty(), 1, 100, 1, List.of()),
            quest(SATURE_YOUR_HUNGER, Set.of(FIND_VILLAGE_WEREWOLF), PrerequisiteMode.ALL, Optional.empty(), 1, 100, 1, List.of()),

            // Good branch
            quest(IM_NOT_A_KILLER, Set.of(SATURE_YOUR_HUNGER), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.GOOD), 10, 150, 1, List.of()),
            quest(I_NEED_MORE_FOOD, Set.of(IM_NOT_A_KILLER), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.GOOD), 4, 150, 1, List.of()),
            quest(THERE_IS_NO_SAFE_PLACE, Set.of(I_NEED_MORE_FOOD), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.GOOD), 1, 200, 1,
                    List.of(QuestService.PASSIVE_BEASTLESS, QuestService.PASSIVE_CAMOUFLAGE)),

            // Neutral branch
            quest(WHAT_HAVE_I_DONE, Set.of(SATURE_YOUR_HUNGER), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.NEUTRAL), 1, 120, 1, List.of()),
            quest(LEARN_TO_CONTROL, Set.of(WHAT_HAVE_I_DONE), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.NEUTRAL), 1, 150, 1, List.of()),
            quest(HOW_MUCH_MORE_I_CAN_DO, Set.of(LEARN_TO_CONTROL), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.NEUTRAL), 50, 200, 1, List.of()),

            // Evil branch
            quest(PURE_CARNAGE, Set.of(SATURE_YOUR_HUNGER), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.EVIL), 10, 150, 1, List.of()),
            quest(UNLEASH_THE_BEAST, Set.of(PURE_CARNAGE), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.EVIL), 1, 150, 1, List.of()),
            quest(HARBINGER_OF_THE_DEATH, Set.of(UNLEASH_THE_BEAST), PrerequisiteMode.ALL, Optional.of(KarmaAlignment.EVIL), 5, 200, 1,
                    List.of(QuestService.PASSIVE_CARNAGE, QuestService.PASSIVE_BLOODPACT)),

            // Common endgame + Hunter hooks
            quest(I_NEED_TO_MAKE_AN_ARMY, Set.of(THERE_IS_NO_SAFE_PLACE, HOW_MUCH_MORE_I_CAN_DO, HARBINGER_OF_THE_DEATH), PrerequisiteMode.ANY, Optional.empty(), 10, 300, 2, List.of()),
            quest(IVE_GAINED_MORE_POWER, Set.of(I_NEED_TO_MAKE_AN_ARMY), PrerequisiteMode.ALL, Optional.empty(), 5, 200, 1, List.of()),
            quest(WHO_ARE_THEY, Set.of(IVE_GAINED_MORE_POWER), PrerequisiteMode.ALL, Optional.empty(), 1, 200, 1, List.of()),
            quest(FIND_AND_KILL, Set.of(WHO_ARE_THEY), PrerequisiteMode.ALL, Optional.empty(), 1, 250, 1, List.of()),
            quest(WAR_IS_NEAR, Set.of(FIND_AND_KILL), PrerequisiteMode.ALL, Optional.empty(), 3, 400, 2, List.of())
    );

    private WerewolfQuests() {}

    public static void register() {
        QuestService.registerArchetypeQuests(NocturnaConstants.ARCHETYPE_WEREWOLF, ALL);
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
                NocturnaConstants.ARCHETYPE_WEREWOLF,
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
            Optional<KarmaAlignment> alignment,
            int targetCount,
            int xpReward,
            int spReward,
            List<Identifier> hiddenPassives
    ) {
        return new QuestDefinition(
                id,
                NocturnaConstants.ARCHETYPE_WEREWOLF,
                prerequisites,
                mode,
                alignment,
                targetCount,
                xpReward,
                spReward,
                hiddenPassives,
                false,
                Optional.empty()
        );
    }
}
