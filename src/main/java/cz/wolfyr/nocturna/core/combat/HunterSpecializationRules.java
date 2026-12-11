package cz.wolfyr.nocturna.core.combat;

/**
 * Pure, unit-testable combat math for Hunter Attack/Light, Attack/Marksman specializations,
 * and Silver Arrows.
 */
public final class HunterSpecializationRules {

    // Light Weapons (T3)
    public static final double LIGHT_WEAPONS_ATTACK_SPEED_BONUS = 0.12D;
    public static final double LIGHT_WEAPONS_MOVEMENT_SPEED_BONUS = 0.08D;

    // Backstab (T4)
    public static final float BACKSTAB_BONUS_RATIO = 0.35F;
    public static final float BACKSTAB_BONUS_CAP = 6.0F;
    /** Horizontal dot product threshold: >= 0.5 corresponds to a 120-degree cone behind the target. */
    public static final double BACKSTAB_DOT_THRESHOLD = 0.5D;

    // Crossbow Handling (T3)
    public static final float CROSSBOW_HANDLING_BONUS_RATIO = 0.10F;
    public static final float CROSSBOW_HANDLING_BONUS_CAP = 3.0F;

    // Measured Shot (T4)
    public static final double MEASURED_SHOT_MIN_DISTANCE = 12.0D;
    public static final float MEASURED_SHOT_BONUS_RATIO = 0.25F;
    public static final float MEASURED_SHOT_BONUS_CAP = 5.0F;

    // Marker (T5)
    public static final float MARKER_BONUS_RATIO = 0.15F;

    // Piercing Shot (T6)
    public static final float PIERCING_SHOT_BONUS_RATIO = 0.35F;
    public static final float PIERCING_SHOT_BONUS_CAP = 6.0F;

    private HunterSpecializationRules() {}

    /**
     * Returns {@code true} if the attacker is positioned behind the target based on horizontal vectors.
     * When the attacker is behind the target, the vector from attacker to target aligns with the target's look vector.
     */
    public static boolean isBackstabPosition(
            double attackerX, double attackerZ,
            double targetX, double targetZ,
            double targetLookX, double targetLookZ
    ) {
        double dx = targetX - attackerX;
        double dz = targetZ - attackerZ;
        double distSq = dx * dx + dz * dz;
        double lookLenSq = targetLookX * targetLookX + targetLookZ * targetLookZ;
        if (distSq < 1e-6 || lookLenSq < 1e-6) {
            return false;
        }
        double invDist = 1.0D / Math.sqrt(distSq);
        double invLook = 1.0D / Math.sqrt(lookLenSq);
        double dot = (dx * invDist) * (targetLookX * invLook) + (dz * invDist) * (targetLookZ * invLook);
        return dot >= BACKSTAB_DOT_THRESHOLD;
    }

    /**
     * Backstab (T4): melee attacks from behind deal +35% bonus damage, capped at +6.0F.
     */
    public static float applyBackstabBonus(
            float damage,
            boolean hasBackstab,
            boolean isMeleeAttack,
            boolean isFromBehind
    ) {
        if (damage <= 0.0F || !hasBackstab || !isMeleeAttack || !isFromBehind) {
            return damage;
        }
        float bonus = Math.min(BACKSTAB_BONUS_CAP, damage * BACKSTAB_BONUS_RATIO);
        return damage + bonus;
    }

    /**
     * Crossbow Handling (T3): +10% ranged projectile damage with crossbows/bows, capped at +3.0F.
     */
    public static float applyCrossbowHandlingBonus(
            float damage,
            boolean hasCrossbowHandling,
            boolean isRangedArrowHit
    ) {
        if (damage <= 0.0F || !hasCrossbowHandling || !isRangedArrowHit) {
            return damage;
        }
        float bonus = Math.min(CROSSBOW_HANDLING_BONUS_CAP, damage * CROSSBOW_HANDLING_BONUS_RATIO);
        return damage + bonus;
    }

    /**
     * Measured Shot (T4): ranged hits from >= 12 blocks distance deal +25% bonus damage, capped at +5.0F.
     */
    public static float applyMeasuredShotBonus(
            float damage,
            boolean hasMeasuredShot,
            boolean isRangedHit,
            double distanceBlocks
    ) {
        if (damage <= 0.0F || !hasMeasuredShot || !isRangedHit || distanceBlocks < MEASURED_SHOT_MIN_DISTANCE) {
            return damage;
        }
        float bonus = Math.min(MEASURED_SHOT_BONUS_CAP, damage * MEASURED_SHOT_BONUS_RATIO);
        return damage + bonus;
    }

    /**
     * Marker (T5): marked targets take +15% bonus damage from the marking Hunter.
     */
    public static float applyMarkerBonus(float damage, boolean isMarkedByAttacker) {
        if (damage <= 0.0F || !isMarkedByAttacker) {
            return damage;
        }
        return damage * (1.0F + MARKER_BONUS_RATIO);
    }

    /**
     * Piercing Shot (T6): empowered ranged shot deals capped piercing bonus damage (+35%, capped at +6.0F).
     */
    public static float applyPiercingShotBonus(float damage, boolean isPiercingShot) {
        if (damage <= 0.0F || !isPiercingShot) {
            return damage;
        }
        float bonus = Math.min(PIERCING_SHOT_BONUS_CAP, damage * PIERCING_SHOT_BONUS_RATIO);
        return damage + bonus;
    }

    /**
     * Silver Arrow damage resolution: applies silver weakness on silver-sensitive targets
     * without double-dipping if silver was already applied.
     */
    public static float applySilverArrowDamage(
            float damage,
            boolean targetIsSilverSensitive,
            boolean silverAlreadyApplied
    ) {
        if (damage <= 0.0F || silverAlreadyApplied) {
            return damage;
        }
        return SilverCombatRules.applySilverWeakness(damage, targetIsSilverSensitive, true);
    }
}
