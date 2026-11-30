package cz.wolfyr.nocturna.core.karma;

/**
 * Pure, deterministic karma calculation rules.
 */
public final class KarmaRules {

    public static final int MIN_KARMA = -100;
    public static final int MAX_KARMA = 100;

    private KarmaRules() {}

    public static int clampKarma(int karma) {
        return Math.max(MIN_KARMA, Math.min(MAX_KARMA, karma));
    }

    public static KarmaAlignment resolveAlignment(int karma) {
        int clamped = clampKarma(karma);
        for (KarmaAlignment alignment : KarmaAlignment.values()) {
            if (alignment.contains(clamped)) {
                return alignment;
            }
        }
        return KarmaAlignment.NEUTRAL;
    }

    public static int applyDelta(int current, int delta) {
        return clampKarma(current + delta);
    }
}
