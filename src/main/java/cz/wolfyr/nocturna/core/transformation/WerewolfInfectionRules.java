package cz.wolfyr.nocturna.core.transformation;

/**
 * Pure, testable rules for the first werewolf transformation from Wolf's Gift.
 */
public final class WerewolfInfectionRules {

    public static final int WOLF_GIFT_DURATION_TICKS = 168000; // 7 Minecraft days

    private WerewolfInfectionRules() {}

    /**
     * Returns the first Minecraft day number on which a newly infected player is eligible
     * for their first full-moon transformation (never the current full-moon night).
     */
    public static long getFirstEligibleFullMoonDay(long dayTime) {
        long currentDay = MoonPhaseHelper.getDayNumber(dayTime);
        int moonPhase = (int) Math.floorMod(currentDay, 8L);
        long timeOfDay = Math.floorMod(dayTime, MoonPhaseHelper.TICKS_PER_DAY);
        if (moonPhase == MoonPhaseHelper.FULL_MOON_PHASE) {
            return timeOfDay < MoonPhaseHelper.NIGHT_START ? currentDay : currentDay + 8L;
        }
        return currentDay + (8L - moonPhase);
    }

    /**
     * Computes the finite Wolf's Gift duration starting from {@link #WOLF_GIFT_DURATION_TICKS} (168000 ticks),
     * extending only when the first eligible full-moon night begins slightly after 168000 ticks.
     */
    public static int calculateWolfGiftDurationTicks(long dayTime) {
        long eligibleDay = getFirstEligibleFullMoonDay(dayTime);
        long eligibleNightStart = eligibleDay * MoonPhaseHelper.TICKS_PER_DAY + MoonPhaseHelper.NIGHT_START;
        long requiredTicks = Math.max(WOLF_GIFT_DURATION_TICKS, (eligibleNightStart - dayTime) + 200L);
        return (int) Math.min(Integer.MAX_VALUE, requiredTicks);
    }

    /**
     * Returns true if the player should undergo their first werewolf transformation.
     *
     * @param isWerewolf  true if the player already has the werewolf archetype
     * @param hasWolfGift true if the player currently has the nocturna:wolf_gift effect
     * @param isOverworld true if the player is in the Overworld dimension
     * @param isNight     true if the current time of day is night
     * @param isFullMoon  true if the current moon phase is a full moon
     */
    public static boolean shouldTriggerFirstTransformation(
            boolean isWerewolf,
            boolean hasWolfGift,
            boolean isOverworld,
            boolean isNight,
            boolean isFullMoon
    ) {
        return shouldTriggerFirstTransformation(isWerewolf, hasWolfGift, isOverworld, isNight, isFullMoon, -1L, 0L);
    }

    /**
     * Returns true if the player should undergo their first werewolf transformation,
     * skipping the full moon night on which they were initially infected.
     */
    public static boolean shouldTriggerFirstTransformation(
            boolean hasAnyArchetype,
            boolean hasWolfGift,
            boolean isOverworld,
            boolean isNight,
            boolean isFullMoon,
            long infectedFullMoonDay,
            long currentDay
    ) {
        if (infectedFullMoonDay >= 0L && infectedFullMoonDay == currentDay) {
            return false;
        }
        return !hasAnyArchetype && hasWolfGift && isOverworld && isNight && isFullMoon;
    }

    /**
     * Evaluates whether drinking Elixir de Lycanis infects the player with Wolf's Gift.
     */
    public static boolean rollElixirInfection(double randomValue, double chance) {
        return randomValue < chance;
    }

    /**
     * Calculates the painful damage dealt during the first werewolf transformation.
     */
    public static float calculateFirstTransformationDamage(float maxHealth, float damageRatio) {
        if (maxHealth <= 0.0F || damageRatio <= 0.0F) {
            return 0.0F;
        }
        return maxHealth * damageRatio;
    }

    /**
     * Returns true if a dying player failed the trial of the wolf ("Not Worthy")
     * and must have their werewolf progression reset back to human.
     */
    public static boolean isNotWorthyOnDeath(
            boolean hasWolfGift,
            boolean isLycanthropyRejectionDamage,
            boolean isWerewolf,
            long firstFullMoonTrialDay,
            long currentDay,
            boolean isNight,
            boolean isFullMoon
    ) {
        if (hasWolfGift || isLycanthropyRejectionDamage) {
            return true;
        }
        return isWerewolf
                && firstFullMoonTrialDay >= 0L
                && currentDay == firstFullMoonTrialDay
                && isNight
                && isFullMoon;
    }
}
