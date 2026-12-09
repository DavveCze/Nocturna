package cz.wolfyr.nocturna.core.combat;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.entity.WildWerewolfEntity;
import cz.wolfyr.nocturna.core.item.WeaponCoatingData;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/**
 * Pure, testable combat rules for silver weaponry against werewolves.
 */
public final class SilverCombatRules {

    private SilverCombatRules() {}

    /**
     * Pure predicate for whether a target is sensitive to silver weaponry.
     */
    public static boolean isSilverSensitiveTarget(boolean isWildWerewolf, boolean hasWerewolfArchetype) {
        return isWildWerewolf || hasWerewolfArchetype;
    }

    /**
     * Shared silver-sensitivity check covering both {@link WildWerewolfEntity} NPCs
     * and players/entities with the werewolf archetype.
     */
    public static boolean isSilverSensitive(@Nullable Entity target) {
        if (target instanceof WildWerewolfEntity) {
            return true;
        }
        if (target instanceof LivingEntity living) {
            return isSilverSensitiveTarget(
                    false,
                    living.getData(ModAttachments.TRANSFORMATION).isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)
            );
        }
        return false;
    }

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

    /**
     * Returns true if the given coating is active and of type {@link WeaponCoatingData.CoatingType#SILVER}.
     */
    public static boolean hasActiveSilverCoating(@Nullable WeaponCoatingData coating) {
        return coating != null
                && coating.isActive()
                && coating.coatingType() == WeaponCoatingData.CoatingType.SILVER;
    }

    public static final float WEIGHTED_STRIKE_MIN_CHARGE = 0.9F;
    public static final float WEIGHTED_STRIKE_DAMAGE_MULTIPLIER = 0.20F;
    public static final float WEIGHTED_STRIKE_DAMAGE_CAP = 4.0F;

    /**
     * Single capped resolution order for silver / coated weapon damage and Hunter Arms bonus.
     * Silver weakness is applied at most once (no double-dipping between innate silver and silver coating).
     * Hunter Arms adds a modest 10% equipment-specific bonus (capped at +3.0F) for daggers/crossbows.
     */
    public static float resolveHunterCombatDamage(
            float incomingDamage,
            boolean targetIsSilverSensitive,
            boolean weaponIsSilver,
            @Nullable WeaponCoatingData coating,
            boolean hasHunterArms,
            boolean isHunterWeapon
    ) {
        return resolveHunterCombatDamage(
                incomingDamage,
                targetIsSilverSensitive,
                weaponIsSilver,
                coating,
                hasHunterArms,
                isHunterWeapon,
                false,
                false,
                0.0F
        );
    }

    /**
     * Single capped resolution order for silver / coated weapon damage, Hunter Arms,
     * and Weighted Strike (A04) on fully charged heavy-weapon attacks.
     */
    public static float resolveHunterCombatDamage(
            float incomingDamage,
            boolean targetIsSilverSensitive,
            boolean weaponIsSilver,
            @Nullable WeaponCoatingData coating,
            boolean hasHunterArms,
            boolean isHunterWeapon,
            boolean hasWeightedStrike,
            boolean isHeavyWeapon,
            float attackStrengthScale
    ) {
        if (incomingDamage <= 0.0F) {
            return incomingDamage;
        }
        boolean effectiveSilver = weaponIsSilver || hasActiveSilverCoating(coating);
        float result = applySilverWeakness(incomingDamage, targetIsSilverSensitive, effectiveSilver);
        if (hasHunterArms && isHunterWeapon) {
            float bonus = Math.min(3.0F, result * 0.10F);
            result += bonus;
        }
        if (hasWeightedStrike && isHeavyWeapon && attackStrengthScale >= WEIGHTED_STRIKE_MIN_CHARGE) {
            float weightedBonus = Math.min(WEIGHTED_STRIKE_DAMAGE_CAP, result * WEIGHTED_STRIKE_DAMAGE_MULTIPLIER);
            result += weightedBonus;
        }
        return result;
    }
}
