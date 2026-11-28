package cz.wolfyr.nocturna.core.util;

import net.minecraft.resources.Identifier;

public final class NocturnaConstants {
    public static final String MODID = "nocturna";

    // Archetype IDs
    public static final Identifier ARCHETYPE_WEREWOLF = Identifier.fromNamespaceAndPath(MODID, "werewolf");

    // Form IDs
    public static final Identifier FORM_HUMAN = Identifier.fromNamespaceAndPath(MODID, "human");
    public static final Identifier FORM_WEREWOLF_WOLF = Identifier.fromNamespaceAndPath(MODID, "werewolf/wolf_form");
    public static final Identifier FORM_WEREWOLF_DIRE = Identifier.fromNamespaceAndPath(MODID, "werewolf/dire_form");

    // Sample ability ID
    public static final Identifier SKILL_WOLF_FORM = Identifier.fromNamespaceAndPath(MODID, "werewolf/wolf_form");

    // Stable Attribute Modifier IDs
    public static final Identifier MODIFIER_WOLF_HEALTH = Identifier.fromNamespaceAndPath(MODID, "werewolf_wolf_form_health");
    public static final Identifier MODIFIER_WOLF_SPEED = Identifier.fromNamespaceAndPath(MODID, "werewolf_wolf_form_speed");

    // Modifier values from legacy (legacy-skills.csv)
    // Wolf_form: +10 max health ADDITION, +0.15 movement speed MULTIPLY_BASE
    public static final double WOLF_FORM_HEALTH_BONUS = 10.0;
    public static final double WOLF_FORM_SPEED_BONUS = 0.15;

    private NocturnaConstants() {}
}
