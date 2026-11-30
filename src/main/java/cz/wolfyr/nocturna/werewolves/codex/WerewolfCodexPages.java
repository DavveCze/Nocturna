package cz.wolfyr.nocturna.werewolves.codex;

import cz.wolfyr.nocturna.core.codex.CodexPageDefinition;
import cz.wolfyr.nocturna.core.codex.CodexPageRegistry;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.werewolves.quest.WerewolfQuests;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Unlockable lore and guide pages for the Codex Lycanis.
 */
public final class WerewolfCodexPages {

    public static final Identifier INTRO_CURSE = id("intro_curse");
    public static final Identifier FULLMOON_AND_FORMS = id("fullmoon_and_forms");
    public static final Identifier LOST_VILLAGE_PAGE = id("lost_village_page");
    public static final Identifier KARMA_BALANCE = id("karma_balance");
    public static final Identifier HIDDEN_PASSIVES = id("hidden_passives");
    public static final Identifier SILVER_AND_HUNTERS = id("silver_and_hunters");

    public static final List<CodexPageDefinition> ALL = List.of(
            page(INTRO_CURSE, "intro_curse", Set.of()),
            page(FULLMOON_AND_FORMS, "fullmoon_and_forms", Set.of(WerewolfQuests.NEXT_FULLMOON)),
            page(LOST_VILLAGE_PAGE, "lost_village_page", Set.of(WerewolfQuests.FIND_VILLAGE_WEREWOLF)),
            page(KARMA_BALANCE, "karma_balance", Set.of(WerewolfQuests.SATURE_YOUR_HUNGER)),
            page(HIDDEN_PASSIVES, "hidden_passives", Set.of(
                    WerewolfQuests.THERE_IS_NO_SAFE_PLACE,
                    WerewolfQuests.HARBINGER_OF_THE_DEATH
            )),
            page(SILVER_AND_HUNTERS, "silver_and_hunters", Set.of(
                    WerewolfQuests.THERE_IS_NO_SAFE_PLACE,
                    WerewolfQuests.IVE_GAINED_MORE_POWER,
                    WerewolfQuests.HARBINGER_OF_THE_DEATH
            ))
    );

    private WerewolfCodexPages() {}

    public static void register() {
        CodexPageRegistry.registerArchetypePages(NocturnaConstants.ARCHETYPE_WEREWOLF, ALL);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, path);
    }

    private static CodexPageDefinition page(Identifier id, String key, Set<Identifier> requiredAnyQuest) {
        return new CodexPageDefinition(
                id,
                NocturnaConstants.ARCHETYPE_WEREWOLF,
                "codex.nocturna.page." + key + ".title",
                "codex.nocturna.page." + key + ".body",
                requiredAnyQuest,
                Optional.empty()
        );
    }
}
