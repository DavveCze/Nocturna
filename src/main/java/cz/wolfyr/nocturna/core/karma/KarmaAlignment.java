package cz.wolfyr.nocturna.core.karma;

/**
 * Alignment tiers derived from a player's karma value (-100 to +100).
 */
public enum KarmaAlignment {
    EVIL(-100, -30, "evil"),
    NEUTRAL(-29, 29, "neutral"),
    GOOD(30, 100, "good");

    private final int minInclusive;
    private final int maxInclusive;
    private final String id;

    KarmaAlignment(int minInclusive, int maxInclusive, String id) {
        this.minInclusive = minInclusive;
        this.maxInclusive = maxInclusive;
        this.id = id;
    }

    public int minInclusive() {
        return minInclusive;
    }

    public int maxInclusive() {
        return maxInclusive;
    }

    public String id() {
        return id;
    }

    public boolean contains(int karma) {
        return karma >= minInclusive && karma <= maxInclusive;
    }
}
