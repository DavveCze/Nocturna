package cz.wolfyr.nocturna.core.weapon;

/**
 * Combat handling style of a weapon.
 */
public enum WeaponStyle {
    LIGHT("tooltip.nocturna.weapon.style.light"),
    HEAVY("tooltip.nocturna.weapon.style.heavy"),
    TWO_HANDED("tooltip.nocturna.weapon.style.two_handed");

    private final String translationKey;

    WeaponStyle(String translationKey) {
        this.translationKey = translationKey;
    }

    public String getTranslationKey() {
        return translationKey;
    }
}
