package cz.wolfyr.nocturna.core.combat;

/**
 * Pure, testable combat rules for dagger dual-wielding and throwing.
 */
public final class DaggerCombatRules {

    public static final int THROW_CHARGE_TICKS = 8;
    public static final double OFFHAND_STRIKE_RANGE = 3.0D;

    private DaggerCombatRules() {}

    /**
     * Determines whether main-hand right-click use should pass to the offhand
     * when dual-wielding daggers.
     *
     * @param usedMainHand    whether the main-hand item is being used
     * @param offhandIsDagger whether the offhand holds a {@code DaggerItem}
     * @return {@code true} if main-hand use should pass so the offhand dagger can act
     */
    public static boolean shouldPassMainHandUse(boolean usedMainHand, boolean offhandIsDagger) {
        return usedMainHand && offhandIsDagger;
    }

    /**
     * Determines whether releasing a right-click should trigger a fast offhand dual-wield strike.
     *
     * @param heldTicks       number of ticks the right-click was held
     * @param usedOffhand     whether the offhand item was used
     * @param offhandIsDagger whether the offhand holds a {@code DaggerItem}
     * @return {@code true} if an offhand dual-wield strike should be performed
     */
    public static boolean isDualWieldOffhandStrike(
            int heldTicks,
            boolean usedOffhand,
            boolean offhandIsDagger
    ) {
        return usedOffhand
                && offhandIsDagger
                && heldTicks < THROW_CHARGE_TICKS;
    }

    /**
     * Determines whether releasing a right-click should throw the dagger.
     *
     * @param heldTicks number of ticks the right-click was held
     * @return {@code true} if the dagger was charged long enough to be thrown
     */
    public static boolean isThrownAttack(int heldTicks) {
        return heldTicks >= THROW_CHARGE_TICKS;
    }

    /**
     * Computes thrown dagger damage after applying silver weakness rules.
     */
    public static float computeThrownDamage(float baseThrownDamage, boolean targetIsWerewolf, boolean weaponIsSilver) {
        return SilverCombatRules.applySilverWeakness(baseThrownDamage, targetIsWerewolf, weaponIsSilver);
    }

    /**
     * Computes offhand strike damage after applying silver weakness rules.
     */
    public static float computeOffhandDamage(float baseMeleeDamage, boolean targetIsWerewolf, boolean weaponIsSilver) {
        return SilverCombatRules.applySilverWeakness(baseMeleeDamage, targetIsWerewolf, weaponIsSilver);
    }
}
