package cz.wolfyr.nocturna.core.item;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.combat.CombatAttackContext;
import cz.wolfyr.nocturna.core.combat.CombatEventHandler;
import cz.wolfyr.nocturna.core.combat.DaggerCombatRules;
import cz.wolfyr.nocturna.core.combat.SilverCombatRules;
import cz.wolfyr.nocturna.core.entity.ThrownDaggerEntity;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Reusable base class for daggers supporting dual-wield offhand strikes,
 * charged throwing ({@link ThrownDaggerEntity}), and optional Bleeding application.
 */
public class DaggerItem extends Item {

    private static final int USE_DURATION_TICKS = 72000;

    private final float meleeDamage;
    private final float thrownDamage;
    private final int offhandCooldownTicks;
    private final boolean appliesBleeding;

    public DaggerItem(Properties properties) {
        this(properties, 4.0F, 5.0F, 10, true);
    }

    public DaggerItem(
            Properties properties,
            float meleeDamage,
            float thrownDamage,
            int offhandCooldownTicks,
            boolean appliesBleeding
    ) {
        super(properties);
        this.meleeDamage = meleeDamage;
        this.thrownDamage = thrownDamage;
        this.offhandCooldownTicks = offhandCooldownTicks;
        this.appliesBleeding = appliesBleeding;
    }

    public float getMeleeDamage() {
        return meleeDamage;
    }

    public float getThrownDamage() {
        return thrownDamage;
    }

    public int getOffhandCooldownTicks() {
        return offhandCooldownTicks;
    }

    public boolean appliesBleeding() {
        return appliesBleeding;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.SPEAR;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_DURATION_TICKS;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (DaggerCombatRules.shouldPassMainHandUse(
                hand == InteractionHand.MAIN_HAND,
                player.getOffhandItem().getItem() instanceof DaggerItem
        )) {
            return InteractionResult.PASS;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        super.hurtEnemy(stack, target, attacker);
        if (!target.level().isClientSide() && appliesBleeding
                && attacker.getRandom().nextFloat() < cz.wolfyr.nocturna.core.combat.BleedingMath.DAGGER_BLEED_CHANCE) {
            CombatEventHandler.applyOrDeepenBleeding(target);
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity livingEntity, int timeCharged) {
        if (!(livingEntity instanceof Player player)) {
            return false;
        }

        int heldTicks = getUseDuration(stack, livingEntity) - timeCharged;
        InteractionHand usedHand = player.getUsedItemHand();
        ItemStack offHand = player.getOffhandItem();

        boolean offhandIsDagger = offHand.getItem() instanceof DaggerItem;

        if (DaggerCombatRules.isDualWieldOffhandStrike(
                heldTicks,
                usedHand == InteractionHand.OFF_HAND,
                offhandIsDagger
        )) {
            performOffhandStrike(stack, level, player);
            return true;
        }

        if (DaggerCombatRules.isThrownAttack(heldTicks)) {
            throwDagger(stack, level, player);
            return true;
        }

        return false;
    }

    private void performOffhandStrike(ItemStack stack, Level level, Player player) {
        if (!(level instanceof ServerLevel serverLevel)) {
            return;
        }

        player.swing(InteractionHand.OFF_HAND, true);
        player.getCooldowns().addCooldown(stack, offhandCooldownTicks);
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8F, 1.3F);

        LivingEntity target = findOffhandTarget(player, DaggerCombatRules.OFFHAND_STRIKE_RANGE);
        if (target != null) {
            boolean targetIsSilverSensitive = SilverCombatRules.isSilverSensitive(target);
            boolean weaponIsSilver = stack.is(ModItems.SILVER_WEAPONS);
            boolean silverApplied = targetIsSilverSensitive && weaponIsSilver;
            float damage = DaggerCombatRules.computeOffhandDamage(meleeDamage, targetIsSilverSensitive, weaponIsSilver);

            boolean hit;
            try (CombatAttackContext.Scope ignored = CombatAttackContext.push(
                    CombatAttackContext.AttackKind.OFFHAND_DAGGER, player, stack, silverApplied)) {
                hit = target.hurtServer(serverLevel, player.damageSources().playerAttack(player), damage);
            }
            if (hit) {
                if (appliesBleeding && player.getRandom().nextFloat() < cz.wolfyr.nocturna.core.combat.BleedingMath.DAGGER_BLEED_CHANCE) {
                    CombatEventHandler.applyOrDeepenBleeding(target);
                }
            }

            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, EquipmentSlot.OFFHAND);
            }
        }
    }

    private void throwDagger(ItemStack stack, Level level, Player player) {
        if (!level.isClientSide()) {
            ThrownDaggerEntity dagger = new ThrownDaggerEntity(level, player, stack.copy());
            dagger.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, 2.2F, 1.0F);
            if (player.getAbilities().instabuild) {
                dagger.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            }
            level.addFreshEntity(dagger);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1.0F, 1.2F);

            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
        }
    }

    private static LivingEntity findOffhandTarget(Player player, double range) {
        Vec3 eyePos = player.getEyePosition();
        Vec3 lookVec = player.getLookAngle();
        Vec3 endPos = eyePos.add(lookVec.scale(range));

        BlockHitResult blockHit = player.level().clip(new ClipContext(
                eyePos,
                endPos,
                ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,
                player
        ));
        Vec3 effectiveEndPos = blockHit.getType() != HitResult.Type.MISS ? blockHit.getLocation() : endPos;
        double maxDistSq = eyePos.distanceToSqr(effectiveEndPos);

        AABB searchBox = player.getBoundingBox().expandTowards(effectiveEndPos.subtract(eyePos)).inflate(1.0D);

        EntityHitResult hitResult = ProjectileUtil.getEntityHitResult(
                player.level(),
                player,
                eyePos,
                effectiveEndPos,
                searchBox,
                entity -> entity instanceof LivingEntity living
                        && living != player
                        && living.isAlive()
                        && !living.isSpectator()
                        && living.isPickable()
                        && (!(living instanceof Player targetPlayer)
                                || !(player instanceof ServerPlayer sp)
                                || sp.canHarmPlayer(targetPlayer)),
                0.3F
        );

        if (hitResult != null && hitResult.getLocation().distanceToSqr(eyePos) <= maxDistSq) {
            Entity entity = hitResult.getEntity();
            if (entity instanceof LivingEntity living) {
                return living;
            }
        }
        return null;
    }
}
