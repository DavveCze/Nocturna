package cz.wolfyr.nocturna.hunters.entity;

import cz.wolfyr.nocturna.core.item.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Hunter Camp mini-boss ({@code nocturna:camp_leader}).
 * High health, strong silver gear, and rallies nearby {@link HunterEntity} allies in combat.
 */
public class CampLeaderEntity extends HunterEntity {

    private int rallyCooldownTicks = 0;

    public CampLeaderEntity(EntityType<? extends CampLeaderEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected int getVariantCount() {
        return 8;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return HunterEntity.createAttributes()
                .add(Attributes.MAX_HEALTH, 80.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.31D)
                .add(Attributes.ATTACK_DAMAGE, 9.0D)
                .add(Attributes.ARMOR, 10.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.35D)
                .add(Attributes.SCALE, 1.15D);
    }

    @Override
    protected boolean canBeHired() {
        return false;
    }

    @Override
    protected void equipHunterGear(RandomSource random) {
        this.rangedWeapon = ItemStack.EMPTY;
        if (random.nextBoolean()) {
            // Tank Velitel: enchanted stříbrné válečné kladivo
            this.meleeWeapon = withGlint(new ItemStack(ModItems.SILVER_WAR_HAMMER.get()));
            this.setItemSlot(EquipmentSlot.MAINHAND, this.meleeWeapon.copy());
            this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        } else {
            // Berserker Velitel: enchanted stříbrný obouruční meč
            this.meleeWeapon = withGlint(new ItemStack(ModItems.SILVER_TWO_HANDED_SWORD.get()));
            this.setItemSlot(EquipmentSlot.MAINHAND, this.meleeWeapon.copy());
            this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
        }
        this.setDropChance(EquipmentSlot.MAINHAND, 0.08F);
        this.setDropChance(EquipmentSlot.OFFHAND, 0.05F);

        equipArmorSlot(EquipmentSlot.HEAD, new ItemStack(Items.RED_BANNER));
        equipArmorSlot(EquipmentSlot.CHEST, withGlint(new ItemStack(Items.IRON_CHESTPLATE)));
        equipArmorSlot(EquipmentSlot.LEGS, withGlint(new ItemStack(Items.IRON_LEGGINGS)));
        equipArmorSlot(EquipmentSlot.FEET, withGlint(new ItemStack(Items.IRON_BOOTS)));
    }

    private static ItemStack withGlint(ItemStack stack) {
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && rallyCooldownTicks <= 0 && this.getTarget() != null) {
            rallyNearbyHunters(level, this.getTarget());
            rallyCooldownTicks = 120;
        }
        return hurt;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!this.level().isClientSide() && rallyCooldownTicks > 0) {
            rallyCooldownTicks--;
        }
    }

    private void rallyNearbyHunters(ServerLevel level, LivingEntity target) {
        AABB area = this.getBoundingBox().inflate(20.0D);
        List<HunterEntity> allies = level.getEntitiesOfClass(
                HunterEntity.class,
                area,
                ally -> ally != this && ally.isAlive() && ally.getOwnerUuid() == null
        );
        for (HunterEntity ally : allies) {
            if (ally.getTarget() == null) {
                ally.setTarget(target);
            }
        }
        if (!allies.isEmpty()) {
            this.playSound(SoundEvents.RAID_HORN.value(), 1.0F, 1.0F);
        }
    }
}
