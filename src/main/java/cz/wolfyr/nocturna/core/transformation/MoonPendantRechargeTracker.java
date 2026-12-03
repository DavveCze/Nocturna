package cz.wolfyr.nocturna.core.transformation;

import cz.wolfyr.nocturna.core.attachment.PlayerProgression;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Tracks consecutive server ticks where a player meets all Moon Pendant recharge conditions
 * (alive werewolf, matching bound pendant in inventory/offhand, Overworld, night, open sky,
 * and charges below max). Any interruption resets the counter to 0.
 */
public final class MoonPendantRechargeTracker {

    public static final int REQUIRED_TICKS = 200;

    private final Map<UUID, Integer> progressTicks = new ConcurrentHashMap<>();

    public static Optional<PlayerProgression> consumeChargeIfTransformed(
            PlayerProgression latestProg,
            boolean wasInTargetForm,
            boolean transformSucceeded
    ) {
        if (wasInTargetForm || !transformSucceeded || latestProg.getPendantCharges() <= 0) {
            return Optional.empty();
        }
        return Optional.of(latestProg.withPendantCharges(latestProg.getPendantCharges() - 1));
    }

    public static boolean canRecharge(
            boolean alive,
            boolean isWerewolf,
            boolean isOverworld,
            boolean isNight,
            boolean canSeeSky,
            boolean hasMatchingBoundPendant,
            int currentCharges,
            int maxCharges
    ) {
        return alive
                && isWerewolf
                && isOverworld
                && isNight
                && canSeeSky
                && hasMatchingBoundPendant
                && currentCharges < maxCharges;
    }

    /**
     * Advances or resets the recharge counter for {@code playerId}.
     *
     * @return {@code true} only on the exact tick when {@link #REQUIRED_TICKS} consecutive
     *         valid ticks are reached (and resets the counter to 0).
     */
    public boolean tick(UUID playerId, boolean conditionsMet) {
        if (!conditionsMet) {
            progressTicks.remove(playerId);
            return false;
        }
        int next = progressTicks.getOrDefault(playerId, 0) + 1;
        if (next >= REQUIRED_TICKS) {
            progressTicks.remove(playerId);
            return true;
        }
        progressTicks.put(playerId, next);
        return false;
    }

    public int getTicks(UUID playerId) {
        return progressTicks.getOrDefault(playerId, 0);
    }

    public void reset(UUID playerId) {
        progressTicks.remove(playerId);
    }
}
