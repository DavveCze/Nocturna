package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;

import java.util.*;

/**
 * Immutable shared registry of all 28 werewolf abilities, their branches, costs,
 * exclusive groups, and parent requirements.
 */
public final class WerewolfSkills {
    private static final String MODID = NocturnaConstants.MODID;

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, "werewolf/" + path);
    }

    // --- Core / Innate (3 skills, Cost 0) ---
    public static final Identifier WOLF_FORM = id("wolf_form");
    public static final Identifier REGENERATION = id("regeneration");
    public static final Identifier POISON_REDUCTION_1 = id("poison_reduction_1");

    // --- Attack Branch (8 skills) ---
    public static final Identifier STRENGTH_1 = id("strength_1");
    public static final Identifier DIRE_FORM = id("dire_form");
    public static final Identifier STRENGTH_2 = id("strength_2");
    // attack_split Line A
    public static final Identifier STRENGTH_3 = id("strength_3");
    public static final Identifier BLEEDING = id("bleeding");
    // attack_split Line B
    public static final Identifier RENDING_SLASHES = id("rending_slashes");
    public static final Identifier BLOODLUST = id("bloodlust");
    // Ultimate (ANY parent: bleeding or bloodlust)
    public static final Identifier BESTIAL_RAGE = id("bestial_rage");
    public static final Identifier BESTIAL_RAGE_TIMER = id("bestial_rage_timer");

    // --- Defense Branch (8 skills) ---
    public static final Identifier FASTER_REGENERATION = id("faster_regeneration");
    public static final Identifier SURVIVAL_INSTINCT = id("survival_instinct");
    public static final Identifier SURVIVAL_INSTINCT_TIMER = id("survival_instinct_timer");
    public static final Identifier SURVIVAL_INSTINCT_SPEED_TIMER = id("survival_instinct_speed_timer");
    public static final Identifier ARMOR_1 = id("armor_1");
    // defense_split Line A
    public static final Identifier ARMOR_2 = id("armor_2");
    public static final Identifier ARMOR_3 = id("armor_3");
    // defense_split Line B
    public static final Identifier POISON_REDUCTION_2 = id("poison_reduction_2");
    public static final Identifier WITHER_REDUCTION = id("wither_reduction");
    // Ultimate (ANY parent: armor_3 or wither_reduction)
    public static final Identifier HYPER_ARMOR = id("hyper_armor");
    public static final Identifier HYPER_ARMOR_TIMER = id("hyper_armor_timer");

    // --- Support Branch (12 skills) ---
    public static final Identifier NIGHT_PROWLER = id("night_prowler");
    public static final Identifier PACK_SPIRIT = id("pack_spirit");
    public static final Identifier UNPLEASANT_PRESENCE = id("unpleasant_presence");
    // support_split Line A
    public static final Identifier BORN_LEADER = id("born_leader");
    public static final Identifier WOLF_MASTER = id("wolf_master");
    public static final Identifier ALPHA_STRIKE = id("alpha_strike");
    // support_split Line B
    public static final Identifier BESTIAL_INSTINCTS = id("bestial_instincts");
    public static final Identifier BURY = id("bury");
    public static final Identifier TRACKING = id("tracking");
    // support_split Line C
    public static final Identifier HUMAN_METABOLISM = id("human_metabolism");
    public static final Identifier MOON_SERVANT = id("moon_servant");
    public static final Identifier VOLUNTARY_SHAPESHIFTER = id("voluntary_shapeshifter");

    // Exclusive group constants
    public static final List<Identifier> CYCLABLE_ACTIVE_ABILITIES = List.of(
            BESTIAL_RAGE,
            HYPER_ARMOR,
            ALPHA_STRIKE,
            BURY,
            TRACKING
    );

    public static final String GROUP_ATTACK_A = "attack_split_a";
    public static final String GROUP_ATTACK_B = "attack_split_b";

    public static final String GROUP_DEFENSE_A = "defense_split_a";
    public static final String GROUP_DEFENSE_B = "defense_split_b";

    public static final String GROUP_SUPPORT_A = "support_split_a";
    public static final String GROUP_SUPPORT_B = "support_split_b";
    public static final String GROUP_SUPPORT_C = "support_split_c";

    private static final Map<Identifier, AbilityDefinition> SKILLS = new LinkedHashMap<>();

    private static void register(AbilityDefinition def) {
        SKILLS.put(def.id(), def);
    }

    static {
        // --- 1. Core Innate Abilities (Tier 0, Cost 0) ---
        register(new AbilityDefinition(WOLF_FORM, AbilityBranch.CORE, AbilityType.ACTIVE, 0, List.of(), 0, 0));
        register(new AbilityDefinition(REGENERATION, AbilityBranch.CORE, AbilityType.PASSIVE, 0, List.of(), 1, 0));
        register(new AbilityDefinition(POISON_REDUCTION_1, AbilityBranch.CORE, AbilityType.PASSIVE, 0, List.of(), 2, 0));

        // --- 2. Attack Branch (8 abilities) ---
        // Tier 1 (Cost 1)
        register(new AbilityDefinition(STRENGTH_1, AbilityBranch.ATTACK, AbilityType.PASSIVE, 1, List.of(), 0, 1));
        // Tier 2 (Cost 2)
        register(new AbilityDefinition(DIRE_FORM, AbilityBranch.ATTACK, AbilityType.ACTIVE, 2, List.of(STRENGTH_1), 0, 2));
        // Tier 3 (Cost 2)
        register(new AbilityDefinition(STRENGTH_2, AbilityBranch.ATTACK, AbilityType.PASSIVE, 2, List.of(DIRE_FORM), 0, 3));
        // Tier 4 Split (Cost 3)
        register(new AbilityDefinition(STRENGTH_3, AbilityBranch.ATTACK, AbilityType.PASSIVE, 3, List.of(STRENGTH_2), -1, 4,
                Optional.of(GROUP_ATTACK_A), ParentRequirement.ALL));
        register(new AbilityDefinition(RENDING_SLASHES, AbilityBranch.ATTACK, AbilityType.PASSIVE, 3, List.of(STRENGTH_2), 1, 4,
                Optional.of(GROUP_ATTACK_B), ParentRequirement.ALL));
        // Tier 5 Split (Cost 3)
        register(new AbilityDefinition(BLEEDING, AbilityBranch.ATTACK, AbilityType.PASSIVE, 3, List.of(STRENGTH_3), -1, 5,
                Optional.of(GROUP_ATTACK_A), ParentRequirement.ALL));
        register(new AbilityDefinition(BLOODLUST, AbilityBranch.ATTACK, AbilityType.PASSIVE, 3, List.of(RENDING_SLASHES), 1, 5,
                Optional.of(GROUP_ATTACK_B), ParentRequirement.ALL));
        // Tier 6 Ultimate (Cost 5, ANY parent: BLEEDING or BLOODLUST)
        register(new AbilityDefinition(BESTIAL_RAGE, AbilityBranch.ATTACK, AbilityType.ACTIVE, 5, List.of(BLEEDING, BLOODLUST), 0, 6,
                Optional.empty(), ParentRequirement.ANY));

        // --- 3. Defense Branch (8 abilities) ---
        // Tier 1 (Cost 1)
        register(new AbilityDefinition(FASTER_REGENERATION, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 1, List.of(), 0, 1));
        // Tier 2 (Cost 2)
        register(new AbilityDefinition(SURVIVAL_INSTINCT, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 2, List.of(FASTER_REGENERATION), 0, 2));
        // Tier 3 (Cost 2)
        register(new AbilityDefinition(ARMOR_1, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 2, List.of(SURVIVAL_INSTINCT), 0, 3));
        // Tier 4 Split (Cost 3)
        register(new AbilityDefinition(ARMOR_2, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 3, List.of(ARMOR_1), -1, 4,
                Optional.of(GROUP_DEFENSE_A), ParentRequirement.ALL));
        register(new AbilityDefinition(POISON_REDUCTION_2, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 3, List.of(ARMOR_1), 1, 4,
                Optional.of(GROUP_DEFENSE_B), ParentRequirement.ALL));
        // Tier 5 Split (Cost 3)
        register(new AbilityDefinition(ARMOR_3, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 3, List.of(ARMOR_2), -1, 5,
                Optional.of(GROUP_DEFENSE_A), ParentRequirement.ALL));
        register(new AbilityDefinition(WITHER_REDUCTION, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 3, List.of(POISON_REDUCTION_2), 1, 5,
                Optional.of(GROUP_DEFENSE_B), ParentRequirement.ALL));
        // Tier 6 Ultimate (Cost 5, ANY parent: ARMOR_3 or WITHER_REDUCTION)
        register(new AbilityDefinition(HYPER_ARMOR, AbilityBranch.DEFENSE, AbilityType.ACTIVE, 5, List.of(ARMOR_3, WITHER_REDUCTION), 0, 6,
                Optional.empty(), ParentRequirement.ANY));

        // --- 4. Support Branch (12 abilities) ---
        // Tier 1 (Cost 1)
        register(new AbilityDefinition(NIGHT_PROWLER, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 1, List.of(), 0, 1));
        // Tier 2 (Cost 2)
        register(new AbilityDefinition(PACK_SPIRIT, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 2, List.of(NIGHT_PROWLER), 0, 2));
        // Tier 3 (Cost 2)
        register(new AbilityDefinition(UNPLEASANT_PRESENCE, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 2, List.of(PACK_SPIRIT), 0, 3));

        // Triple exclusive split (support_split): Line A (subcol -1), Line B (subcol 0), Line C (subcol 1)
        // Tier 4 (Cost 3)
        register(new AbilityDefinition(BORN_LEADER, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 3, List.of(UNPLEASANT_PRESENCE), -1, 4,
                Optional.of(GROUP_SUPPORT_A), ParentRequirement.ALL));
        register(new AbilityDefinition(BESTIAL_INSTINCTS, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 3, List.of(UNPLEASANT_PRESENCE), 0, 4,
                Optional.of(GROUP_SUPPORT_B), ParentRequirement.ALL));
        register(new AbilityDefinition(HUMAN_METABOLISM, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 3, List.of(UNPLEASANT_PRESENCE), 1, 4,
                Optional.of(GROUP_SUPPORT_C), ParentRequirement.ALL));

        // Tier 5 (Cost 3)
        register(new AbilityDefinition(WOLF_MASTER, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 3, List.of(BORN_LEADER), -1, 5,
                Optional.of(GROUP_SUPPORT_A), ParentRequirement.ALL));
        register(new AbilityDefinition(BURY, AbilityBranch.SUPPORT, AbilityType.ACTIVE, 3, List.of(BESTIAL_INSTINCTS), 0, 5,
                Optional.of(GROUP_SUPPORT_B), ParentRequirement.ALL));
        register(new AbilityDefinition(MOON_SERVANT, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 3, List.of(HUMAN_METABOLISM), 1, 5,
                Optional.of(GROUP_SUPPORT_C), ParentRequirement.ALL));

        // Tier 6 (Cost 5)
        register(new AbilityDefinition(ALPHA_STRIKE, AbilityBranch.SUPPORT, AbilityType.ACTIVE, 5, List.of(WOLF_MASTER), -1, 6,
                Optional.of(GROUP_SUPPORT_A), ParentRequirement.ALL));
        register(new AbilityDefinition(TRACKING, AbilityBranch.SUPPORT, AbilityType.ACTIVE, 5, List.of(BURY), 0, 6,
                Optional.of(GROUP_SUPPORT_B), ParentRequirement.ALL));
        register(new AbilityDefinition(VOLUNTARY_SHAPESHIFTER, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 5, List.of(MOON_SERVANT), 1, 6,
                Optional.of(GROUP_SUPPORT_C), ParentRequirement.ALL));
    }

    /**
     * Set of exclusive group names that are mutually exclusive with each other.
     */
    public static final Set<Set<String>> MUTUALLY_EXCLUSIVE_GROUP_SETS = Set.of(
            Set.of(GROUP_ATTACK_A, GROUP_ATTACK_B),
            Set.of(GROUP_DEFENSE_A, GROUP_DEFENSE_B),
            Set.of(GROUP_SUPPORT_A, GROUP_SUPPORT_B, GROUP_SUPPORT_C)
    );

    private static final ArchetypeSkillTree TREE = ArchetypeSkillTree.builder(NocturnaConstants.ARCHETYPE_WEREWOLF)
            .addSkills(SKILLS.values())
            .innateCoreSkills(List.of(WOLF_FORM, REGENERATION, POISON_REDUCTION_1))
            .cyclableActiveAbilities(CYCLABLE_ACTIVE_ABILITIES)
            .mutuallyExclusiveGroupSets(MUTUALLY_EXCLUSIVE_GROUP_SETS)
            .activeHandler(BESTIAL_RAGE, SkillService::applyBestialRage)
            .activeHandler(HYPER_ARMOR, SkillService::applyHyperArmor)
            .activeHandler(ALPHA_STRIKE, SkillService::applyAlphaStrike)
            .activeHandler(BURY, SkillService::applyBury)
            .activeHandler(TRACKING, SkillService::applyTracking)
            .passiveModifierHandler(SkillService::applyWerewolfPassiveModifiers)
            .clearModifiersHandler(SkillService::clearWerewolfPassiveModifiers)
            .passiveTickHandler(SkillService::tickWerewolfPassiveEffects)
            .build();

    private static volatile boolean registered = false;

    /**
     * Registers the werewolf skill tree with {@link SkillRegistry} (idempotent).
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

    /**
     * Checks whether two exclusive group identifiers are mutually exclusive.
     */
    public static boolean areGroupsConflicting(String group1, String group2) {
        return TREE.areGroupsConflicting(group1, group2);
    }

    public static Optional<AbilityDefinition> get(Identifier id) {
        return Optional.ofNullable(SKILLS.get(id));
    }

    public static Collection<AbilityDefinition> getAll() {
        return Collections.unmodifiableCollection(SKILLS.values());
    }

    public static List<AbilityDefinition> getByBranch(AbilityBranch branch) {
        return SKILLS.values().stream()
                .filter(a -> a.branch() == branch)
                .toList();
    }

    public static List<Identifier> getInnateCoreSkills() {
        return TREE.getInnateCoreSkills();
    }

    private WerewolfSkills() {}
}
