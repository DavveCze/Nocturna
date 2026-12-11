package cz.wolfyr.nocturna.core.combat;

import cz.wolfyr.nocturna.core.compat.CuriosCompat;
import cz.wolfyr.nocturna.core.item.ModItems;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;

/**
 * Server-authoritative manager for Hunter armor full-set attribute modifiers and Curios ring resolution.
 */
public final class HunterEquipmentService {

    private HunterEquipmentService() {}

    public static boolean isWearingFullHunterScout(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        return HunterEquipmentRules.isFullSet(
                entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.HUNTER_SCOUT_HELMET.get()),
                entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.HUNTER_SCOUT_CHESTPLATE.get()),
                entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.HUNTER_SCOUT_LEGGINGS.get()),
                entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.HUNTER_SCOUT_BOOTS.get())
        );
    }

    public static boolean isWearingFullSilverVanguard(LivingEntity entity) {
        if (entity == null) {
            return false;
        }
        return HunterEquipmentRules.isFullSet(
                entity.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.SILVER_VANGUARD_HELMET.get()),
                entity.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.SILVER_VANGUARD_CHESTPLATE.get()),
                entity.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.SILVER_VANGUARD_LEGGINGS.get()),
                entity.getItemBySlot(EquipmentSlot.FEET).is(ModItems.SILVER_VANGUARD_BOOTS.get())
        );
    }

    /**
     * Synchronizes transient full-set attribute modifiers for Hunter Scout (+8% speed)
     * and Silver Vanguard (+20% knockback resistance). Cleanly removes modifiers when unequipped.
     */
    public static void syncSetBonusModifiers(LivingEntity entity) {
        if (entity == null) {
            return;
        }
        syncTransientModifier(
                entity.getAttribute(Attributes.MOVEMENT_SPEED),
                HunterEquipmentRules.MODIFIER_HUNTER_SCOUT_SPEED,
                HunterEquipmentRules.HUNTER_SCOUT_SPEED_BONUS,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE,
                isWearingFullHunterScout(entity)
        );
        syncTransientModifier(
                entity.getAttribute(Attributes.KNOCKBACK_RESISTANCE),
                HunterEquipmentRules.MODIFIER_SILVER_VANGUARD_KNOCKBACK,
                HunterEquipmentRules.SILVER_VANGUARD_KNOCKBACK_BONUS,
                AttributeModifier.Operation.ADD_VALUE,
                isWearingFullSilverVanguard(entity)
        );
    }

    /**
     * Removes all transient Hunter armor full-set attribute modifiers from {@code entity}.
     */
    public static void removeAllSetBonusModifiers(LivingEntity entity) {
        if (entity == null) {
            return;
        }
        AttributeInstance speed = entity.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(HunterEquipmentRules.MODIFIER_HUNTER_SCOUT_SPEED);
        }
        AttributeInstance kb = entity.getAttribute(Attributes.KNOCKBACK_RESISTANCE);
        if (kb != null) {
            kb.removeModifier(HunterEquipmentRules.MODIFIER_SILVER_VANGUARD_KNOCKBACK);
        }
    }

    /**
     * Resolves whether a Hunter Curios ring is active for {@code player} using single-resolution rules:
     * equipped in Curios when Curios is loaded, or carried in inventory/offhand when Curios is not loaded.
     */
    public static boolean hasActiveRing(Player player, Item ringItem) {
        if (player == null || ringItem == null) {
            return false;
        }
        boolean curiosLoaded = CuriosCompat.isLoaded();
        if (curiosLoaded) {
            return HunterEquipmentRules.isRingActive(true, CuriosCompat.hasEquippedItem(player, ringItem), false);
        }
        return HunterEquipmentRules.isRingActive(false, false, hasItemInInventoryOrOffhand(player, ringItem));
    }

    private static boolean hasItemInInventoryOrOffhand(Player player, Item item) {
        if (player.getOffhandItem().is(item)) {
            return true;
        }
        Inventory inv = player.getInventory();
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            if (inv.getItem(i).is(item)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Applies or removes a single transient modifier on an {@link AttributeInstance} idempotently.
     */
    public static void syncTransientModifier(
            AttributeInstance instance,
            net.minecraft.resources.Identifier modifierId,
            double amount,
            AttributeModifier.Operation operation,
            boolean shouldBeActive
    ) {
        if (instance == null) {
            return;
        }
        HunterEquipmentRules.ModifierAction action =
                HunterEquipmentRules.resolveModifierAction(instance.hasModifier(modifierId), shouldBeActive);
        if (action == HunterEquipmentRules.ModifierAction.ADD) {
            instance.addTransientModifier(new AttributeModifier(modifierId, amount, operation));
        } else if (action == HunterEquipmentRules.ModifierAction.REMOVE) {
            instance.removeModifier(modifierId);
        }
    }
}
