package cz.wolfyr.nocturna.core.transformation;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;

/**
 * Pure, testable rules for werewolf transformation control, full moon compulsion,
 * armor stripping damage, and full moon XP bonus.
 */
public final class TransformationRules {

    private TransformationRules() {}

    /**
     * Evaluates whether a werewolf can manually toggle their form via keybind (J / G).
     */
    public static boolean canManualTransform(
            boolean isCreative,
            int level,
            boolean isNight,
            boolean hasVoluntaryShapeshifter,
            boolean hasPendantGrant
    ) {
        if (isCreative) {
            return true;
        }
        if (hasVoluntaryShapeshifter || hasPendantGrant) {
            return true;
        }
        return level >= 5 && isNight;
    }

    /**
     * Evaluates whether the player should be forced into wolf_form due to a full moon.
     */
    public static boolean shouldForceFullMoonTransform(
            boolean isCreative,
            boolean isFullMoonNight,
            boolean hasVoluntaryShapeshifter,
            boolean hasMoonServant,
            boolean isSuppressedThisDay
    ) {
        if (isCreative || !isFullMoonNight) {
            return false;
        }
        if (hasVoluntaryShapeshifter || hasMoonServant || isSuppressedThisDay) {
            return false;
        }
        return true;
    }

    /**
     * Evaluates whether the Moon Servant tax (Weakness I + Hunger I) applies in human form
     * during a full moon night.
     */
    public static boolean shouldApplyMoonServantTax(
            boolean isCreative,
            boolean isFullMoonNight,
            boolean isHumanForm,
            boolean hasMoonServant,
            boolean hasVoluntaryShapeshifter
    ) {
        if (isCreative || !isFullMoonNight || !isHumanForm) {
            return false;
        }
        return hasMoonServant && !hasVoluntaryShapeshifter;
    }

    /**
     * Calculates durability damage (~5% of max durability, minimum 1) when armor is stripped
     * during transformation.
     */
    public static int calculateArmorStripDamage(int maxDamage) {
        if (maxDamage <= 0) {
            return 0;
        }
        return Math.max(1, (int) Math.round(maxDamage * 0.05));
    }

    /**
     * Calculates total XP awarded for killing a hostile mob, adding +50% when transformed
     * during a full moon night.
     */
    public static int calculateFullMoonXp(int baseXp, boolean isTransformed, boolean isFullMoonNight) {
        if (baseXp <= 0) {
            return 0;
        }
        if (isTransformed && isFullMoonNight) {
            return (int) Math.round(baseXp * 1.5);
        }
        return baseXp;
    }

    /**
     * Evaluates whether an armor item in the given slot is allowed in the specified form.
     * Human form allows all armor; Wolf_form allows only wolf_form_armor in CHEST;
     * Dire_form disallows all armor.
     */
    public static boolean isArmorAllowedInForm(Identifier form, EquipmentSlot slot, boolean isWolfFormArmor) {
        if (form == null || NocturnaConstants.FORM_HUMAN.equals(form)) {
            return true;
        }
        if (NocturnaConstants.FORM_WEREWOLF_WOLF.equals(form)) {
            return slot == EquipmentSlot.CHEST && isWolfFormArmor;
        }
        return false;
    }

    /**
     * Evaluates whether equipped wolf_armor should be automatically unequipped (without durability penalty)
     * when transitioning from {@code fromForm} to {@code toForm}.
     */
    public static boolean shouldUnEquipWolfArmorOnFormChange(Identifier fromForm, Identifier toForm) {
        return NocturnaConstants.FORM_WEREWOLF_WOLF.equals(fromForm)
                && !NocturnaConstants.FORM_WEREWOLF_WOLF.equals(toForm);
    }
}
