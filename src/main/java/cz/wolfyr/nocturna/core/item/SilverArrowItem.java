package cz.wolfyr.nocturna.core.item;

import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/**
 * Silver Arrow usable with Vanilla bows and crossbows.
 * Tags the spawned Vanilla {@link Arrow} as silver-tipped so silver weakness applies cleanly
 * on silver-sensitive targets without double-dipping, while preserving {@code nocturna:silver_arrow} pickup.
 */
public class SilverArrowItem extends ArrowItem {

    public static final String KEY_SILVER_ARROW = "nocturna_silver_arrow";

    public SilverArrowItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack itemStack, LivingEntity owner, @Nullable ItemStack firedFromWeapon) {
        Arrow arrow = new Arrow(level, owner, itemStack.copyWithCount(1), firedFromWeapon);
        arrow.getPersistentData().putBoolean(KEY_SILVER_ARROW, true);
        return arrow;
    }

    @Override
    public Projectile asProjectile(Level level, Position position, ItemStack itemStack, Direction direction) {
        Arrow arrow = new Arrow(level, position.x(), position.y(), position.z(), itemStack.copyWithCount(1), null);
        arrow.pickup = AbstractArrow.Pickup.ALLOWED;
        arrow.getPersistentData().putBoolean(KEY_SILVER_ARROW, true);
        return arrow;
    }
}
