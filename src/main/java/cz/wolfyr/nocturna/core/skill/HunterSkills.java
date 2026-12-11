package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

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

    // --- Attack / Heavy Specialization (Tier 3-6) ---
    public static final String GROUP_ATTACK_HEAVY = "attack_heavy";
    public static final String GROUP_ATTACK_LIGHT = "attack_light";
    public static final String GROUP_ATTACK_MARKSMAN = "attack_marksman";

    public static final Identifier HEAVY_WEAPONS = id("heavy_weapons");
    public static final Identifier WEIGHTED_STRIKE = id("weighted_strike");
    public static final Identifier BOMBAHAWK = id("bombahawk");
    public static final Identifier BERSERK = id("berserk");
    /** Internal timer ID for Berserk active buff duration (not a purchasable skill). */
    public static final Identifier BERSERK_TIMER = id("berserk_timer");

    // --- Attack / Light Specialization (Tier 3-6) ---
    public static final Identifier LIGHT_WEAPONS = id("light_weapons");
    public static final Identifier BACKSTAB = id("backstab");
    public static final Identifier HUNTER_CLOAK = id("hunter_cloak");
    public static final Identifier DECOY = id("decoy");
    /** Internal timer ID for Hunter Cloak active duration (not a purchasable skill). */
    public static final Identifier HUNTER_CLOAK_TIMER = id("hunter_cloak_timer");

    // --- Attack / Marksman Specialization (Tier 3-6) ---
    public static final Identifier CROSSBOW_HANDLING = id("crossbow_handling");
    public static final Identifier MEASURED_SHOT = id("measured_shot");
    public static final Identifier MARKER = id("marker");
    public static final Identifier PIERCING_SHOT = id("piercing_shot");
    /** Internal timer ID for Piercing Shot empowered-shot window (not a purchasable skill). */
    public static final Identifier PIERCING_SHOT_TIMER = id("piercing_shot_timer");

    // --- Defense Branch (Tier 1-2) ---
    public static final Identifier CONDITIONING = id("conditioning");
    public static final Identifier POISON_TOLERANCE = id("poison_tolerance");

    // --- Defense / Tank Specialization (Tier 3-6) ---
    public static final String GROUP_DEFENSE_TANK = "defense_tank";
    public static final String GROUP_DEFENSE_DEFENDER = "defense_defender";

    public static final Identifier TOUGH = id("tough");
    public static final Identifier BLAST_PADDING = id("blast_padding");
    public static final Identifier BRACED_STANCE = id("braced_stance");
    public static final Identifier IRON_WILL = id("iron_will");
    /** Internal timer ID for Iron Will active buff duration (not a purchasable skill). */
    public static final Identifier IRON_WILL_TIMER = id("iron_will_timer");

    // --- Defense / Defender Specialization (Tier 3-6) ---
    public static final Identifier WATCHFUL_GUARD = id("watchful_guard");
    public static final Identifier COVERING_GUARD = id("covering_guard");
    public static final Identifier INTERPOSE = id("interpose");
    public static final Identifier SANCTUARY = id("sanctuary");
    /** Internal timer ID for Sanctuary active ward aura duration (not a purchasable skill). */
    public static final Identifier SANCTUARY_TIMER = id("sanctuary_timer");

    // --- Support Branch (Tier 1-2) ---
    public static final Identifier FIELD_PREPARATION = id("field_preparation");
    public static final Identifier EFFICIENT_SUPPLIES = id("efficient_supplies");

    // --- Support / Alchemist Specialization (Tier 3-6) ---
    public static final String GROUP_SUPPORT_ALCHEMIST = "support_alchemist";
    public static final String GROUP_SUPPORT_TRAPPER = "support_trapper";

    public static final Identifier EFFICIENT_BREWING = id("efficient_brewing");
    public static final Identifier ANTIDOTES = id("antidotes");
    public static final Identifier FIELD_TRIAGE = id("field_triage");
    public static final Identifier MASTER_BREW = id("master_brew");

    // --- Support / Trapper Specialization (Tier 3-6) ---
    public static final Identifier TRANSFORMATION_SENSOR = id("transformation_sensor");
    public static final Identifier MINES = id("mines");
    public static final Identifier GAS_TRAP = id("gas_trap");
    public static final Identifier BANE_TRAP = id("bane_trap");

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

        // Attack / Heavy Specialization (T3 = 2 SP, T4 = 3 SP, T5 = 3 SP, T6 = 5 SP)
        registerAbility(new AbilityDefinition(
                HEAVY_WEAPONS, AbilityBranch.ATTACK, AbilityType.PASSIVE, 2, List.of(HUNTER_ARMS), -1, 3,
                Optional.of(GROUP_ATTACK_HEAVY), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                WEIGHTED_STRIKE, AbilityBranch.ATTACK, AbilityType.PASSIVE, 3, List.of(HEAVY_WEAPONS), -1, 4,
                Optional.of(GROUP_ATTACK_HEAVY), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                BOMBAHAWK, AbilityBranch.ATTACK, AbilityType.ACTIVE, 3, List.of(WEIGHTED_STRIKE), -1, 5,
                Optional.of(GROUP_ATTACK_HEAVY), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                BERSERK, AbilityBranch.ATTACK, AbilityType.ACTIVE, 5, List.of(BOMBAHAWK), -1, 6,
                Optional.of(GROUP_ATTACK_HEAVY), ParentRequirement.ALL));

        // Attack / Light Specialization (T3 = 2 SP, T4 = 3 SP, T5 = 3 SP, T6 = 5 SP)
        registerAbility(new AbilityDefinition(
                LIGHT_WEAPONS, AbilityBranch.ATTACK, AbilityType.PASSIVE, 2, List.of(HUNTER_ARMS), 0, 3,
                Optional.of(GROUP_ATTACK_LIGHT), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                BACKSTAB, AbilityBranch.ATTACK, AbilityType.PASSIVE, 3, List.of(LIGHT_WEAPONS), 0, 4,
                Optional.of(GROUP_ATTACK_LIGHT), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                HUNTER_CLOAK, AbilityBranch.ATTACK, AbilityType.ACTIVE, 3, List.of(BACKSTAB), 0, 5,
                Optional.of(GROUP_ATTACK_LIGHT), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                DECOY, AbilityBranch.ATTACK, AbilityType.ACTIVE, 5, List.of(HUNTER_CLOAK), 0, 6,
                Optional.of(GROUP_ATTACK_LIGHT), ParentRequirement.ALL));

        // Attack / Marksman Specialization (T3 = 2 SP, T4 = 3 SP, T5 = 3 SP, T6 = 5 SP)
        registerAbility(new AbilityDefinition(
                CROSSBOW_HANDLING, AbilityBranch.ATTACK, AbilityType.PASSIVE, 2, List.of(HUNTER_ARMS), 1, 3,
                Optional.of(GROUP_ATTACK_MARKSMAN), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                MEASURED_SHOT, AbilityBranch.ATTACK, AbilityType.PASSIVE, 3, List.of(CROSSBOW_HANDLING), 1, 4,
                Optional.of(GROUP_ATTACK_MARKSMAN), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                MARKER, AbilityBranch.ATTACK, AbilityType.ACTIVE, 3, List.of(MEASURED_SHOT), 1, 5,
                Optional.of(GROUP_ATTACK_MARKSMAN), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                PIERCING_SHOT, AbilityBranch.ATTACK, AbilityType.ACTIVE, 5, List.of(MARKER), 1, 6,
                Optional.of(GROUP_ATTACK_MARKSMAN), ParentRequirement.ALL));

        // Defense (T1 = 1 SP, T2 = 2 SP)
        registerAbility(new AbilityDefinition(
                CONDITIONING, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 1, List.of(), 1, 1));
        registerAbility(new AbilityDefinition(
                POISON_TOLERANCE, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 2, List.of(CONDITIONING), 1, 2));

        // Defense / Tank Specialization (T3 = 2 SP, T4 = 3 SP, T5 = 3 SP, T6 = 5 SP)
        registerAbility(new AbilityDefinition(
                TOUGH, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 2, List.of(POISON_TOLERANCE), -1, 3,
                Optional.of(GROUP_DEFENSE_TANK), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                BLAST_PADDING, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 3, List.of(TOUGH), -1, 4,
                Optional.of(GROUP_DEFENSE_TANK), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                BRACED_STANCE, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 3, List.of(BLAST_PADDING), -1, 5,
                Optional.of(GROUP_DEFENSE_TANK), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                IRON_WILL, AbilityBranch.DEFENSE, AbilityType.ACTIVE, 5, List.of(BRACED_STANCE), -1, 6,
                Optional.of(GROUP_DEFENSE_TANK), ParentRequirement.ALL));

        // Defense / Defender Specialization (T3 = 2 SP, T4 = 3 SP, T5 = 3 SP, T6 = 5 SP)
        registerAbility(new AbilityDefinition(
                WATCHFUL_GUARD, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 2, List.of(POISON_TOLERANCE), 1, 3,
                Optional.of(GROUP_DEFENSE_DEFENDER), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                COVERING_GUARD, AbilityBranch.DEFENSE, AbilityType.ACTIVE, 3, List.of(WATCHFUL_GUARD), 1, 4,
                Optional.of(GROUP_DEFENSE_DEFENDER), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                INTERPOSE, AbilityBranch.DEFENSE, AbilityType.ACTIVE, 3, List.of(COVERING_GUARD), 1, 5,
                Optional.of(GROUP_DEFENSE_DEFENDER), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                SANCTUARY, AbilityBranch.DEFENSE, AbilityType.ACTIVE, 5, List.of(INTERPOSE), 1, 6,
                Optional.of(GROUP_DEFENSE_DEFENDER), ParentRequirement.ALL));

        // Support (T1 = 1 SP, T2 = 2 SP)
        registerAbility(new AbilityDefinition(
                FIELD_PREPARATION, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 1, List.of(), 2, 1));
        registerAbility(new AbilityDefinition(
                EFFICIENT_SUPPLIES, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 2, List.of(FIELD_PREPARATION), 2, 2));

        // Support / Trapper Specialization (T3 = 2 SP, T4 = 3 SP, T5 = 3 SP, T6 = 5 SP)
        registerAbility(new AbilityDefinition(
                TRANSFORMATION_SENSOR, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 2, List.of(EFFICIENT_SUPPLIES), -1, 3,
                Optional.of(GROUP_SUPPORT_TRAPPER), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                MINES, AbilityBranch.SUPPORT, AbilityType.ACTIVE, 3, List.of(TRANSFORMATION_SENSOR), -1, 4,
                Optional.of(GROUP_SUPPORT_TRAPPER), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                GAS_TRAP, AbilityBranch.SUPPORT, AbilityType.ACTIVE, 3, List.of(MINES), -1, 5,
                Optional.of(GROUP_SUPPORT_TRAPPER), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                BANE_TRAP, AbilityBranch.SUPPORT, AbilityType.ACTIVE, 5, List.of(GAS_TRAP), -1, 6,
                Optional.of(GROUP_SUPPORT_TRAPPER), ParentRequirement.ALL));

        // Support / Alchemist Specialization (T3 = 2 SP, T4 = 3 SP, T5 = 3 SP, T6 = 5 SP)
        registerAbility(new AbilityDefinition(
                EFFICIENT_BREWING, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 2, List.of(EFFICIENT_SUPPLIES), 1, 3,
                Optional.of(GROUP_SUPPORT_ALCHEMIST), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                ANTIDOTES, AbilityBranch.SUPPORT, AbilityType.ACTIVE, 3, List.of(EFFICIENT_BREWING), 1, 4,
                Optional.of(GROUP_SUPPORT_ALCHEMIST), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                FIELD_TRIAGE, AbilityBranch.SUPPORT, AbilityType.ACTIVE, 3, List.of(ANTIDOTES), 1, 5,
                Optional.of(GROUP_SUPPORT_ALCHEMIST), ParentRequirement.ALL));
        registerAbility(new AbilityDefinition(
                MASTER_BREW, AbilityBranch.SUPPORT, AbilityType.ACTIVE, 5, List.of(FIELD_TRIAGE), 1, 6,
                Optional.of(GROUP_SUPPORT_ALCHEMIST), ParentRequirement.ALL));
    }

    public static final List<Identifier> CYCLABLE_ACTIVE_ABILITIES = List.of(
            BOMBAHAWK,
            BERSERK,
            HUNTER_CLOAK,
            DECOY,
            MARKER,
            PIERCING_SHOT,
            IRON_WILL,
            COVERING_GUARD,
            INTERPOSE,
            SANCTUARY,
            MINES,
            GAS_TRAP,
            BANE_TRAP,
            ANTIDOTES,
            FIELD_TRIAGE,
            MASTER_BREW
    );

    public static final Set<Set<String>> MUTUALLY_EXCLUSIVE_GROUP_SETS = Set.of(
            Set.of(GROUP_ATTACK_HEAVY, GROUP_ATTACK_LIGHT, GROUP_ATTACK_MARKSMAN),
            Set.of(GROUP_DEFENSE_TANK, GROUP_DEFENSE_DEFENDER),
            Set.of(GROUP_SUPPORT_ALCHEMIST, GROUP_SUPPORT_TRAPPER)
    );

    private static final ArchetypeSkillTree TREE = ArchetypeSkillTree.builder(NocturnaConstants.ARCHETYPE_HUNTER)
            .addSkills(SKILLS.values())
            .innateCoreSkills(List.of())
            .cyclableActiveAbilities(CYCLABLE_ACTIVE_ABILITIES)
            .mutuallyExclusiveGroupSets(MUTUALLY_EXCLUSIVE_GROUP_SETS)
            .activeHandler(BOMBAHAWK, SkillService::applyBombahawk)
            .activeHandler(BERSERK, SkillService::applyBerserk)
            .activeHandler(HUNTER_CLOAK, SkillService::applyHunterCloak)
            .activeHandler(DECOY, SkillService::applyDecoy)
            .activeHandler(MARKER, SkillService::applyMarker)
            .activeHandler(PIERCING_SHOT, SkillService::applyPiercingShot)
            .activeHandler(IRON_WILL, SkillService::applyIronWill)
            .activeHandler(COVERING_GUARD, SkillService::applyCoveringGuard)
            .activeHandler(INTERPOSE, SkillService::applyInterpose)
            .activeHandler(SANCTUARY, SkillService::applySanctuary)
            .activeHandler(MINES, SkillService::applyMines)
            .activeHandler(GAS_TRAP, SkillService::applyGasTrap)
            .activeHandler(BANE_TRAP, SkillService::applyBaneTrap)
            .activeHandler(ANTIDOTES, SkillService::applyAntidotes)
            .activeHandler(FIELD_TRIAGE, SkillService::applyFieldTriage)
            .activeHandler(MASTER_BREW, SkillService::applyMasterBrew)
            .passiveModifierHandler(SkillService::applyHunterPassiveModifiers)
            .clearModifiersHandler(SkillService::clearHunterPassiveModifiers)
            .passiveTickHandler(SkillService::tickHunterPassiveEffects)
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
