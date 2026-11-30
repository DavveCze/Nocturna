package cz.wolfyr.nocturna.core.item;

import cz.wolfyr.nocturna.core.block.ModBlocks;
import cz.wolfyr.nocturna.core.entity.ModEntities;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.ToolMaterial;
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
