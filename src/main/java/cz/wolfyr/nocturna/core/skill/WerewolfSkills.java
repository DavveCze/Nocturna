package cz.wolfyr.nocturna.core.skill;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;

import java.util.*;

/**
 * Immutable shared registry of all 19 werewolf abilities, their branches, costs, and dependencies.
 */
public final class WerewolfSkills {
    private static final String MODID = NocturnaConstants.MODID;

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MODID, "werewolf/" + path);
    }

    // Core / Innate
    public static final Identifier WOLF_FORM = id("wolf_form");
    public static final Identifier REGENERATION = id("regeneration");
    public static final Identifier POISON_REDUCTION_1 = id("poison_reduction_1");

    // Attack Branch
    public static final Identifier STRENGTH_1 = id("strength_1");
    public static final Identifier DIRE_FORM = id("dire_form");
    public static final Identifier STRENGTH_2 = id("strength_2");
    public static final Identifier STRENGTH_3 = id("strength_3");
    public static final Identifier RENDING_SLASHES = id("rending_slashes");
    public static final Identifier BLEEDING = id("bleeding");
    public static final Identifier BLOODLUST = id("bloodlust");
    public static final Identifier BESTIAL_RAGE = id("bestial_rage");

    // Defense Branch
    public static final Identifier SURVIVAL_INSTINCT = id("survival_instinct");
    public static final Identifier ARMOR_1 = id("armor_1");
    public static final Identifier ARMOR_2 = id("armor_2");
    public static final Identifier ARMOR_3 = id("armor_3");
    public static final Identifier HYPER_ARMOR = id("hyper_armor");

    // Support Branch
    public static final Identifier FASTER_REGENERATION = id("faster_regeneration");
    public static final Identifier POISON_REDUCTION_2 = id("poison_reduction_2");
    public static final Identifier WITHER_REDUCTION = id("wither_reduction");

    private static final Map<Identifier, AbilityDefinition> SKILLS = new LinkedHashMap<>();

    private static void register(AbilityDefinition def) {
        SKILLS.put(def.id(), def);
    }

    static {
        // --- Core Abilities (Granted on transformation, cost 0) ---
        register(new AbilityDefinition(WOLF_FORM, AbilityBranch.CORE, AbilityType.ACTIVE, 0, List.of(), 0, 0));
        register(new AbilityDefinition(REGENERATION, AbilityBranch.CORE, AbilityType.PASSIVE, 0, List.of(), 1, 0));
        register(new AbilityDefinition(POISON_REDUCTION_1, AbilityBranch.CORE, AbilityType.PASSIVE, 0, List.of(), 2, 0));

        // --- Attack Branch ---
        register(new AbilityDefinition(STRENGTH_1, AbilityBranch.ATTACK, AbilityType.PASSIVE, 1, List.of(), 0, 1));
        register(new AbilityDefinition(DIRE_FORM, AbilityBranch.ATTACK, AbilityType.ACTIVE, 2, List.of(STRENGTH_1), 0, 2));
        register(new AbilityDefinition(STRENGTH_2, AbilityBranch.ATTACK, AbilityType.PASSIVE, 2, List.of(DIRE_FORM), 0, 3));
        register(new AbilityDefinition(STRENGTH_3, AbilityBranch.ATTACK, AbilityType.PASSIVE, 3, List.of(STRENGTH_2), 0, 4));
        register(new AbilityDefinition(RENDING_SLASHES, AbilityBranch.ATTACK, AbilityType.PASSIVE, 3, List.of(STRENGTH_2), 0, 4));
        register(new AbilityDefinition(BLEEDING, AbilityBranch.ATTACK, AbilityType.PASSIVE, 3, List.of(STRENGTH_3), 0, 5));
        register(new AbilityDefinition(BLOODLUST, AbilityBranch.ATTACK, AbilityType.PASSIVE, 3, List.of(RENDING_SLASHES), 0, 5));
        register(new AbilityDefinition(BESTIAL_RAGE, AbilityBranch.ATTACK, AbilityType.ACTIVE, 5, List.of(BLOODLUST, BLEEDING), 0, 6));

        // --- Defense Branch ---
        register(new AbilityDefinition(SURVIVAL_INSTINCT, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 2, List.of(FASTER_REGENERATION), 1, 2));
        register(new AbilityDefinition(ARMOR_1, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 2, List.of(SURVIVAL_INSTINCT), 1, 3));
        register(new AbilityDefinition(ARMOR_2, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 3, List.of(ARMOR_1), 1, 4));
        register(new AbilityDefinition(ARMOR_3, AbilityBranch.DEFENSE, AbilityType.PASSIVE, 3, List.of(ARMOR_2), 1, 5));
        register(new AbilityDefinition(HYPER_ARMOR, AbilityBranch.DEFENSE, AbilityType.ACTIVE, 5, List.of(ARMOR_3, WITHER_REDUCTION), 1, 6));

        // --- Support Branch ---
        register(new AbilityDefinition(FASTER_REGENERATION, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 1, List.of(REGENERATION), 2, 1));
        register(new AbilityDefinition(POISON_REDUCTION_2, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 3, List.of(ARMOR_1), 2, 3));
        register(new AbilityDefinition(WITHER_REDUCTION, AbilityBranch.SUPPORT, AbilityType.PASSIVE, 3, List.of(POISON_REDUCTION_2), 2, 4));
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
        return List.of(WOLF_FORM, REGENERATION, POISON_REDUCTION_1);
    }

    private WerewolfSkills() {}
}
