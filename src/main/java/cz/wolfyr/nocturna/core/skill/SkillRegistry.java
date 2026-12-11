package cz.wolfyr.nocturna.core.skill;

import net.minecraft.resources.Identifier;

import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Central registry of {@link ArchetypeSkillTree} definitions keyed by archetype ID.
 * Keeps {@link SkillService} and UI layers decoupled from individual archetype skill trees.
 */
public final class SkillRegistry {

    private static final Map<Identifier, ArchetypeSkillTree> TREES = new ConcurrentHashMap<>();
    private static final Map<Identifier, ArchetypeSkillTree> SKILL_INDEX = new ConcurrentHashMap<>();

    static {
        // Ensure built-in archetype trees are registered even in headless unit tests
        // that do not boot the full Nocturna mod entrypoint.
        WerewolfSkills.register();
        HunterSkills.register();
    }

    private SkillRegistry() {}

    public static void register(ArchetypeSkillTree tree) {
        Objects.requireNonNull(tree, "tree cannot be null");
        Identifier archetypeId = tree.getArchetypeId();

        for (AbilityDefinition def : tree.getAllSkills()) {
            ArchetypeSkillTree existing = SKILL_INDEX.get(def.id());
            if (existing != null && !archetypeId.equals(existing.getArchetypeId())) {
                throw new IllegalArgumentException(
                        "Duplicate ability ID across archetypes: " + def.id()
                                + " (existing: " + existing.getArchetypeId() + ", new: " + archetypeId + ")"
                );
            }
        }

        ArchetypeSkillTree previous = TREES.put(archetypeId, tree);
        if (previous != null) {
            for (AbilityDefinition oldDef : previous.getAllSkills()) {
                SKILL_INDEX.remove(oldDef.id(), previous);
            }
        }
        for (AbilityDefinition def : tree.getAllSkills()) {
            SKILL_INDEX.put(def.id(), tree);
        }
    }

    public static Optional<ArchetypeSkillTree> getTree(Identifier archetypeId) {
        if (archetypeId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(TREES.get(archetypeId));
    }

    public static boolean isRegistered(Identifier archetypeId) {
        return archetypeId != null && TREES.containsKey(archetypeId);
    }

    public static Optional<AbilityDefinition> getSkill(Identifier archetypeId, Identifier abilityId) {
        if (archetypeId == null || abilityId == null) {
            return Optional.empty();
        }
        ArchetypeSkillTree tree = TREES.get(archetypeId);
        return tree != null ? tree.getSkill(abilityId) : Optional.empty();
    }

    public static Optional<AbilityDefinition> getSkill(Identifier abilityId) {
        if (abilityId == null) {
            return Optional.empty();
        }
        ArchetypeSkillTree tree = SKILL_INDEX.get(abilityId);
        return tree != null ? tree.getSkill(abilityId) : Optional.empty();
    }

    public static Optional<ArchetypeSkillTree> findTreeForSkill(Identifier abilityId) {
        if (abilityId == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(SKILL_INDEX.get(abilityId));
    }

    public static Collection<ArchetypeSkillTree> getAllTrees() {
        return Collections.unmodifiableCollection(TREES.values());
    }
}
