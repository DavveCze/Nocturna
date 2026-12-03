package cz.wolfyr.nocturna.hunters.entity;

import cz.wolfyr.nocturna.core.entity.ModEntities;
import cz.wolfyr.nocturna.core.entity.ThrownDaggerEntity;
import cz.wolfyr.nocturna.core.item.ModItems;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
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
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.SCALE, 1.06D);
    }

    @Override
    protected boolean canBeHired() {
        return false;
    }

    @Override
    protected void equipHunterGear(RandomSource random) {
        ItemStack chest = new ItemStack(Items.CHAINMAIL_CHESTPLATE);
        int spec = random.nextInt(4);
        switch (spec) {
            case 0 -> {
                // Assassin: 2x stříbrná dýka + vyšší rychlost
                this.meleeWeapon = withGlint(new ItemStack(ModItems.SILVER_DAGGER.get()));
                this.rangedWeapon = ItemStack.EMPTY;
                this.setItemSlot(EquipmentSlot.MAINHAND, this.meleeWeapon.copy());
                this.setItemSlot(EquipmentSlot.OFFHAND, withGlint(new ItemStack(ModItems.SILVER_DAGGER.get())));
                AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null) {
                    speed.setBaseValue(0.37D);
                }
            }
            case 1 -> {
                // Tank: IRON_CHESTPLATE, stříbrné válečné kladivo nebo dvoubřitá sekera
                chest = new ItemStack(Items.IRON_CHESTPLATE);
                this.meleeWeapon = withGlint(new ItemStack(random.nextBoolean()
                        ? ModItems.SILVER_WAR_HAMMER.get()
                        : ModItems.SILVER_DOUBLE_AXE.get()));
                this.rangedWeapon = ItemStack.EMPTY;
                this.setItemSlot(EquipmentSlot.MAINHAND, this.meleeWeapon.copy());
                this.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            }
            case 2 -> {
                // Sniper: CROSSBOW + stříbrná dýka (přepíná podle vzdálenosti)
                this.meleeWeapon = withGlint(new ItemStack(ModItems.SILVER_DAGGER.get()));
                this.rangedWeapon = withGlint(new ItemStack(Items.CROSSBOW));
                this.setItemSlot(EquipmentSlot.MAINHAND, this.rangedWeapon.copy());
            }
            default -> {
                // Duelist: stříbrné nodachi + vrhací stříbrná dýka na dálku
                this.meleeWeapon = withGlint(new ItemStack(ModItems.SILVER_NODACHI.get()));
                this.rangedWeapon = ItemStack.EMPTY;
                this.setItemSlot(EquipmentSlot.MAINHAND, this.meleeWeapon.copy());
            }
        }
        this.setDropChance(EquipmentSlot.MAINHAND, 0.06F);
        this.setDropChance(EquipmentSlot.OFFHAND, 0.05F);

        equipArmorSlot(EquipmentSlot.CHEST, chest);
        equipArmorSlot(EquipmentSlot.LEGS, new ItemStack(Items.CHAINMAIL_LEGGINGS));
        equipArmorSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
    }

    private static ItemStack withGlint(ItemStack stack) {
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
        return stack;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide() || !this.rangedWeapon.isEmpty()) {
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
