package cz.wolfyr.nocturna.core.item;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLEnvironment;

/**
 * In-game guide book for the werewolf survival path.
 */
public class CodexLycanisItem extends Item {

    public CodexLycanisItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide() && FMLEnvironment.getDist() == Dist.CLIENT) {
            ClientOpener.open();
        }
        return InteractionResult.SUCCESS;
    }

    private static final class ClientOpener {
        private static void open() {
            net.minecraft.client.Minecraft.getInstance()
                    .setScreen(new cz.wolfyr.nocturna.client.gui.CodexScreen());
        }
    }
}
