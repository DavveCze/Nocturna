package cz.wolfyr.nocturna.core.combat;

/**
 * Pure mathematical helper for the Bleeding status effect and wound depth mechanics.
 * <p>
 * Wound depth ranges from 1 (minor cut) to 4 (critical laceration),
 * corresponding to MobEffect amplifier 0 through 3.
 * Higher wound depth shortens the interval between damage ticks and increases total duration.
 */
public final class BleedingMath {
    public static final int MIN_DEPTH = 1;
    public static final int MAX_DEPTH = 4;
    public static final int MIN_AMPLIFIER = 0;
    public static final int MAX_AMPLIFIER = 3;

    public static final int BASE_DAMAGE_INTERVAL = 120; // 6 seconds at depth 1
    public static final int BASE_DURATION_TICKS = 100;

    /**
     * Clamps the wound depth to the supported range [1, 4].
     */
    public static int clampDepth(int depth) {
        return Math.max(MIN_DEPTH, Math.min(MAX_DEPTH, depth));
    }

    /**
     * Converts a MobEffect amplifier (0..3) to wound depth (1..4).
     */
    public static int amplifierToDepth(int amplifier) {
        return clampDepth(amplifier + 1);
    }

    /**
     * Converts a wound depth (1..4) to a MobEffect amplifier (0..3).
     */
    public static int depthToAmplifier(int depth) {
        return clampDepth(depth) - 1;
    }

    /**
     * Returns the next wound depth when Bleeding is repeatedly applied, capped at MAX_DEPTH (4).
     */
    public static int nextDepth(int currentDepth) {
        return Math.min(MAX_DEPTH, currentDepth + 1);
    }

    /**
     * Returns the next MobEffect amplifier when Bleeding is repeatedly applied, capped at MAX_AMPLIFIER (3).
     */
    public static int nextAmplifier(int currentAmplifier) {
        return Math.min(MAX_AMPLIFIER, currentAmplifier + 1);
    }

    /**
     * Calculates the damage tick interval in game ticks:
     * - Depth 1: 120 ticks (6.0s)
     * - Depth 2: 60 ticks (3.0s)
     * - Depth 3: 30 ticks (1.5s)
     * - Depth 4: 15 ticks (0.75s)
     */
    public static int getTickInterval(int depth) {
        int clamped = clampDepth(depth);
        return BASE_DAMAGE_INTERVAL >> (clamped - 1);
    }

    /**
     * Calculates total duration in ticks:
     * - Depth 1: 200 ticks (10.0s)
     * - Depth 2: 300 ticks (15.0s)
     * - Depth 3: 400 ticks (20.0s)
     * - Depth 4: 500 ticks (25.0s)
     */
    public static int getDurationTicks(int depth) {
        int clamped = clampDepth(depth);
        return BASE_DURATION_TICKS + (clamped * 100);
    }

    /**
     * Checks if a damage tick should occur on the given entity tick count.
     */
    public static boolean isTickReady(int tickCount, int depth) {
        int interval = getTickInterval(depth);
        return interval > 0 && (tickCount % interval) == 0;
    }

    private BleedingMath() {}
}
