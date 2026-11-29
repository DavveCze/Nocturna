package cz.wolfyr.nocturna.core.item;

import cz.wolfyr.nocturna.core.combat.CombatEventHandler;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Fast silver dagger that inflicts or deepens Bleeding on living targets.
 */
public class SilverDaggerItem extends Item {

    public SilverDaggerItem(Properties properties) {
        super(properties);
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.hurtEnemy(stack, target, attacker);
        if (!target.level().isClientSide()) {
            CombatEventHandler.applyOrDeepenBleeding(target);
        }
    }
}
