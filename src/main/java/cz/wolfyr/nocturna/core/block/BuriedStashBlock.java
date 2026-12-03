package cz.wolfyr.nocturna.core.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Natural-looking buried stash block that opens a 9-slot container
 * and drops all stored items when broken.
 */
public class BuriedStashBlock extends BaseEntityBlock {
    public static final MapCodec<BuriedStashBlock> CODEC = simpleCodec(BuriedStashBlock::new);

    public BuriedStashBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BuriedStashBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (level.getBlockEntity(pos) instanceof BuriedStashBlockEntity stash) {
            if (!stash.canAccess(player)) {
                if (player instanceof net.minecraft.server.level.ServerPlayer sp) {
                    sp.sendSystemMessage(
                            net.minecraft.network.chat.Component.translatable("message.nocturna.bury_access_denied"), true);
                }
                return InteractionResult.FAIL;
            }
            player.openMenu(stash);
        }
        return InteractionResult.CONSUME;
    }
}
