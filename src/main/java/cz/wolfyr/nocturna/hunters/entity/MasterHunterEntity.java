package cz.wolfyr.nocturna.hunters.entity;

import cz.wolfyr.nocturna.core.entity.ModEntities;
import cz.wolfyr.nocturna.core.entity.ThrownDaggerEntity;
import cz.wolfyr.nocturna.core.item.ModItems;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Elite Hunter NPC ({@code nocturna:master_hunter}).
 * Higher health and armor, periodically throws silver daggers at range, cannot be hired.
 */
public class MasterHunterEntity extends HunterEntity {

    private int rangedCooldownTicks = 60;

    public MasterHunterEntity(EntityType<? extends MasterHunterEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected int getVariantCount() {
        return 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return HunterEntity.createAttributes()
                .add(Attributes.MAX_HEALTH, 48.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D)
                .add(Attributes.ATTACK_DAMAGE, 7.0D)
                .add(Attributes.ARMOR, 8.0D);
    }

    @Override
    protected boolean canBeHired() {
        return false;
    }

    @Override
    protected void equipHunterGear(RandomSource random) {
        this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.SILVER_SWORD.get()));
        this.setDropChance(EquipmentSlot.MAINHAND, 0.08F);

        equipArmorSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
        equipArmorSlot(EquipmentSlot.LEGS, new ItemStack(Items.CHAINMAIL_LEGGINGS));
        equipArmorSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide()) {
            return;
        }
        if (rangedCooldownTicks > 0) {
            rangedCooldownTicks--;
            return;
        }
        LivingEntity target = this.getTarget();
        if (target != null && target.isAlive() && this.hasLineOfSight(target)) {
            double distSqr = this.distanceToSqr(target);
            if (distSqr >= 25.0D && distSqr <= 256.0D) {
                throwSilverDagger(target);
                rangedCooldownTicks = 70;
            }
        }
    }

    private void throwSilverDagger(LivingEntity target) {
        ThrownDaggerEntity dagger = new ThrownDaggerEntity(ModEntities.THROWN_DAGGER.get(), this.level());
        dagger.setOwner(this);
        dagger.setPos(this.getX(), this.getEyeY() - 0.1D, this.getZ());
        double dx = target.getX() - this.getX();
        double dy = target.getEyeY() - dagger.getY();
        double dz = target.getZ() - this.getZ();
        dagger.shoot(dx, dy, dz, 1.45F, 2.0F);
        this.level().addFreshEntity(dagger);
        this.playSound(SoundEvents.TRIDENT_THROW.value(), 0.9F, 1.2F);
    }
}
