package cz.wolfyr.nocturna.core.weapon;

/**
 * Defines who can wield a Nocturna weapon without penalty.
 */
public enum WeaponAccess {
    /** Usable by all players and archetypes. */
    UNIVERSAL("tooltip.nocturna.weapon.access.universal"),
    /** Designed for trained Hunters; other archetypes suffer a 50% damage penalty. */
    HUNTER_EXCLUSIVE("tooltip.nocturna.weapon.access.hunter_exclusive");

    private final String translationKey;

    WeaponAccess(String translationKey) {
        this.translationKey = translationKey;
    }

    public String getTranslationKey() {
        return translationKey;
    }
}
