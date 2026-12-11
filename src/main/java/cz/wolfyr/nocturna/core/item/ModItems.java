package cz.wolfyr.nocturna.core.item;

import cz.wolfyr.nocturna.core.block.ModBlocks;
import cz.wolfyr.nocturna.core.entity.ModEntities;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.core.weapon.NocturnaWeaponItem;
import cz.wolfyr.nocturna.core.weapon.WeaponRequirement;
import cz.wolfyr.nocturna.core.weapon.WeaponStyle;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NocturnaConstants.MODID);

    public static final TagKey<Item> SILVER_REPAIR_MATERIALS =
            ItemTags.create(NocturnaConstants.TAG_SILVER_REPAIR_MATERIALS);
    public static final TagKey<Item> SILVER_WEAPONS =
            ItemTags.create(NocturnaConstants.TAG_SILVER_WEAPONS);

    public static final ToolMaterial SILVER_TOOL_MATERIAL = new ToolMaterial(
            BlockTags.INCORRECT_FOR_IRON_TOOL,
            220,
            7.0F,
            2.0F,
            20,
            SILVER_REPAIR_MATERIALS
    );

    public static final DeferredItem<BandageItem> BANDAGE = ITEMS.registerItem(
            "bandage",
            BandageItem::new,
            properties -> properties.stacksTo(16)
    );

    public static final DeferredItem<MoonPendantItem> MOON_PENDANT = ITEMS.registerItem(
            "moon_pendant",
            MoonPendantItem::new,
            properties -> properties.stacksTo(1)
    );

    // Werewolf survival progression items
    public static final DeferredItem<Item> WOLF_FUR = ITEMS.registerSimpleItem("wolf_fur");
    public static final DeferredItem<Item> WOLF_HEART = ITEMS.registerSimpleItem("wolf_heart");

    public static final DeferredItem<ElixirDeLycanisItem> ELIXIR_DE_LYCANIS = ITEMS.registerItem(
            "elixir_de_lycanis",
            ElixirDeLycanisItem::new,
            properties -> properties.stacksTo(1)
    );

    public static final DeferredItem<CodexLycanisItem> CODEX_LYCANIS = ITEMS.registerItem(
            "codex_lycanis",
            CodexLycanisItem::new,
            properties -> properties.stacksTo(1)
    );

    // Silver blocks
    public static final DeferredItem<BlockItem> SILVER_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.SILVER_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_SILVER_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.DEEPSLATE_SILVER_ORE);
    public static final DeferredItem<BlockItem> SILVER_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.SILVER_BLOCK);

    // Silver materials
    public static final DeferredItem<Item> RAW_SILVER = ITEMS.registerSimpleItem("raw_silver");
    public static final DeferredItem<Item> SILVER_INGOT = ITEMS.registerSimpleItem("silver_ingot");
    public static final DeferredItem<Item> SILVER_NUGGET = ITEMS.registerSimpleItem("silver_nugget");

    // Shared Hunter crafting components
    public static final DeferredItem<Item> REINFORCED_HAFT = ITEMS.registerSimpleItem("reinforced_haft");
    public static final DeferredItem<Item> FORGED_BLADE_BLANK = ITEMS.registerSimpleItem("forged_blade_blank");
    public static final DeferredItem<Item> SILVER_BINDING = ITEMS.registerSimpleItem("silver_binding");

    // Hunter Scout Armor Set
    public static final DeferredItem<Item> HUNTER_SCOUT_HELMET = ITEMS.registerItem(
            "hunter_scout_helmet",
            Item::new,
            properties -> properties.humanoidArmor(ModArmorMaterials.HUNTER_SCOUT, ArmorType.HELMET)
    );
    public static final DeferredItem<Item> HUNTER_SCOUT_CHESTPLATE = ITEMS.registerItem(
            "hunter_scout_chestplate",
            Item::new,
            properties -> properties.humanoidArmor(ModArmorMaterials.HUNTER_SCOUT, ArmorType.CHESTPLATE)
    );
    public static final DeferredItem<Item> HUNTER_SCOUT_LEGGINGS = ITEMS.registerItem(
            "hunter_scout_leggings",
            Item::new,
            properties -> properties.humanoidArmor(ModArmorMaterials.HUNTER_SCOUT, ArmorType.LEGGINGS)
    );
    public static final DeferredItem<Item> HUNTER_SCOUT_BOOTS = ITEMS.registerItem(
            "hunter_scout_boots",
            Item::new,
            properties -> properties.humanoidArmor(ModArmorMaterials.HUNTER_SCOUT, ArmorType.BOOTS)
    );

    // Silver Vanguard Armor Set
    public static final DeferredItem<Item> SILVER_VANGUARD_HELMET = ITEMS.registerItem(
            "silver_vanguard_helmet",
            Item::new,
            properties -> properties.humanoidArmor(ModArmorMaterials.SILVER_VANGUARD, ArmorType.HELMET)
    );
    public static final DeferredItem<Item> SILVER_VANGUARD_CHESTPLATE = ITEMS.registerItem(
            "silver_vanguard_chestplate",
            Item::new,
            properties -> properties.humanoidArmor(ModArmorMaterials.SILVER_VANGUARD, ArmorType.CHESTPLATE)
    );
    public static final DeferredItem<Item> SILVER_VANGUARD_LEGGINGS = ITEMS.registerItem(
            "silver_vanguard_leggings",
            Item::new,
            properties -> properties.humanoidArmor(ModArmorMaterials.SILVER_VANGUARD, ArmorType.LEGGINGS)
    );
    public static final DeferredItem<Item> SILVER_VANGUARD_BOOTS = ITEMS.registerItem(
            "silver_vanguard_boots",
            Item::new,
            properties -> properties.humanoidArmor(ModArmorMaterials.SILVER_VANGUARD, ArmorType.BOOTS)
    );

    // Hunter Curios Rings
    public static final DeferredItem<Item> SILVER_WARD_RING = ITEMS.registerItem(
            "silver_ward_ring",
            Item::new,
            properties -> properties.stacksTo(1)
    );
    public static final DeferredItem<Item> HUNTERS_SIGNET = ITEMS.registerItem(
            "hunters_signet",
            Item::new,
            properties -> properties.stacksTo(1)
    );

    // Silver weapons
    public static final DeferredItem<Item> SILVER_SWORD = ITEMS.registerItem(
            "silver_sword",
            Item::new,
            properties -> SILVER_TOOL_MATERIAL.applySwordProperties(properties, 3.0F, -2.4F)
    );

    public static final DeferredItem<DaggerItem> SILVER_DAGGER = ITEMS.registerItem(
            "silver_dagger",
            DaggerItem::new,
            properties -> SILVER_TOOL_MATERIAL.applySwordProperties(properties, 1.0F, -1.8F)
    );

    public static final DeferredItem<SilverArrowItem> SILVER_ARROW = ITEMS.registerItem(
            "silver_arrow",
            SilverArrowItem::new
    );

    // Universal melee weapons
    public static final DeferredItem<NocturnaWeaponItem> IRON_WIDE_SWORD = ITEMS.registerItem(
            "iron_wide_sword",
            props -> new NocturnaWeaponItem(props, WeaponRequirement.universal(WeaponStyle.HEAVY, false)),
            properties -> ToolMaterial.IRON.applySwordProperties(properties, 4.5F, -2.7F)
    );

    public static final DeferredItem<NocturnaWeaponItem> SILVER_WIDE_SWORD = ITEMS.registerItem(
            "silver_wide_sword",
            props -> new NocturnaWeaponItem(props, WeaponRequirement.universal(WeaponStyle.HEAVY, true)),
            properties -> SILVER_TOOL_MATERIAL.applySwordProperties(properties, 4.0F, -2.7F).durability(188)
    );

    public static final DeferredItem<NocturnaWeaponItem> IRON_TWO_HANDED_SWORD = ITEMS.registerItem(
            "iron_two_handed_sword",
            props -> new NocturnaWeaponItem(props, WeaponRequirement.universalBlocking(WeaponStyle.TWO_HANDED, false, 18.0F, 4)),
            properties -> ToolMaterial.IRON.applySwordProperties(properties, 6.5F, -3.0F)
    );

    public static final DeferredItem<NocturnaWeaponItem> SILVER_TWO_HANDED_SWORD = ITEMS.registerItem(
            "silver_two_handed_sword",
            props -> new NocturnaWeaponItem(props, WeaponRequirement.universalBlocking(WeaponStyle.TWO_HANDED, true, 18.0F, 4)),
            properties -> SILVER_TOOL_MATERIAL.applySwordProperties(properties, 6.0F, -3.0F).durability(188)
    );

    // Hunter-exclusive melee weapons
    private static final Identifier NODACHI_REACH_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "nodachi_reach");

    public static final DeferredItem<NocturnaWeaponItem> IRON_NODACHI = ITEMS.registerItem(
            "iron_nodachi",
            props -> new NocturnaWeaponItem(props, WeaponRequirement.hunter(WeaponStyle.LIGHT, false, 0.25F, false, 0.0F, 1.0F, 12.0F, 3)),
            properties -> withReachBonus(ToolMaterial.IRON.applySwordProperties(properties, 3.0F, -2.2F), 0.5D)
    );

    public static final DeferredItem<NocturnaWeaponItem> SILVER_NODACHI = ITEMS.registerItem(
            "silver_nodachi",
            props -> new NocturnaWeaponItem(props, WeaponRequirement.hunter(WeaponStyle.LIGHT, true, 0.25F, false, 0.0F, 1.0F, 12.0F, 3)),
            properties -> withReachBonus(SILVER_TOOL_MATERIAL.applySwordProperties(properties, 2.5F, -2.2F).durability(188), 0.5D)
    );

    public static final DeferredItem<NocturnaWeaponItem> IRON_DOUBLE_AXE = ITEMS.registerItem(
            "iron_double_axe",
            props -> new NocturnaWeaponItem(props, WeaponRequirement.hunter(WeaponStyle.TWO_HANDED, false, 0.0F, true, 0.0F, 1.0F, 20.0F, 3)),
            properties -> ToolMaterial.IRON.applySwordProperties(properties, 7.0F, -3.05F)
    );

    public static final DeferredItem<NocturnaWeaponItem> SILVER_DOUBLE_AXE = ITEMS.registerItem(
            "silver_double_axe",
            props -> new NocturnaWeaponItem(props, WeaponRequirement.hunter(WeaponStyle.TWO_HANDED, true, 0.0F, true, 0.0F, 1.0F, 20.0F, 3)),
            properties -> SILVER_TOOL_MATERIAL.applySwordProperties(properties, 6.5F, -3.05F).durability(188)
    );

    public static final DeferredItem<NocturnaWeaponItem> IRON_WAR_HAMMER = ITEMS.registerItem(
            "iron_war_hammer",
            props -> new NocturnaWeaponItem(props, WeaponRequirement.hunter(WeaponStyle.TWO_HANDED, false, 0.0F, false, 1.4F, 1.0F, 28.0F, 5)),
            properties -> ToolMaterial.IRON.applySwordProperties(properties, 8.5F, -3.2F)
    );

    public static final DeferredItem<NocturnaWeaponItem> SILVER_WAR_HAMMER = ITEMS.registerItem(
            "silver_war_hammer",
            props -> new NocturnaWeaponItem(props, WeaponRequirement.hunter(WeaponStyle.TWO_HANDED, true, 0.0F, false, 1.4F, 1.0F, 28.0F, 5)),
            properties -> SILVER_TOOL_MATERIAL.applySwordProperties(properties, 8.0F, -3.2F).durability(188)
    );

    public static final DeferredItem<NocturnaWeaponItem> IRON_FIST_BOXER = ITEMS.registerItem(
            "iron_fist_boxer",
            props -> new NocturnaWeaponItem(props, WeaponRequirement.hunter(WeaponStyle.LIGHT, false, 0.0F, false, 0.0F, 3.0F, 0.0F, 0)),
            properties -> ToolMaterial.IRON.applySwordProperties(properties, 1.0F, -1.4F)
    );

    public static final DeferredItem<NocturnaWeaponItem> SILVER_FIST_BOXER = ITEMS.registerItem(
            "silver_fist_boxer",
            props -> new NocturnaWeaponItem(props, WeaponRequirement.hunter(WeaponStyle.LIGHT, true, 0.0F, false, 0.0F, 3.0F, 0.0F, 0)),
            properties -> SILVER_TOOL_MATERIAL.applySwordProperties(properties, 0.5F, -1.4F).durability(188)
    );

    private static Item.Properties withReachBonus(Item.Properties properties, double bonus) {
        return properties.attributes(ItemAttributeModifiers.builder()
                .add(
                        Attributes.ENTITY_INTERACTION_RANGE,
                        new AttributeModifier(NODACHI_REACH_MODIFIER_ID, bonus, AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND
                )
                .build());
    }

    public static final DeferredItem<SpawnEggItem> WILD_WEREWOLF_SPAWN_EGG = ITEMS.registerItem(
            "wild_werewolf_spawn_egg",
            SpawnEggItem::new,
            properties -> properties.spawnEgg(ModEntities.WILD_WEREWOLF.get())
    );

    public static final DeferredItem<SpawnEggItem> HUNTER_SPAWN_EGG = ITEMS.registerItem(
            "hunter_spawn_egg",
            SpawnEggItem::new,
            properties -> properties.spawnEgg(ModEntities.HUNTER.get())
    );

    public static final DeferredItem<SpawnEggItem> MASTER_HUNTER_SPAWN_EGG = ITEMS.registerItem(
            "master_hunter_spawn_egg",
            SpawnEggItem::new,
            properties -> properties.spawnEgg(ModEntities.MASTER_HUNTER.get())
    );

    public static final DeferredItem<SpawnEggItem> CAMP_LEADER_SPAWN_EGG = ITEMS.registerItem(
            "camp_leader_spawn_egg",
            SpawnEggItem::new,
            properties -> properties.spawnEgg(ModEntities.CAMP_LEADER.get())
    );

    private ModItems() {}
}
