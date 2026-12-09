package cz.wolfyr.nocturna.hunters.codex;

import cz.wolfyr.nocturna.core.codex.CodexPageDefinition;
import cz.wolfyr.nocturna.core.codex.CodexPageRegistry;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.hunters.quest.HunterQuests;
import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Unlockable lore and guide pages for the Hunter archetype in the Codex.
 */
public final class HunterCodexPages {

    public static final Identifier HUNTER_ORDER = id("hunter_order");
    public static final Identifier HUNTER_BECOMING = id("hunter_becoming");
    public static final Identifier HUNTER_WEAPONS_COATINGS = id("hunter_weapons_coatings");
    public static final Identifier HUNTER_SKILL_BRANCHES = id("hunter_skill_branches");

    public static final List<CodexPageDefinition> ALL = List.of(
            page(HUNTER_ORDER, "hunter_order", Set.of()),
            page(HUNTER_BECOMING, "hunter_becoming", Set.of(HunterQuests.HUNTERS_OATH)),
            page(HUNTER_WEAPONS_COATINGS, "hunter_weapons_coatings", Set.of(HunterQuests.SILVER_AND_STEEL)),
            page(HUNTER_SKILL_BRANCHES, "hunter_skill_branches", Set.of(HunterQuests.FIRST_CONTRACT))
    );

    private HunterCodexPages() {}

    public static void register() {
        CodexPageRegistry.registerArchetypePages(NocturnaConstants.ARCHETYPE_HUNTER, ALL);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, path);
    }

    private static CodexPageDefinition page(Identifier id, String key, Set<Identifier> requiredAnyQuest) {
        return new CodexPageDefinition(
                id,
                NocturnaConstants.ARCHETYPE_HUNTER,
                "codex.nocturna.page." + key + ".title",
                "codex.nocturna.page." + key + ".body",
                requiredAnyQuest,
                Optional.empty()
        );
    }
}
