package cz.wolfyr.nocturna.core.combat;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;

/**
 * Pure, testable combat rules for silver weaponry against werewolves.
 */
public final class SilverCombatRules {

    private SilverCombatRules() {}

    /**
     * Computes incoming damage after applying werewolf silver weakness.
     *
     * @param incomingDamage   the base incoming damage
     * @param targetIsWerewolf whether the target has the werewolf archetype
     * @param weaponIsSilver   whether the attacking weapon is in {@code nocturna:silver_weapons}
     * @return the adjusted damage (multiplied by {@link NocturnaConstants#WEREWOLF_SILVER_DAMAGE_MULTIPLIER} if applicable)
     */
    public static float applySilverWeakness(float incomingDamage, boolean targetIsWerewolf, boolean weaponIsSilver) {
        if (incomingDamage <= 0.0F) {
            return incomingDamage;
        }
        if (targetIsWerewolf && weaponIsSilver) {
            return incomingDamage * NocturnaConstants.WEREWOLF_SILVER_DAMAGE_MULTIPLIER;
        }
        return incomingDamage;
    }
}
