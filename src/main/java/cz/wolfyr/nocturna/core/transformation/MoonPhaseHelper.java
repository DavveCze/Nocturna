package cz.wolfyr.nocturna.core.transformation;

/**
 * Pure, testable helper for lunar cycle and day-time calculations.
 */
public final class MoonPhaseHelper {

    public static final long TICKS_PER_DAY = 24000L;
    public static final long NIGHT_START = 12500L;
    public static final long NIGHT_END = 23500L;
    public static final long FULL_MOON_WARNING_START = 11000L;
    public static final long FULL_MOON_WARNING_END = 12499L;
    public static final int FULL_MOON_PHASE = 0;

    private MoonPhaseHelper() {}

    /**
     * Returns true if the current time of day is considered night (12500..23500).
     */
    public static boolean isNight(long dayTime) {
        long timeOfDay = Math.floorMod(dayTime, TICKS_PER_DAY);
        return timeOfDay >= NIGHT_START && timeOfDay <= NIGHT_END;
    }

    /**
     * Returns true if the given moon phase index represents a full moon (0).
     */
    public static boolean isFullMoon(int moonPhase) {
        return moonPhase == FULL_MOON_PHASE;
    }

    /**
     * Returns true during the pre-sunset warning window (11000..12499) on a full moon day.
     */
    public static boolean isFullMoonApproaching(long dayTime, int moonPhase) {
        if (!isFullMoon(moonPhase)) {
            return false;
        }
        long timeOfDay = Math.floorMod(dayTime, TICKS_PER_DAY);
        return timeOfDay >= FULL_MOON_WARNING_START && timeOfDay <= FULL_MOON_WARNING_END;
    }

    /**
     * Returns the 0-based Minecraft day number for the given world dayTime.
     */
    public static long getDayNumber(long dayTime) {
        return Math.floorDiv(dayTime, TICKS_PER_DAY);
    }
}
