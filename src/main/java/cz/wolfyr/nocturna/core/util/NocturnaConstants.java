package cz.wolfyr.nocturna.core.util;

import net.minecraft.resources.Identifier;

public final class NocturnaConstants {
    public static final String MODID = "nocturna";

    // Archetype IDs
    public static final Identifier ARCHETYPE_WEREWOLF = Identifier.fromNamespaceAndPath(MODID, "werewolf");
    public static final Identifier ARCHETYPE_HUNTER = Identifier.fromNamespaceAndPath(MODID, "hunter");

    // Form IDs
    public static final Identifier FORM_HUMAN = Identifier.fromNamespaceAndPath(MODID, "human");
    public static final Identifier FORM_WEREWOLF_WOLF = Identifier.fromNamespaceAndPath(MODID, "werewolf/wolf_form");
    public static final Identifier FORM_WEREWOLF_DIRE = Identifier.fromNamespaceAndPath(MODID, "werewolf/dire_form");

    // Sample ability ID
    public static final Identifier SKILL_WOLF_FORM = Identifier.fromNamespaceAndPath(MODID, "werewolf/wolf_form");

    // Stable Attribute Modifier IDs
    public static final Identifier MODIFIER_WOLF_HEALTH = Identifier.fromNamespaceAndPath(MODID, "werewolf_wolf_form_health");
    public static final Identifier MODIFIER_WOLF_SPEED = Identifier.fromNamespaceAndPath(MODID, "werewolf_wolf_form_speed");
    public static final Identifier MODIFIER_WOLF_ARMOR = Identifier.fromNamespaceAndPath(MODID, "werewolf_wolf_form_armor");
    public static final double WOLF_ARMOR_BONUS = 11.0D;

    public static final Identifier TAG_WOLF_FORM_ARMOR = Identifier.fromNamespaceAndPath(MODID, "wolf_form_armor");

    public static final Identifier MODIFIER_DIRE_HEALTH = Identifier.fromNamespaceAndPath(MODID, "werewolf_dire_form_health");
    public static final Identifier MODIFIER_DIRE_ARMOR = Identifier.fromNamespaceAndPath(MODID, "werewolf_dire_form_armor");
    public static final Identifier MODIFIER_DIRE_DAMAGE = Identifier.fromNamespaceAndPath(MODID, "werewolf_dire_form_damage");
    public static final Identifier MODIFIER_DIRE_SPEED = Identifier.fromNamespaceAndPath(MODID, "werewolf_dire_form_speed");
    public static final Identifier MODIFIER_DIRE_KNOCKBACK = Identifier.fromNamespaceAndPath(MODID, "werewolf_dire_form_knockback");
    public static final Identifier MODIFIER_DIRE_CROUCH_RANGE = Identifier.fromNamespaceAndPath(MODID, "werewolf_dire_crouch_range");
    public static final Identifier MODIFIER_DIRE_ATTACK_SPEED = Identifier.fromNamespaceAndPath(MODID, "werewolf_dire_form_attack_speed");

    // Modifier values from legacy (legacy-skills.csv)
    // Wolf_form: +10 max health ADDITION, +0.15 movement speed MULTIPLY_BASE
    public static final double WOLF_FORM_HEALTH_BONUS = 10.0;
    public static final double WOLF_FORM_SPEED_BONUS = 0.15;

    // Dire_form: +24 max health ADDITION, +11 armor ADDITION, +8 damage ADDITION, +0.20 speed MULTIPLY_BASE, +0.30 knockback resistance ADDITION
    public static final double DIRE_FORM_HEALTH_BONUS = 24.0;
    public static final double DIRE_FORM_ARMOR_BONUS = 11.0;
    public static final double DIRE_FORM_DAMAGE_BONUS = 8.0;
    public static final double DIRE_FORM_SPEED_BONUS = 0.20;
    public static final double DIRE_FORM_KNOCKBACK_BONUS = 0.30;
    public static final double DIRE_CROUCH_RANGE_PENALTY = -0.10; // -10% attack reach when crouching on all fours
    public static final double DIRE_FORM_ATTACK_SPEED_MODIFIER = -2.10; // 4.0 base -> 1.9 attacks/sec (~0.526s, matching claw/bite animations)

    // Lunar / Daylight Form Attribute Modifier IDs & Values
    public static final Identifier MODIFIER_LUNAR_DAMAGE = Identifier.fromNamespaceAndPath(MODID, "werewolf_lunar_damage");
    public static final Identifier MODIFIER_LUNAR_SPEED = Identifier.fromNamespaceAndPath(MODID, "werewolf_lunar_speed");
    public static final Identifier MODIFIER_LUNAR_HEALTH = Identifier.fromNamespaceAndPath(MODID, "werewolf_lunar_health");

    public static final double LUNAR_FULL_MOON_DAMAGE_BONUS = 0.30D;
    public static final double LUNAR_FULL_MOON_SPEED_BONUS = 0.15D;
    public static final double LUNAR_FULL_MOON_HEALTH_BONUS = 0.20D;
    public static final double LUNAR_DAYLIGHT_DAMAGE_PENALTY = -0.20D;
    public static final double LUNAR_DAYLIGHT_SPEED_PENALTY = -0.15D;

    // Silver & Combat
    public static final Identifier TAG_SILVER_WEAPONS = Identifier.fromNamespaceAndPath(MODID, "silver_weapons");
    public static final Identifier TAG_SILVER_REPAIR_MATERIALS = Identifier.fromNamespaceAndPath(MODID, "silver_repair_materials");
    public static final float WEREWOLF_SILVER_DAMAGE_MULTIPLIER = 2.5F;

    // Werewolf Infection & First Transformation
    public static final double ELIXIR_INFECTION_CHANCE = 0.50D;
    public static final float FIRST_TRANSFORMATION_DAMAGE_RATIO = 0.60F;
    public static final Identifier DAMAGE_TYPE_LYCANTHROPY_REJECTION = Identifier.fromNamespaceAndPath(MODID, "lycanthropy_rejection");
    public static final Identifier CHOICE_TRANSFORMATION_ORIGIN = Identifier.fromNamespaceAndPath(MODID, "transformation_origin");
    public static final Identifier TAG_LIVESTOCK_QUEST_TARGETS = Identifier.fromNamespaceAndPath(MODID, "livestock_quest_targets");

    private NocturnaConstants() {}
}
