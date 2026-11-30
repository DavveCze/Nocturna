package cz.wolfyr.nocturna.core.block;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, NocturnaConstants.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<BuriedStashBlockEntity>> BURIED_STASH =
            BLOCK_ENTITY_TYPES.register("buried_stash",
                    () -> new BlockEntityType<>(BuriedStashBlockEntity::new, ModBlocks.BURIED_STASH.get()));

    private ModBlockEntities() {}
}
