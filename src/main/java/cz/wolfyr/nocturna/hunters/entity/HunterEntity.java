package cz.wolfyr.nocturna.hunters.entity;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerQuests;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.entity.WildWerewolfEntity;
import cz.wolfyr.nocturna.core.item.ModItems;
import cz.wolfyr.nocturna.core.quest.QuestService;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.hunters.HunterBehaviorRules;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

import java.util.EnumSet;
import java.util.Optional;
import java.util.UUID;

/**
 * Base Hunter NPC ({@code nocturna:hunter}).
 * Patrols, protects villagers from monsters, hunts werewolves according to
 * {@link HunterBehaviorRules}, and can be hired as a mercenary with emeralds.
 */
public class HunterEntity extends PathfinderMob {

    private static final EntityDataAccessor<Integer> DATA_VARIANT =
            SynchedEntityData.defineId(HunterEntity.class, EntityDataSerializers.INT);

    @Nullable
    private UUID ownerUuid;
    private boolean followingOwner = true;
    private int lastProvokedTick = -10000;
    @Nullable
    private UUID lastProvokerUuid;

    public HunterEntity(EntityType<? extends HunterEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_VARIANT, 0);
    }

    protected int getVariantCount() {
        return 12;
    }

    public int getVariant() {
        return Math.floorMod(this.entityData.get(DATA_VARIANT), getVariantCount());
    }

    public void setVariant(int variant) {
        this.entityData.set(DATA_VARIANT, Math.floorMod(variant, getVariantCount()));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 28.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.FOLLOW_RANGE, 28.0D)
                .add(Attributes.ARMOR, 4.0D);
    }

    public static boolean checkHunterSpawnRules(
            EntityType<? extends HunterEntity> type,
            ServerLevelAccessor level,
            EntitySpawnReason spawnReason,
            BlockPos pos,
            RandomSource random
    ) {
        return PathfinderMob.checkMobSpawnRules(type, level, spawnReason, pos, random);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2D, true));
        this.goalSelector.addGoal(4, new FollowOwnerGoal(this, 1.15D, 4.0F, 14.0F));
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.9D));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new OwnerAssistTargetGoal(this));
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(
                this,
                Player.class,
                10,
                true,
                false,
                (target, level) -> target instanceof Player player && shouldAttackPlayer(player)
        ));
        this.targetSelector.addGoal(4, new NearestAttackableTargetGoal<>(this, WildWerewolfEntity.class, true));
        this.targetSelector.addGoal(5, new NearestAttackableTargetGoal<>(this, Monster.class, true));
    }

    public boolean shouldAttackPlayer(Player player) {
        if (player.isCreative() || player.isSpectator()) {
            return false;
        }
        if (isOwnedBy(player)) {
            return false;
        }
        boolean attacked = lastProvokerUuid != null
                && lastProvokerUuid.equals(player.getUUID())
                && (this.tickCount - lastProvokedTick) < 400;

        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        boolean isWerewolf = NocturnaConstants.ARCHETYPE_WEREWOLF.equals(trans.getArchetypeId());
        boolean isTransformed = !trans.isHuman();
        boolean isCamouflaged = QuestService.isCamouflaged(player);
        PlayerQuests quests = player.getData(ModAttachments.QUESTS);

        return HunterBehaviorRules.shouldAttackPlayer(
                isWerewolf,
                isTransformed,
                isCamouflaged,
                quests.getAlignment(),
                attacked
        );
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        Entity attacker = source.getEntity();
        if (attacker instanceof Player player && !isOwnedBy(player)) {
            this.lastProvokerUuid = player.getUUID();
            this.lastProvokedTick = this.tickCount;
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!canBeHired()) {
            return super.mobInteract(player, hand);
        }
        ItemStack stack = player.getItemInHand(hand);

        if (isOwnedBy(player)) {
            if (stack.isEmpty() && !this.level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
                this.followingOwner = !this.followingOwner;
                String key = this.followingOwner
                        ? "message.nocturna.hunter.follow"
                        : "message.nocturna.hunter.guard";
                serverPlayer.sendSystemMessage(Component.translatable(key), true);
            }
            return InteractionResult.SUCCESS;
        }

        if (stack.is(Items.EMERALD)) {
            if (!this.level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
                PlayerTransformation trans = serverPlayer.getData(ModAttachments.TRANSFORMATION);
                boolean isWerewolf = NocturnaConstants.ARCHETYPE_WEREWOLF.equals(trans.getArchetypeId());
                boolean isTransformed = !trans.isHuman();
                boolean isCamouflaged = QuestService.isCamouflaged(serverPlayer);
                PlayerQuests quests = serverPlayer.getData(ModAttachments.QUESTS);

                if (!HunterBehaviorRules.canHireHunter(
                        isWerewolf,
                        isTransformed,
                        isCamouflaged,
                        quests.getAlignment(),
                        this.ownerUuid != null
                )) {
                    serverPlayer.sendSystemMessage(
                            Component.translatable("message.nocturna.hunter.cannot_hire"),
                            true
                    );
                    return InteractionResult.FAIL;
                }

                if (!serverPlayer.getAbilities().instabuild && stack.getCount() < HunterBehaviorRules.HIRE_EMERALD_COST) {
                    serverPlayer.sendSystemMessage(
                            Component.translatable("message.nocturna.hunter.need_emeralds", HunterBehaviorRules.HIRE_EMERALD_COST),
                            true
                    );
                    return InteractionResult.FAIL;
                }

                if (!serverPlayer.getAbilities().instabuild) {
                    stack.shrink(HunterBehaviorRules.HIRE_EMERALD_COST);
                }
                this.ownerUuid = serverPlayer.getUUID();
                this.followingOwner = true;
                this.setTarget(null);
                this.playSound(SoundEvents.VILLAGER_YES, 1.0F, 1.0F);
                serverPlayer.sendSystemMessage(Component.translatable("message.nocturna.hunter.hired"), false);
            }
            return InteractionResult.SUCCESS;
        }

        return super.mobInteract(player, hand);
    }

    protected boolean canBeHired() {
        return true;
    }

    @Nullable
    public UUID getOwnerUuid() {
        return ownerUuid;
    }

    public boolean isOwnedBy(Player player) {
        return ownerUuid != null && ownerUuid.equals(player.getUUID());
    }

    public boolean isFollowingOwner() {
        return followingOwner;
    }

    @Nullable
    public Player getOwnerPlayer() {
        if (ownerUuid == null || !(this.level() instanceof ServerLevel serverLevel)) {
            return null;
        }
        return serverLevel.getPlayerByUUID(ownerUuid);
    }

    @Override
    @SuppressWarnings("deprecation")
    @Nullable
    public SpawnGroupData finalizeSpawn(
            ServerLevelAccessor level,
            DifficultyInstance difficulty,
            EntitySpawnReason spawnReason,
            @Nullable SpawnGroupData spawnGroupData
    ) {
        SpawnGroupData data = super.finalizeSpawn(level, difficulty, spawnReason, spawnGroupData);
        setVariant(level.getRandom().nextInt(getVariantCount()));
        equipHunterGear(level.getRandom());
        return data;
    }

    protected void equipHunterGear(RandomSource random) {
        if (random.nextBoolean()) {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.SILVER_SWORD.get()));
        } else {
            this.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.SILVER_DAGGER.get()));
        }
        this.setDropChance(EquipmentSlot.MAINHAND, 0.08F);

        equipArmorSlot(EquipmentSlot.CHEST, new ItemStack(Items.CHAINMAIL_CHESTPLATE));
        equipArmorSlot(EquipmentSlot.LEGS, new ItemStack(Items.LEATHER_LEGGINGS));
        equipArmorSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
    }

    protected void equipArmorSlot(EquipmentSlot slot, ItemStack stack) {
        this.setItemSlot(slot, stack);
        this.setDropChance(slot, 0.05F);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (ownerUuid != null) {
            output.putString("OwnerUuid", ownerUuid.toString());
        }
        output.putBoolean("FollowingOwner", followingOwner);
        output.putInt("Variant", getVariant());
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        Optional<String> ownerStr = input.getString("OwnerUuid");
        if (ownerStr.isPresent() && !ownerStr.get().isBlank()) {
            try {
                this.ownerUuid = UUID.fromString(ownerStr.get());
            } catch (IllegalArgumentException ignored) {
                this.ownerUuid = null;
            }
        } else {
            this.ownerUuid = null;
        }
        this.followingOwner = input.getBooleanOr("FollowingOwner", true);
        setVariant(input.getIntOr("Variant", 0));
    }

    private static final class FollowOwnerGoal extends Goal {
        private final HunterEntity hunter;
        private final double speedModifier;
        private final float startDistance;
        private final float stopDistance;
        @Nullable
        private Player owner;

        FollowOwnerGoal(HunterEntity hunter, double speedModifier, float stopDistance, float startDistance) {
            this.hunter = hunter;
            this.speedModifier = speedModifier;
            this.stopDistance = stopDistance;
            this.startDistance = startDistance;
            this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (!hunter.isFollowingOwner() || hunter.getTarget() != null) {
                return false;
            }
            Player player = hunter.getOwnerPlayer();
            if (player == null || player.isSpectator()) {
                return false;
            }
            if (hunter.distanceToSqr(player) < (double) (startDistance * startDistance)) {
                return false;
            }
            this.owner = player;
            return true;
        }

        @Override
        public boolean canContinueToUse() {
            return owner != null
                    && hunter.isFollowingOwner()
                    && hunter.getTarget() == null
                    && hunter.distanceToSqr(owner) > (double) (stopDistance * stopDistance);
        }

        @Override
        public void tick() {
            if (owner != null) {
                hunter.getLookControl().setLookAt(owner, 10.0F, hunter.getMaxHeadXRot());
                hunter.getNavigation().moveTo(owner, speedModifier);
            }
        }
    }

    private static final class OwnerAssistTargetGoal extends Goal {
        private final HunterEntity hunter;
        @Nullable
        private LivingEntity target;

        OwnerAssistTargetGoal(HunterEntity hunter) {
            this.hunter = hunter;
            this.setFlags(EnumSet.of(Flag.TARGET));
        }

        @Override
        public boolean canUse() {
            Player owner = hunter.getOwnerPlayer();
            if (owner == null) {
                return false;
            }
            LivingEntity lastHurt = owner.getLastHurtMob();
            if (lastHurt != null && lastHurt.isAlive() && lastHurt != hunter) {
                this.target = lastHurt;
                return true;
            }
            LivingEntity lastHurtBy = owner.getLastHurtByMob();
            if (lastHurtBy != null && lastHurtBy.isAlive() && lastHurtBy != hunter) {
                this.target = lastHurtBy;
                return true;
            }
            return false;
        }

        @Override
        public void start() {
            hunter.setTarget(this.target);
            super.start();
        }
    }
}
