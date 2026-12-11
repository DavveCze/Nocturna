package cz.wolfyr.nocturna.core.combat;

import net.minecraft.resources.Identifier;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HunterArmorAndRingsTest {

    @Test
    void fullSetRequiresAllFourArmorPieces() {
        assertTrue(HunterEquipmentRules.isFullSet(true, true, true, true));
        assertFalse(HunterEquipmentRules.isFullSet(false, true, true, true));
        assertFalse(HunterEquipmentRules.isFullSet(true, false, true, true));
        assertFalse(HunterEquipmentRules.isFullSet(true, true, false, true));
        assertFalse(HunterEquipmentRules.isFullSet(true, true, true, false));
        assertFalse(HunterEquipmentRules.isFullSet(false, false, false, false));
    }

    @Test
    void silverVanguardDefenseReducesSupernaturalDamageByFifteenPercent() {
        assertEquals(8.5F, HunterEquipmentRules.applySilverVanguardDefense(10.0F, true, true), 0.0001F);
        // Not wearing full set -> unchanged
        assertEquals(10.0F, HunterEquipmentRules.applySilverVanguardDefense(10.0F, false, true), 0.0001F);
        // Attacker not silver-sensitive -> unchanged
        assertEquals(10.0F, HunterEquipmentRules.applySilverVanguardDefense(10.0F, true, false), 0.0001F);
        // Zero / negative damage -> unchanged
        assertEquals(0.0F, HunterEquipmentRules.applySilverVanguardDefense(0.0F, true, true), 0.0001F);
        assertEquals(-2.0F, HunterEquipmentRules.applySilverVanguardDefense(-2.0F, true, true), 0.0001F);
    }

    @Test
    void ringSingleResolutionPreventsDoubleStacking() {
        // Curios loaded: equipped in Curios activates once regardless of inventory copies
        assertTrue(HunterEquipmentRules.isRingActive(true, true, false));
        assertTrue(HunterEquipmentRules.isRingActive(true, true, true));
        // Curios loaded: carrying in inventory without equipping in Curios does NOT activate
        assertFalse(HunterEquipmentRules.isRingActive(true, false, true));
        assertFalse(HunterEquipmentRules.isRingActive(true, false, false));

        // Curios not loaded: fallback to carrying in inventory/offhand (single-resolution)
        assertTrue(HunterEquipmentRules.isRingActive(false, false, true));
        assertTrue(HunterEquipmentRules.isRingActive(false, true, true));
        assertFalse(HunterEquipmentRules.isRingActive(false, false, false));
        assertFalse(HunterEquipmentRules.isRingActive(false, true, false));
    }

    @Test
    void silverWardRingReducesPoisonAndWitherDamageOnce() {
        assertEquals(8.5F, HunterEquipmentRules.applySilverWardRingReduction(10.0F, true, true), 0.0001F);
        // Non-toxin damage -> unchanged
        assertEquals(10.0F, HunterEquipmentRules.applySilverWardRingReduction(10.0F, true, false), 0.0001F);
        // Ring inactive -> unchanged
        assertEquals(10.0F, HunterEquipmentRules.applySilverWardRingReduction(10.0F, false, true), 0.0001F);
        // Zero / negative -> unchanged
        assertEquals(0.0F, HunterEquipmentRules.applySilverWardRingReduction(0.0F, true, true), 0.0001F);
    }

    @Test
    void huntersSignetAppliesCappedTenPercentMeleeBonusVsSilverSensitive() {
        // Uncapped: 10.0 + 10% = 11.0
        assertEquals(11.0F, HunterEquipmentRules.applyHuntersSignetMeleeBonus(10.0F, true, true, true), 0.0001F);
        // Capped at +2.5F: 40.0 + min(2.5, 4.0) = 42.5
        assertEquals(42.5F, HunterEquipmentRules.applyHuntersSignetMeleeBonus(40.0F, true, true, true), 0.0001F);
        // Ranged / non-direct attack -> unchanged
        assertEquals(10.0F, HunterEquipmentRules.applyHuntersSignetMeleeBonus(10.0F, true, false, true), 0.0001F);
        // Non-silver-sensitive target -> unchanged
        assertEquals(10.0F, HunterEquipmentRules.applyHuntersSignetMeleeBonus(10.0F, true, true, false), 0.0001F);
        // Ring inactive -> unchanged
        assertEquals(10.0F, HunterEquipmentRules.applyHuntersSignetMeleeBonus(10.0F, false, true, true), 0.0001F);
        // Zero / negative -> unchanged
        assertEquals(0.0F, HunterEquipmentRules.applyHuntersSignetMeleeBonus(0.0F, true, true, true), 0.0001F);
    }

    @Test
    void setBonusAttributeModifiersApplyIdempotentlyAndRemoveCleanly() {
        Map<Identifier, Double> activeModifiers = new HashMap<>();

        // Equip full Hunter Scout set (+8% speed)
        var action1 = HunterEquipmentRules.resolveModifierAction(
                activeModifiers.containsKey(HunterEquipmentRules.MODIFIER_HUNTER_SCOUT_SPEED),
                HunterEquipmentRules.isFullSet(true, true, true, true)
        );
        assertEquals(HunterEquipmentRules.ModifierAction.ADD, action1);
        activeModifiers.put(HunterEquipmentRules.MODIFIER_HUNTER_SCOUT_SPEED, HunterEquipmentRules.HUNTER_SCOUT_SPEED_BONUS);

        // Repeated sync while still wearing full set -> NONE (no duplicate/re-add)
        var action2 = HunterEquipmentRules.resolveModifierAction(
                activeModifiers.containsKey(HunterEquipmentRules.MODIFIER_HUNTER_SCOUT_SPEED),
                HunterEquipmentRules.isFullSet(true, true, true, true)
        );
        assertEquals(HunterEquipmentRules.ModifierAction.NONE, action2);
        assertEquals(0.08D, activeModifiers.get(HunterEquipmentRules.MODIFIER_HUNTER_SCOUT_SPEED), 0.00001D);

        // Unequip boots -> REMOVE
        var action3 = HunterEquipmentRules.resolveModifierAction(
                activeModifiers.containsKey(HunterEquipmentRules.MODIFIER_HUNTER_SCOUT_SPEED),
                HunterEquipmentRules.isFullSet(true, true, true, false)
        );
        assertEquals(HunterEquipmentRules.ModifierAction.REMOVE, action3);
        activeModifiers.remove(HunterEquipmentRules.MODIFIER_HUNTER_SCOUT_SPEED);
        assertFalse(activeModifiers.containsKey(HunterEquipmentRules.MODIFIER_HUNTER_SCOUT_SPEED));

        // Repeated sync while unequipped -> NONE
        assertEquals(
                HunterEquipmentRules.ModifierAction.NONE,
                HunterEquipmentRules.resolveModifierAction(false, false)
        );

        // Silver Vanguard full set (+20% knockback resistance) equip & clean removal
        var vgAdd = HunterEquipmentRules.resolveModifierAction(
                activeModifiers.containsKey(HunterEquipmentRules.MODIFIER_SILVER_VANGUARD_KNOCKBACK),
                HunterEquipmentRules.isFullSet(true, true, true, true)
        );
        assertEquals(HunterEquipmentRules.ModifierAction.ADD, vgAdd);
        activeModifiers.put(HunterEquipmentRules.MODIFIER_SILVER_VANGUARD_KNOCKBACK, HunterEquipmentRules.SILVER_VANGUARD_KNOCKBACK_BONUS);
        assertEquals(0.20D, activeModifiers.get(HunterEquipmentRules.MODIFIER_SILVER_VANGUARD_KNOCKBACK), 0.00001D);

        var vgRemove = HunterEquipmentRules.resolveModifierAction(
                activeModifiers.containsKey(HunterEquipmentRules.MODIFIER_SILVER_VANGUARD_KNOCKBACK),
                HunterEquipmentRules.isFullSet(false, true, true, true)
        );
        assertEquals(HunterEquipmentRules.ModifierAction.REMOVE, vgRemove);
        activeModifiers.remove(HunterEquipmentRules.MODIFIER_SILVER_VANGUARD_KNOCKBACK);
        assertTrue(activeModifiers.isEmpty());
    }
}
