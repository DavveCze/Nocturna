package cz.wolfyr.nocturna.core.entity;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.combat.CombatEventHandler;
import cz.wolfyr.nocturna.core.combat.SilverCombatRules;
import cz.wolfyr.nocturna.core.effect.ModMobEffects;
import cz.wolfyr.nocturna.core.item.ModItems;
import cz.wolfyr.nocturna.core.transformation.MoonPhaseHelper;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.wolf.WolfSoundVariants;
import net.minecraft.world.entity.npc.villager.Villager;
import cz.wolfyr.nocturna.core.quest.QuestService;
import cz.wolfyr.nocturna.werewolves.quest.WerewolfQuests;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.Nullable;

/**
 * Wild NPC werewolf ({@code nocturna:wild_werewolf}).
 * Appears as an ordinary wanderer/villager by day, transforming into Dire Form
 * during full moon nights or when provoked by silver weapons.
 */
public class WildWerewolfEntity extends PathfinderMob {

    private static final EntityDataAccessor<Boolean> DATA_DIRE_FORM =
            SynchedEntityData.defineId(WildWerewolfEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> DATA_VARIANT_ID =
            SynchedEntityData.defineId(WildWerewolfEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> DATA_VISUAL_SCALE =
            SynchedEntityData.defineId(WildWerewolfEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> DATA_LEVEL =
            SynchedEntityData.defineId(WildWerewolfEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_PALE_TONED =
            SynchedEntityData.defineId(WildWerewolfEntity.class, EntityDataSerializers.BOOLEAN);

    private static final Identifier DIRE_SPEED_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "wild_werewolf_dire_speed");
    private static final Identifier DIRE_DAMAGE_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "wild_werewolf_dire_damage");
    private static final Identifier DIRE_ARMOR_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "wild_werewolf_dire_armor");

    private static final EntityDimensions HUMAN_DIMENSIONS = EntityDimensions.scalable(0.6F, 1.95F);
    private static final EntityDimensions DIRE_DIMENSIONS = EntityDimensions.scalable(1.15F, 2.35F);

    private int silverProvocationTicks = 0;
    private java.util.Set<Identifier> npcSkills = java.util.Set.of();

    public WildWerewolfEntity(EntityType<? extends PathfinderMob> entityType, Level level) {
        super(entityType, level);
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean isCodex = stack.is(ModItems.CODEX_LYCANIS.get());
        boolean isEmerald = stack.is(Items.EMERALD);
        if ((isCodex || isEmerald) && !isDireForm()) {
            if (!this.level().isClientSide() && player instanceof ServerPlayer serverPlayer) {
                boolean completed = QuestService.completeQuest(serverPlayer, WerewolfQuests.FIND_VILLAGE_WEREWOLF);
                if (completed) {
                    if (isEmerald && !serverPlayer.getAbilities().instabuild) {
                        stack.shrink(1);
                    }
                    serverPlayer.sendSystemMessage(Component.translatable("message.nocturna.wild_werewolf.traded_page"), false);
                    this.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 1.0F, 0.9F);
                }
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 40.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 28.0D)
                .add(Attributes.ARMOR, 2.0D);
    }

    public static boolean checkWildWerewolfSpawnRules(
            EntityType<WildWerewolfEntity> type,
            ServerLevelAccessor level,
            EntitySpawnReason spawnReason,
            BlockPos pos,
            RandomSource random
    ) {
        return PathfinderMob.checkMobSpawnRules(type, level, spawnReason, pos, random);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_DIRE_FORM, false);
        builder.define(DATA_VARIANT_ID, WildWerewolfRules.WerewolfVariant.PALE.id());
        builder.define(DATA_VISUAL_SCALE, 1.0F);
        builder.define(DATA_LEVEL, WildWerewolfRules.MIN_LEVEL);
        builder.define(DATA_PALE_TONED, false);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25D, true) {
            @Override
            public boolean canUse() {
                return isDireForm() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return isDireForm() && super.canContinueToUse();
            }
        });
        this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.85D));
        this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return isDireForm() && super.canUse();
            }
        });
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return isDireForm() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return isDireForm() && super.canContinueToUse();
            }
        });
        this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Villager.class, true) {
            @Override
            public boolean canUse() {
                return isDireForm() && super.canUse();
            }

            @Override
            public boolean canContinueToUse() {
                return isDireForm() && super.canContinueToUse();
            }
        });
    }

    @Override
    @SuppressWarnings("deprecation")
    public @Nullable SpawnGroupData finalizeSpawn(
            ServerLevelAccessor level,
            DifficultyInstance difficulty,
            EntitySpawnReason spawnReason,
            @Nullable SpawnGroupData spawnData
    ) {
        SpawnGroupData result = super.finalizeSpawn(level, difficulty, spawnReason, spawnData);
        String biomePath = level.getBiome(this.blockPosition()).unwrapKey()
                .map(key -> key.identifier().getPath())
                .orElse("");
        WildWerewolfRules.SpawnVariantSelection selection = WildWerewolfRules.selectSpawnVariant(
                biomePath,
                level.getRandom().nextDouble(),
                level.getRandom().nextDouble()
        );
        setVariant(selection.variant());
        setPaleToned(selection.paleToned());
        int npcLevel = WildWerewolfRules.rollSpawnLevel(level.getRandom().nextDouble());
        setWerewolfLevel(npcLevel);
        this.npcSkills = WildWerewolfRules.rollRandomSkills(npcLevel, new java.util.Random(level.getRandom().nextLong()));
        setVisualScale(WildWerewolfRules.visualScaleForLevel(npcLevel));
        applyLevelStats(true);
        return result;
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.level() instanceof ServerLevel serverLevel) {
            if (!this.isAlive() || this.isDeadOrDying()) {
                return;
            }
            if (this.silverProvocationTicks > 0) {
                this.silverProvocationTicks--;
            }

            boolean isOverworld = serverLevel.dimension() == Level.OVERWORLD;
            long dayTime = serverLevel.getOverworldClockTime();
            int moonPhase = (int) Math.floorMod(MoonPhaseHelper.getDayNumber(dayTime), 8L);
            boolean hasRecentTarget = this.getTarget() != null && this.getTarget().isAlive();
            boolean shouldBeDire = WildWerewolfRules.resolveTickDireForm(
                    true,
                    false,
                    isDireForm(),
                    isOverworld,
                    dayTime,
                    moonPhase,
                    this.silverProvocationTicks > 0,
                    hasRecentTarget
            );

            if (shouldBeDire != isDireForm()) {
                setDireForm(shouldBeDire);
            }

            if (isDireForm() && this.tickCount % 20 == 0) {
                double regen = getCombatStats().regenPerSecond();
                if (regen > 0.0D && this.getHealth() < this.getMaxHealth()) {
                    this.heal((float) regen);
                }
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        var ctx = source.getEntity() instanceof LivingEntity attacker
                ? cz.wolfyr.nocturna.core.combat.CombatAttackContext.currentFor(attacker)
                : null;
        boolean hitBySilver = isSilverDamageSource(source, ctx);
        if (hitBySilver) {
            this.silverProvocationTicks = 300; // 15 seconds of provocation
            if (!isDireForm()) {
                setDireForm(true);
            }
        }
        boolean hurt = super.hurtServer(level, source, amount);
        if (hurt && hitBySilver && source.getEntity() instanceof LivingEntity attacker) {
            this.setTarget(attacker);
        }
        return hurt;
    }

    @Override
    public boolean doHurtTarget(ServerLevel level, Entity target) {
        boolean hit = super.doHurtTarget(level, target);
        if (hit && isDireForm() && target instanceof ServerPlayer player) {
            boolean targetHasArchetype = player.getData(ModAttachments.TRANSFORMATION).hasArchetype();
            boolean targetHasWolfGift = player.hasEffect(ModMobEffects.WOLF_GIFT);
            if (WildWerewolfRules.canInfectTarget(true, targetHasArchetype, targetHasWolfGift, this.random.nextDouble())) {
                long dayTime = level.getOverworldClockTime();
                int durationTicks = cz.wolfyr.nocturna.core.transformation.WerewolfInfectionRules
                        .calculateWolfGiftDurationTicks(dayTime);
                player.addEffect(new MobEffectInstance(ModMobEffects.WOLF_GIFT, durationTicks, 0));
                long currentDay = cz.wolfyr.nocturna.core.transformation.MoonPhaseHelper.getDayNumber(dayTime);
                boolean isFullMoonNight = cz.wolfyr.nocturna.core.transformation.MoonPhaseHelper.isNight(dayTime)
                        && cz.wolfyr.nocturna.core.transformation.MoonPhaseHelper.isFullMoon((int) Math.floorMod(currentDay, 8L));
                if (isFullMoonNight) {
                    player.getPersistentData().putLong("nocturna_wolf_gift_infected_day", currentDay);
                } else {
                    player.getPersistentData().remove("nocturna_wolf_gift_infected_day");
                }
                player.getPersistentData().putString("nocturna_wolf_gift_origin", "bite");
                player.sendSystemMessage(Component.translatable("message.nocturna.wild_werewolf.infected"), true);
            }
            if (this.random.nextDouble() < getCombatStats().bleedingChance()) {
                CombatEventHandler.applyOrDeepenBleeding(player);
            }
        }
        if (hit && isDireForm() && this.npcSkills.contains(cz.wolfyr.nocturna.core.skill.WerewolfSkills.BLOODLUST)) {
            this.heal(1.0F);
        }
        return hit;
    }

    private static boolean isSilverDamageSource(
            DamageSource source,
            cz.wolfyr.nocturna.core.combat.CombatAttackContext.Entry ctx
    ) {
        if (source.getDirectEntity() instanceof ThrownDaggerEntity dagger) {
            return dagger.getDaggerStack().is(ModItems.SILVER_WEAPONS);
        }
        if (ctx != null) {
            return ctx.weaponStack().is(ModItems.SILVER_WEAPONS);
        }
        if (source.getEntity() instanceof LivingEntity attacker) {
            return attacker.getMainHandItem().is(ModItems.SILVER_WEAPONS);
        }
        return false;
    }

    public boolean isDireForm() {
        return this.entityData.get(DATA_DIRE_FORM);
    }

    public void setDireForm(boolean direForm) {
        boolean wasDire = isDireForm();
        this.entityData.set(DATA_DIRE_FORM, direForm);
        this.refreshDimensions();
        updateDireAttributes(direForm);
        if (!direForm) {
            this.setTarget(null);
        } else if (!wasDire && !this.level().isClientSide()) {
            this.playSound(SoundEvents.WOLF_SOUNDS.get(WolfSoundVariants.SoundSet.CLASSIC).adultSounds().growlSound().value(), 1.2F, 0.7F);
        }
    }

    private void updateDireAttributes(boolean direForm) {
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.removeModifier(DIRE_SPEED_MODIFIER_ID);
            if (direForm) {
                speed.addTransientModifier(new AttributeModifier(
                        DIRE_SPEED_MODIFIER_ID, 0.12D, AttributeModifier.Operation.ADD_VALUE));
            }
        }
        WildWerewolfRules.NpcCombatStats stats = getCombatStats();
        AttributeInstance damage = this.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null) {
            damage.removeModifier(DIRE_DAMAGE_MODIFIER_ID);
            if (direForm) {
                damage.addTransientModifier(new AttributeModifier(
                        DIRE_DAMAGE_MODIFIER_ID, stats.direDamage() - 4.0D, AttributeModifier.Operation.ADD_VALUE));
            }
        }
        AttributeInstance armor = this.getAttribute(Attributes.ARMOR);
        if (armor != null) {
            armor.removeModifier(DIRE_ARMOR_MODIFIER_ID);
            if (direForm) {
                armor.addTransientModifier(new AttributeModifier(
                        DIRE_ARMOR_MODIFIER_ID, stats.direArmor() - 2.0D, AttributeModifier.Operation.ADD_VALUE));
            }
        }
    }

    public int getWerewolfLevel() {
        return WildWerewolfRules.clampLevel(this.entityData.get(DATA_LEVEL));
    }

    public void setWerewolfLevel(int level) {
        this.entityData.set(DATA_LEVEL, WildWerewolfRules.clampLevel(level));
    }

    private WildWerewolfRules.NpcCombatStats getCombatStats() {
        return WildWerewolfRules.computeCombatStats(getWerewolfLevel(), this.npcSkills);
    }

    private void applyLevelStats(boolean resetHealthToMax) {
        WildWerewolfRules.NpcCombatStats stats = getCombatStats();
        AttributeInstance maxHealth = this.getAttribute(Attributes.MAX_HEALTH);
        if (maxHealth != null) {
            maxHealth.setBaseValue(stats.maxHealth());
            if (resetHealthToMax) {
                this.setHealth((float) stats.maxHealth());
            } else {
                float clamped = WildWerewolfRules.clampLoadedHealth(this.getHealth(), stats.maxHealth());
                if (clamped != this.getHealth()) {
                    this.setHealth(clamped);
                }
            }
        }
        updateDireAttributes(isDireForm());
    }

    public WildWerewolfRules.WerewolfVariant getVariant() {
        return WildWerewolfRules.WerewolfVariant.byId(this.entityData.get(DATA_VARIANT_ID));
    }

    public void setVariant(WildWerewolfRules.WerewolfVariant variant) {
        this.entityData.set(DATA_VARIANT_ID, variant.id());
    }

    public boolean isPaleToned() {
        return this.entityData.get(DATA_PALE_TONED);
    }

    public void setPaleToned(boolean paleToned) {
        this.entityData.set(DATA_PALE_TONED, paleToned);
    }

    public float getVisualScale() {
        return this.entityData.get(DATA_VISUAL_SCALE);
    }

    public void setVisualScale(float scale) {
        this.entityData.set(DATA_VISUAL_SCALE, Math.clamp(scale, 0.94F, 1.10F));
    }

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        return isDireForm() ? DIRE_DIMENSIONS : HUMAN_DIMENSIONS;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        if (DATA_DIRE_FORM.equals(key)) {
            this.refreshDimensions();
        }
        super.onSyncedDataUpdated(key);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("DireForm", isDireForm());
        output.putInt("VariantId", getVariant().id());
        output.putBoolean("PaleToned", isPaleToned());
        output.putInt("WerewolfLevel", getWerewolfLevel());
        output.putFloat("VisualScale", getVisualScale());
        output.putInt("SilverProvocationTicks", this.silverProvocationTicks);
        output.putString("NpcSkills", String.join(",",
                this.npcSkills.stream().map(Identifier::toString).toList()));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        setWerewolfLevel(input.getIntOr("WerewolfLevel", WildWerewolfRules.MIN_LEVEL));
        String rawSkills = input.getStringOr("NpcSkills", "");
        if (!rawSkills.isEmpty()) {
            java.util.Set<Identifier> loaded = new java.util.LinkedHashSet<>();
            for (String s : rawSkills.split(",")) {
                Identifier parsed = Identifier.tryParse(s.trim());
                if (parsed != null) {
                    loaded.add(parsed);
                }
            }
            this.npcSkills = java.util.Set.copyOf(loaded);
        } else {
            this.npcSkills = java.util.Set.of();
        }
        this.entityData.set(DATA_DIRE_FORM, input.getBooleanOr("DireForm", false));
        this.refreshDimensions();
        setVariant(WildWerewolfRules.WerewolfVariant.byId(input.getIntOr("VariantId", 0)));
        setPaleToned(input.getBooleanOr("PaleToned", false));
        setVisualScale(input.getFloatOr("VisualScale", WildWerewolfRules.visualScaleForLevel(getWerewolfLevel())));
        this.silverProvocationTicks = input.getIntOr("SilverProvocationTicks", 0);
        applyLevelStats(false);
    }
}
