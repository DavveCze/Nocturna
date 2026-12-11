package cz.wolfyr.nocturna.core.item;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;

import java.util.EnumMap;
import java.util.Map;

/**
 * Armor material definitions for Nocturna armor sets using Minecraft 26.1.2 {@link ArmorMaterial}
 * and {@link EquipmentAsset} APIs.
 */
public final class ModArmorMaterials {

    public static final ResourceKey<EquipmentAsset> HUNTER_SCOUT_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter_scout"));

    public static final ResourceKey<EquipmentAsset> SILVER_VANGUARD_ASSET =
            ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "silver_vanguard"));

    /**
     * Hunter Scout Set: light/agile armor between Leather (7) and Iron (15) defense (total 12),
     * with higher durability than Leather (multiplier 11 vs. Leather's 5).
     */
    public static final ArmorMaterial HUNTER_SCOUT = new ArmorMaterial(
            11,
            makeDefense(2, 3, 5, 2, 4),
            14,
            SoundEvents.ARMOR_EQUIP_LEATHER,
            0.0F,
            0.0F,
            ItemTags.REPAIRS_LEATHER_ARMOR,
            HUNTER_SCOUT_ASSET
    );

    /**
     * Silver Vanguard Set: heavy specialist armor between Iron (15) and Diamond (20) defense (total 18),
     * with +1.0 Armor Toughness per piece and silver repairability.
     */
    public static final ArmorMaterial SILVER_VANGUARD = new ArmorMaterial(
            24,
            makeDefense(3, 5, 7, 3, 8),
            12,
            SoundEvents.ARMOR_EQUIP_IRON,
            1.0F,
            0.0F,
            ModItems.SILVER_REPAIR_MATERIALS,
            SILVER_VANGUARD_ASSET
    );

    private static Map<ArmorType, Integer> makeDefense(int boots, int leggings, int chestplate, int helmet, int body) {
        EnumMap<ArmorType, Integer> map = new EnumMap<>(ArmorType.class);
        map.put(ArmorType.BOOTS, boots);
        map.put(ArmorType.LEGGINGS, leggings);
        map.put(ArmorType.CHESTPLATE, chestplate);
        map.put(ArmorType.HELMET, helmet);
        map.put(ArmorType.BODY, body);
        return map;
    }

    private ModArmorMaterials() {}
}
