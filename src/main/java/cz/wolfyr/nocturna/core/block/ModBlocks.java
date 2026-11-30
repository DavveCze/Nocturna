package cz.wolfyr.nocturna.core.block;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(NocturnaConstants.MODID);

    public static final DeferredBlock<DropExperienceBlock> SILVER_ORE = BLOCKS.registerBlock(
            "silver_ore",
            props -> new DropExperienceBlock(UniformInt.of(0, 2), props),
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.STONE)
                    .requiresCorrectToolForDrops()
                    .strength(3.0F, 3.0F)
                    .sound(SoundType.STONE)
    );

    public static final DeferredBlock<DropExperienceBlock> DEEPSLATE_SILVER_ORE = BLOCKS.registerBlock(
            "deepslate_silver_ore",
            props -> new DropExperienceBlock(UniformInt.of(0, 2), props),
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DEEPSLATE)
                    .requiresCorrectToolForDrops()
                    .strength(4.5F, 3.0F)
                    .sound(SoundType.DEEPSLATE)
    );

    public static final DeferredBlock<Block> SILVER_BLOCK = BLOCKS.registerSimpleBlock(
            "silver_block",
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.METAL)
                    .requiresCorrectToolForDrops()
                    .strength(5.0F, 6.0F)
                    .sound(SoundType.METAL)
    );

    public static final DeferredBlock<BuriedStashBlock> BURIED_STASH = BLOCKS.registerBlock(
            "buried_stash",
            BuriedStashBlock::new,
            () -> BlockBehaviour.Properties.of()
                    .mapColor(MapColor.DIRT)
                    .strength(0.6F)
                    .sound(SoundType.GRAVEL)
    );

    private ModBlocks() {}
}
