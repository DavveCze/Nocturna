package cz.wolfyr.nocturna.core.weapon;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Base item class for Nocturna melee weapons carrying {@link WeaponRequirement}
 * and rendering color-coded category, style, and bonus tooltips.
 */
public class NocturnaWeaponItem extends Item {

    private final WeaponRequirement requirement;

    public NocturnaWeaponItem(Properties properties, WeaponRequirement requirement) {
        super(properties);
        this.requirement = requirement;
    }

    public WeaponRequirement getRequirement() {
        return requirement;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (!requirement.canBlock()) {
            return InteractionResult.PASS;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return requirement.canBlock() ? ItemUseAnimation.BLOCK : super.getUseAnimation(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return requirement.canBlock() ? 72000 : 0;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, tooltipDisplay, tooltipAdder, flag);
        for (Component line : WeaponRules.buildTooltipLines(requirement)) {
            tooltipAdder.accept(line);
        }
    }
}
