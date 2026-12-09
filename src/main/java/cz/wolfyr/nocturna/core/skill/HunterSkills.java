package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Skill tree definition for the Hunter archetype.
 * Phase 22B.3 registers the 6 core Tier 1-2 abilities across Attack, Defense, and Support.
 */
public final class HunterSkills {

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter/" + path);
    }

    // --- Attack Branch (Tier 1-2) ---
    public static final Identifier WEAPON_COATINGS = id("weapon_coatings");
    public static final Identifier HUNTER_ARMS = id("hunter_arms");

    // --- Defense Branch (Tier 1-2) ---
    public static final Identifier CONDITIONING = id("conditioning");
    public static final Identifier POISON_TOLERANCE = id("poison_tolerance");

    // --- Support Branch (Tier 1-2) ---
    public static final Identifier FIELD_PREPARATION = id("field_preparation");
    public static final Identifier EFFICIENT_SUPPLIES = id("efficient_supplies");

    private static final Map<Identifier, AbilityDefinition> SKILLS = new LinkedHashMap<>();

    private static void registerAbility(AbilityDefinition def) {
        SKILLS.put(def.id(), def);
    }

    static {
        // Attack (T1 = 1 SP, T2 = 2 SP)
        registerAbility(new AbilityDefinition(
                WEAPON_COATINGS, AbilityBranch.ATTACK, AbilityType.PASSIVE, 1, List.of(), 0, 1));
        registerAbility(new AbilityDefinition(
                HUNTER_ARMS, AbilityBranch.ATTACK, AbilityType.PASSIVE, 2, List.of(WEAPON_COATINGS), 0, 2));

        // Defense (T1 = 1 SP, T2 = 2 SP)
        registerAbility(new AbilityDefinition(
                CONDITIONING, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 1, List.of(), 1, 1));
        registerAbility(new AbilityDefinition(
                POISON_TOLERANCE, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 2, List.of(CONDITIONING), 1, 2));

        // Support (T1 = 1 SP, T2 = 2 SP)
        registerAbility(new AbilityDefinition(
                FIELD_PREPARATION, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 1, List.of(), 2, 1));
        registerAbility(new AbilityDefinition(
                EFFICIENT_SUPPLIES, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 2, List.of(FIELD_PREPARATION), 2, 2));
    }

    private static final ArchetypeSkillTree TREE = ArchetypeSkillTree.builder(NocturnaConstants.ARCHETYPE_HUNTER)
            .addSkills(SKILLS.values())
            .innateCoreSkills(List.of())
            .cyclableActiveAbilities(List.of())
            .mutuallyExclusiveGroupSets(Collections.emptySet())
            .passiveModifierHandler(SkillService::applyHunterPassiveModifiers)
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
