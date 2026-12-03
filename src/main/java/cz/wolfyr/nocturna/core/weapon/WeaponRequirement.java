package cz.wolfyr.nocturna.core.weapon;

/**
 * Immutable specification of weapon category, style, and special combat properties.
 */
public record WeaponRequirement(
        WeaponAccess access,
        WeaponStyle style,
        boolean silver,
        float bleedChance,
        boolean cleave,
        float slamKnockback,
        float undeadMultiplier,
        float maxBlockDamage,
        int maxBlockHits
) {
    public boolean canBlock() {
        return maxBlockDamage > 0.0F && maxBlockHits > 0;
    }

    public static WeaponRequirement universal(WeaponStyle style, boolean silver) {
        return new WeaponRequirement(WeaponAccess.UNIVERSAL, style, silver, 0.0F, false, 0.0F, 1.0F, 0.0F, 0);
    }

    public static WeaponRequirement universalBlocking(
            WeaponStyle style,
            boolean silver,
            float maxBlockDamage,
            int maxBlockHits
    ) {
        return new WeaponRequirement(WeaponAccess.UNIVERSAL, style, silver, 0.0F, false, 0.0F, 1.0F, maxBlockDamage, maxBlockHits);
    }

    public static WeaponRequirement hunter(
            WeaponStyle style,
            boolean silver,
            float bleedChance,
            boolean cleave,
            float slamKnockback,
            float undeadMultiplier,
            float maxBlockDamage,
            int maxBlockHits
    ) {
        return new WeaponRequirement(
                WeaponAccess.HUNTER_EXCLUSIVE, style, silver,
                bleedChance, cleave, slamKnockback, undeadMultiplier,
                maxBlockDamage, maxBlockHits
        );
    }
}
