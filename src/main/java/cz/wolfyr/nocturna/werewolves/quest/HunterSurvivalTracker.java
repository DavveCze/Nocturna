package cz.wolfyr.nocturna.werewolves.quest;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Transient in-memory tracker for uninterrupted server ticks spent near a living Hunter
 * for the THERE_IS_NO_SAFE_PLACE quest.
 */
public final class HunterSurvivalTracker {

    public static final int REQUIRED_TICKS = 300;

    private final Map<UUID, Integer> ticksByPlayer = new ConcurrentHashMap<>();

    /**
     * Advances the player's attempt by 1 tick if {@code conditionsMet} is true,
     * or resets the attempt otherwise.
     *
     * @return {@code true} when the player reaches {@link #REQUIRED_TICKS} uninterrupted ticks
     */
    public boolean tick(UUID playerId, boolean conditionsMet) {
        if (!conditionsMet) {
            ticksByPlayer.remove(playerId);
            return false;
        }
        int nextTicks = ticksByPlayer.getOrDefault(playerId, 0) + 1;
        if (nextTicks >= REQUIRED_TICKS) {
            ticksByPlayer.remove(playerId);
            return true;
        }
        ticksByPlayer.put(playerId, nextTicks);
        return false;
    }

    public void reset(UUID playerId) {
        ticksByPlayer.remove(playerId);
    }

    public int getTicks(UUID playerId) {
        return ticksByPlayer.getOrDefault(playerId, 0);
    }
}
