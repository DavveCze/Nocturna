package cz.wolfyr.nocturna.core.codex;

import net.minecraft.resources.Identifier;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Registry of codex pages per archetype, keeping core decoupled from archetype content.
 */
public final class CodexPageRegistry {

    private static final Map<Identifier, List<CodexPageDefinition>> ARCHETYPE_PAGES = new ConcurrentHashMap<>();

    private CodexPageRegistry() {}

    public static void registerArchetypePages(Identifier archetypeId, List<CodexPageDefinition> pages) {
        ARCHETYPE_PAGES.put(archetypeId, List.copyOf(pages));
    }

    public static List<CodexPageDefinition> getPagesForArchetype(Identifier archetypeId) {
        return ARCHETYPE_PAGES.getOrDefault(archetypeId, List.of());
    }
}
