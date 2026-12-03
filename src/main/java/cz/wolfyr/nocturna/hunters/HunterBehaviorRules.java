package cz.wolfyr.nocturna.hunters;

import cz.wolfyr.nocturna.core.karma.KarmaAlignment;

/**
 * Pure, unit-testable rules governing Hunter NPC aggression and mercenary hiring.
 */
public final class HunterBehaviorRules {

    public static final int HIRE_EMERALD_COST = 5;

    private HunterBehaviorRules() {}

    /**
     * Determines whether a Hunter should be hostile toward a player.
     *
     * @param isWerewolf            true if the player has the werewolf archetype
     * @param isTransformed         true if the werewolf is in Wolf_form or Dire_form
     * @param isCamouflaged         true if the player has active CAMOUFLAGE passive
     * @param alignment             player's current karma alignment
     * @param playerAttackedHunter  true if the player recently attacked a hunter
     * @return true if the hunter should attack the player
     */
    public static boolean shouldAttackPlayer(
            boolean isWerewolf,
            boolean isTransformed,
            boolean isCamouflaged,
            KarmaAlignment alignment,
            boolean playerAttackedHunter
    ) {
        if (playerAttackedHunter) {
            return true;
        }
        if (!isWerewolf) {
            return false;
        }
        if (isTransformed) {
            return true;
        }
        if (isCamouflaged) {
            return false;
        }
        return alignment == KarmaAlignment.EVIL;
    }

    /**
     * Determines whether a player can hire an unhired {@code HunterEntity}.
     *
     * @param isWerewolf    true if the player has the werewolf archetype
     * @param isTransformed true if the werewolf is in Wolf_form or Dire_form
     * @param alreadyHired  true if the hunter already has an owner
     * @return true if the hunter can be hired
     */
    public static boolean canHireHunter(
            boolean isWerewolf,
            boolean isTransformed,
            boolean alreadyHired
    ) {
        if (alreadyHired) {
            return false;
        }
        if (!isWerewolf) {
            return true;
        }
        return !isTransformed;
    }

    /**
     * Extended hiring check for untransformed werewolves: requires either
     * {@code CAMOUFLAGE} or {@code GOOD} karma alignment.
     */
    public static boolean canHireHunter(
            boolean isWerewolf,
            boolean isTransformed,
            boolean isCamouflaged,
            KarmaAlignment alignment,
            boolean alreadyHired
    ) {
        if (!canHireHunter(isWerewolf, isTransformed, alreadyHired)) {
            return false;
        }
        if (!isWerewolf) {
            return true;
        }
        return isCamouflaged || alignment == KarmaAlignment.GOOD;
    }

    /**
     * Determines whether a hunter with both melee and ranged weapons should hold the ranged weapon,
     * using a 5–8 block hysteresis band to prevent rapid switching.
     */
    public static boolean shouldUseRangedWeapon(double distance, boolean currentlyRanged) {
        if (distance <= 5.0D) {
            return false;
        }
        if (distance >= 8.0D) {
            return true;
        }
        return currentlyRanged;
    }
}
