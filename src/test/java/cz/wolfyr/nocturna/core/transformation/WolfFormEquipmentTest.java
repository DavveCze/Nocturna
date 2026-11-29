package cz.wolfyr.nocturna.core.transformation;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.world.entity.EquipmentSlot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WolfFormEquipmentTest {

    @Test
    void wolfArmorAllowedInChestDuringWolfForm() {
        assertTrue(TransformationRules.isArmorAllowedInForm(
                NocturnaConstants.FORM_WEREWOLF_WOLF, EquipmentSlot.CHEST, true
        ));
    }

    @Test
    void wolfArmorDisallowedInOtherSlotsDuringWolfForm() {
        assertFalse(TransformationRules.isArmorAllowedInForm(
                NocturnaConstants.FORM_WEREWOLF_WOLF, EquipmentSlot.HEAD, true
        ));
        assertFalse(TransformationRules.isArmorAllowedInForm(
                NocturnaConstants.FORM_WEREWOLF_WOLF, EquipmentSlot.LEGS, true
        ));
        assertFalse(TransformationRules.isArmorAllowedInForm(
                NocturnaConstants.FORM_WEREWOLF_WOLF, EquipmentSlot.FEET, true
        ));
    }

    @Test
    void humanArmorDisallowedInWolfFormAndDireForm() {
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
        }) {
            assertFalse(TransformationRules.isArmorAllowedInForm(
                    NocturnaConstants.FORM_WEREWOLF_WOLF, slot, false
            ));
            assertFalse(TransformationRules.isArmorAllowedInForm(
                    NocturnaConstants.FORM_WEREWOLF_DIRE, slot, false
            ));
        }
        assertFalse(TransformationRules.isArmorAllowedInForm(
                NocturnaConstants.FORM_WEREWOLF_DIRE, EquipmentSlot.CHEST, true
        ));
    }

    @Test
    void wolfArmorUnequippedWhenLeavingWolfForm() {
        assertTrue(TransformationRules.shouldUnEquipWolfArmorOnFormChange(
                NocturnaConstants.FORM_WEREWOLF_WOLF, NocturnaConstants.FORM_HUMAN
        ));
        assertTrue(TransformationRules.shouldUnEquipWolfArmorOnFormChange(
                NocturnaConstants.FORM_WEREWOLF_WOLF, NocturnaConstants.FORM_WEREWOLF_DIRE
        ));
        assertFalse(TransformationRules.shouldUnEquipWolfArmorOnFormChange(
                NocturnaConstants.FORM_WEREWOLF_WOLF, NocturnaConstants.FORM_WEREWOLF_WOLF
        ));
        assertFalse(TransformationRules.shouldUnEquipWolfArmorOnFormChange(
                NocturnaConstants.FORM_HUMAN, NocturnaConstants.FORM_WEREWOLF_WOLF
        ));
    }
}
