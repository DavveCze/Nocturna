package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Skeleton skill tree definition for the Hunter archetype.
 * Phase 22B.1 registers an empty {@link ArchetypeSkillTree} without abilities.
 */
public final class HunterSkills {

    private static final ArchetypeSkillTree TREE = ArchetypeSkillTree.builder(NocturnaConstants.ARCHETYPE_HUNTER)
            .innateCoreSkills(List.of())
            .cyclableActiveAbilities(List.of())
            .mutuallyExclusiveGroupSets(Collections.emptySet())
            .passiveModifierHandler(player -> { })
            .clearModifiersHandler(SkillService::clearHunterPassiveModifiers)
            .passiveTickHandler(player -> { })
            .build();

    private static volatile boolean registered = false;

    /**
     * Registers the hunter skill tree with {@link SkillRegistry} (idempotent).
     */
    public static void register() {
        if (!registered) {
            SkillRegistry.register(TREE);
            registered = true;
        }
    }

    public static ArchetypeSkillTree getTree() {
        return TREE;
    }

    public static Optional<AbilityDefinition> get(Identifier id) {
        return TREE.getSkill(id);
    }

    public static Collection<AbilityDefinition> getAll() {
        return TREE.getAllSkills();
    }

    public static List<Identifier> getInnateCoreSkills() {
        return TREE.getInnateCoreSkills();
    }

    private HunterSkills() {}
}
