package cz.wolfyr.nocturna.core.entity;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.combat.CombatEventHandler;
import cz.wolfyr.nocturna.core.combat.DaggerCombatRules;
import cz.wolfyr.nocturna.core.item.DaggerItem;
import cz.wolfyr.nocturna.core.item.ModItems;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.EntityHitResult;

/**
 * Thrown dagger projectile carrying the exact {@link ItemStack} (durability, enchantments, material).
 */
public class ThrownDaggerEntity extends AbstractArrow implements ItemSupplier {

    private static final EntityDataAccessor<ItemStack> DATA_DAGGER_STACK =
            SynchedEntityData.defineId(ThrownDaggerEntity.class, EntityDataSerializers.ITEM_STACK);

    public ThrownDaggerEntity(EntityType<? extends ThrownDaggerEntity> type, Level level) {
        super(type, level);
    }

    public ThrownDaggerEntity(Level level, LivingEntity shooter, ItemStack stack) {
        super(ModEntities.THROWN_DAGGER.get(), shooter, level, stack, null);
        setDaggerStack(stack.copy());
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DAGGER_STACK, new ItemStack(ModItems.SILVER_DAGGER.get()));
    }

    public ItemStack getDaggerStack() {
        return this.entityData.get(DATA_DAGGER_STACK);
    }

    public void setDaggerStack(ItemStack stack) {
        this.entityData.set(DATA_DAGGER_STACK, stack.isEmpty() ? getDefaultPickupItem() : stack);
        this.setPickupItemStack(getDaggerStack().copy());
    }

    @Override
    public ItemStack getItem() {
        return getDaggerStack();
    }

    @Override
    protected ItemStack getDefaultPickupItem() {
        return new ItemStack(ModItems.SILVER_DAGGER.get());
    }

    @Override
    protected ItemStack getPickupItem() {
        return getDaggerStack().copy();
    }

    @Override
    protected SoundEvent getDefaultHitGroundSoundEvent() {
        return SoundEvents.TRIDENT_HIT_GROUND;
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        Entity target = result.getEntity();
        ItemStack stack = getDaggerStack();
        float baseThrownDamage = (stack.getItem() instanceof DaggerItem dagger) ? dagger.getThrownDamage() : 5.0F;
        boolean appliesBleeding = !(stack.getItem() instanceof DaggerItem dagger) || dagger.appliesBleeding();

        if (level() instanceof ServerLevel serverLevel) {
            boolean targetIsWerewolf = target instanceof LivingEntity living
                    && living.getData(ModAttachments.TRANSFORMATION).isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
            boolean weaponIsSilver = stack.is(ModItems.SILVER_WEAPONS);
            float damage = DaggerCombatRules.computeThrownDamage(baseThrownDamage, targetIsWerewolf, weaponIsSilver);
            DamageSource source = damageSources().thrown(this, getOwner());

            if (target.hurtServer(serverLevel, source, damage)) {
                if (target instanceof LivingEntity livingTarget) {
                    if (appliesBleeding
                            && livingTarget.getRandom().nextFloat() < cz.wolfyr.nocturna.core.combat.BleedingMath.DAGGER_BLEED_CHANCE) {
                        CombatEventHandler.applyOrDeepenBleeding(livingTarget);
                    }
                    doPostHurtEffects(livingTarget);
                }
            }

            if (stack.isDamageableItem() && this.pickup != Pickup.CREATIVE_ONLY) {
                ItemStack damaged = stack.copy();
                damaged.setDamageValue(damaged.getDamageValue() + 1);
                if (damaged.getDamageValue() >= damaged.getMaxDamage()) {
                    playSound(SoundEvents.ITEM_BREAK.value(), 1.0F, 1.0F);
                    discard();
                    return;
                }
                setDaggerStack(damaged);
            }
        }

        setDeltaMovement(getDeltaMovement().multiply(-0.01D, -0.1D, -0.01D));
        playSound(getDefaultHitGroundSoundEvent(), 1.0F, 1.0F);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.store("DaggerStack", ItemStack.CODEC, getDaggerStack());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.read("DaggerStack", ItemStack.CODEC).ifPresent(this::setDaggerStack);
    }
}
