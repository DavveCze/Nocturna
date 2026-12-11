package cz.wolfyr.nocturna.core.combat;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;

/**
 * Pure, unit-testable rules for Hunter armor full-set bonuses and Hunter Curios rings.
 */
public final class HunterEquipmentRules {

    public static final Identifier MODIFIER_HUNTER_SCOUT_SPEED =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter_scout_set_speed");
    public static final Identifier MODIFIER_SILVER_VANGUARD_KNOCKBACK =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "silver_vanguard_set_knockback");

    /** +8% movement speed while wearing all 4 Hunter Scout pieces. */
    public static final double HUNTER_SCOUT_SPEED_BONUS = 0.08D;

    /** +20% knockback resistance while wearing all 4 Silver Vanguard pieces. */
    public static final double SILVER_VANGUARD_KNOCKBACK_BONUS = 0.20D;

    /** -15% incoming damage from silver-sensitive supernatural foes while wearing full Silver Vanguard. */
    public static final float SILVER_VANGUARD_SUPERNATURAL_DAMAGE_MULTIPLIER = 0.85F;

    /** -15% incoming Poison or Wither damage while Silver Ward Ring is active. */
    public static final float SILVER_WARD_RING_TOXIN_DAMAGE_MULTIPLIER = 0.85F;

    /** +10% melee damage vs. silver-sensitive supernatural targets while Hunter's Signet is active, capped at +2.5F. */
    public static final float HUNTERS_SIGNET_MELEE_BONUS_RATIO = 0.10F;
    public static final float HUNTERS_SIGNET_MELEE_BONUS_CAP = 2.5F;

    public enum ModifierAction {
        ADD,
        REMOVE,
        NONE
    }

    private HunterEquipmentRules() {}

    /**
     * Determines the idempotent transition for a transient set-bonus attribute modifier.
     */
    public static ModifierAction resolveModifierAction(boolean currentlyPresent, boolean shouldBeActive) {
        if (shouldBeActive && !currentlyPresent) {
            return ModifierAction.ADD;
        }
        if (!shouldBeActive && currentlyPresent) {
            return ModifierAction.REMOVE;
        }
        return ModifierAction.NONE;
    }

    /**
     * Returns {@code true} only when all four armor slots belong to the required armor set.
     */
    public static boolean isFullSet(boolean hasHead, boolean hasChest, boolean hasLegs, boolean hasFeet) {
        return hasHead && hasChest && hasLegs && hasFeet;
    }

    /**
     * Single-resolution ring activation rule (no double-stacking):
     * <ul>
     *   <li>When Curios is loaded, the ring must be equipped in a Curios slot (carrying extra copies in inventory does not stack or activate).</li>
     *   <li>When Curios is not loaded, carrying at least one copy in inventory/offhand activates the effect once.</li>
     * </ul>
     */
    public static boolean isRingActive(boolean curiosLoaded, boolean equippedInCurios, boolean carriedInInventory) {
        return curiosLoaded ? equippedInCurios : carriedInInventory;
    }

    /**
     * Applies the Silver Vanguard full-set defensive reduction (-15%) against silver-sensitive supernatural attackers.
     */
    public static float applySilverVanguardDefense(
            float incomingDamage,
            boolean wearingFullSilverVanguard,
            boolean attackerIsSilverSensitive
    ) {
        if (incomingDamage <= 0.0F) {
            return incomingDamage;
        }
        if (wearingFullSilverVanguard && attackerIsSilverSensitive) {
            return incomingDamage * SILVER_VANGUARD_SUPERNATURAL_DAMAGE_MULTIPLIER;
        }
        return incomingDamage;
    }

    /**
     * Applies the Silver Ward Ring reduction (-15%) against Poison or Wither damage.
     */
    public static float applySilverWardRingReduction(
            float incomingDamage,
            boolean ringActive,
            boolean isPoisonOrWither
    ) {
        if (incomingDamage <= 0.0F) {
            return incomingDamage;
        }
        if (ringActive && isPoisonOrWither) {
            return incomingDamage * SILVER_WARD_RING_TOXIN_DAMAGE_MULTIPLIER;
        }
        return incomingDamage;
    }

    /**
     * Applies the Hunter's Signet melee damage bonus (+10%, capped at +2.5F) against silver-sensitive targets.
     */
    public static float applyHuntersSignetMeleeBonus(
            float incomingDamage,
            boolean ringActive,
            boolean isMeleeAttack,
            boolean targetIsSilverSensitive
    ) {
        if (incomingDamage <= 0.0F) {
            return incomingDamage;
        }
        if (ringActive && isMeleeAttack && targetIsSilverSensitive) {
            float bonus = Math.min(HUNTERS_SIGNET_MELEE_BONUS_CAP, incomingDamage * HUNTERS_SIGNET_MELEE_BONUS_RATIO);
            return incomingDamage + bonus;
        }
        return incomingDamage;
    }
}
