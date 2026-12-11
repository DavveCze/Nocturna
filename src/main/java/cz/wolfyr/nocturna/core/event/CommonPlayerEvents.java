package cz.wolfyr.nocturna.core.event;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerQuests;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.combat.HunterEquipmentRules;
import cz.wolfyr.nocturna.core.combat.HunterEquipmentService;
import cz.wolfyr.nocturna.core.combat.HunterSpecializationRules;
import cz.wolfyr.nocturna.core.combat.SilverCombatRules;
import cz.wolfyr.nocturna.core.effect.ModMobEffects;
import cz.wolfyr.nocturna.core.effect.WolfGiftEffect;
import cz.wolfyr.nocturna.core.item.ModItems;
import cz.wolfyr.nocturna.core.transformation.LunarModifierRules;
import cz.wolfyr.nocturna.core.transformation.MoonPhaseHelper;
import cz.wolfyr.nocturna.core.transformation.TransformationManager;
import cz.wolfyr.nocturna.core.transformation.TransformationRules;
import cz.wolfyr.nocturna.core.transformation.WerewolfInfectionRules;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.core.skill.SkillService;
import cz.wolfyr.nocturna.core.skill.WerewolfAbilityRules;
import cz.wolfyr.nocturna.core.skill.WerewolfSkills;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.EntityEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Common player lifecycle events ensuring safe persistence and state integrity across death/respawn and login.
 */
public final class CommonPlayerEvents {

    private static final ResourceKey<DamageType> LYCANTHROPY_REJECTION_KEY =
            ResourceKey.create(Registries.DAMAGE_TYPE, NocturnaConstants.DAMAGE_TYPE_LYCANTHROPY_REJECTION);
    private static final Set<UUID> NOT_WORTHY_RESPAWN_PLAYERS = ConcurrentHashMap.newKeySet();
    private static final cz.wolfyr.nocturna.core.transformation.MoonPendantRechargeTracker PENDANT_RECHARGE_TRACKER =
            new cz.wolfyr.nocturna.core.transformation.MoonPendantRechargeTracker();

    @SubscribeEvent
    public static void onEntitySize(EntityEvent.Size event) {
        if (event.getEntity() instanceof Player player) {
            // Guard against calling syncData during ServerPlayer.<init> when network connection is not yet attached
            if (player instanceof ServerPlayer serverPlayer && serverPlayer.connection == null) {
                return;
            }
            PlayerTransformation trans = player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
            if (trans != null) {
                if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)) {
                    if (event.getPose() == Pose.CROUCHING) {
                        event.setNewSize(EntityDimensions.scalable(0.6F, 0.65F).withEyeHeight(0.55F));
                    } else {
                        event.setNewSize(EntityDimensions.scalable(0.6F, 0.85F).withEyeHeight(0.7F));
                    }
                } else if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)) {
                    if (event.getPose() == Pose.CROUCHING) {
                        event.setNewSize(EntityDimensions.scalable(0.9F, 1.5F).withEyeHeight(1.3F));
                    } else if (player.isSprinting()) {
                        // Sprint: slightly lower camera to match the four-legged run posture
                        event.setNewSize(EntityDimensions.scalable(0.9F, 2.4F).withEyeHeight(1.85F));
                    } else {
                        event.setNewSize(EntityDimensions.scalable(0.9F, 2.4F).withEyeHeight(2.2F));
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Ensure modifiers are cleaned up on respawned player entity
            TransformationManager.removeWolfFormModifiers(player);
            TransformationManager.removeDireFormModifiers(player);
            TransformationManager.removeLunarModifiers(player);
            TransformationManager.clearPlayerTransientData(player);
            SkillService.clearAllArchetypeState(player);
            HunterEquipmentService.removeAllSetBonusModifiers(player);

            // Keep the last active form across death/respawn and re-apply its modifiers
            PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
            if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)) {
                TransformationManager.applyWolfFormModifiers(player);
            } else if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)) {
                TransformationManager.applyDireFormModifiers(player);
            }
            TransformationManager.syncLunarModifiers(player);

            // Re-apply passive skill modifiers and Hunter armor set bonuses
            SkillService.applyPassiveModifiers(player);
            HunterEquipmentService.syncSetBonusModifiers(player);

            // Sync attachments to client
            player.refreshDimensions();
            player.syncData(ModAttachments.TRANSFORMATION);
            player.syncData(ModAttachments.PROGRESSION);
            player.syncData(ModAttachments.WEREWOLF_APPEARANCE);

            if (NOT_WORTHY_RESPAWN_PLAYERS.remove(player.getUUID())) {
                player.sendSystemMessage(Component.translatable("message.nocturna.werewolf.not_worthy"), false);
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            // Never re-initialize or zero out progression here.
            // Attachments are automatically restored from disk by NeoForge.
            PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
            if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)) {
                // Restore transient attribute modifiers when rejoining in wolf form
                TransformationManager.applyWolfFormModifiers(player);
            } else if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)) {
                // Restore transient attribute modifiers when rejoining in dire form
                TransformationManager.applyDireFormModifiers(player);
            } else {
                TransformationManager.removeWolfFormModifiers(player);
                TransformationManager.removeDireFormModifiers(player);
            }

            // Restore passive skill bonuses, lunar/daylight modifiers, and Hunter armor set bonuses
            SkillService.applyPassiveModifiers(player);
            TransformationManager.syncLunarModifiers(player);
            HunterEquipmentService.syncSetBonusModifiers(player);

            // Migrate legacy werewolf state without origin and re-evaluate achieved milestones
            cz.wolfyr.nocturna.core.quest.QuestService.migrateLegacyWerewolfState(player);
            cz.wolfyr.nocturna.core.quest.QuestService.evaluateWerewolfMilestones(player);
            cz.wolfyr.nocturna.core.quest.QuestService.reconcileUniqueBredLivestockProgress(player);

            // Explicitly sync attachments to newly logged-in client and refresh dimensions
            player.refreshDimensions();
            player.syncData(ModAttachments.TRANSFORMATION);
            player.syncData(ModAttachments.PROGRESSION);
            player.syncData(ModAttachments.QUESTS);
            player.syncData(ModAttachments.WEREWOLF_APPEARANCE);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TransformationManager.removeWolfFormModifiers(player);
            TransformationManager.removeDireFormModifiers(player);
            TransformationManager.removeLunarModifiers(player);
            TransformationManager.clearPlayerTransientData(player);
            SkillService.clearAllArchetypeState(player);
            HunterEquipmentService.removeAllSetBonusModifiers(player);
            PENDANT_RECHARGE_TRACKER.reset(player.getUUID());
            cz.wolfyr.nocturna.core.network.SaveWerewolfAppearancePayload.clearRateLimit(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onWolfJoinLevel(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof Wolf wolf) {
            SkillService.reconcileWolfPackBuffs(wolf);
        } else if (event.getEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow
                && arrow.getOwner() instanceof ServerPlayer shooter) {
            // Record launch coordinates for Measured Shot distance checks
            var arrowData = arrow.getPersistentData();
            arrowData.putDouble(SkillService.KEY_SHOT_ORIGIN_X, shooter.getX());
            arrowData.putDouble(SkillService.KEY_SHOT_ORIGIN_Y, shooter.getY());
            arrowData.putDouble(SkillService.KEY_SHOT_ORIGIN_Z, shooter.getZ());

            // Piercing Shot (T6 Marksman): empower next ranged arrow shot within the active window
            PlayerTransformation trans = shooter.getData(ModAttachments.TRANSFORMATION);
            if (trans.isArchetype(NocturnaConstants.ARCHETYPE_HUNTER)) {
                PlayerProgression prog = shooter.getData(ModAttachments.PROGRESSION);
                if (prog.getCooldown(cz.wolfyr.nocturna.core.skill.HunterSkills.PIERCING_SHOT_TIMER) > 0) {
                    arrow.setDeltaMovement(arrow.getDeltaMovement().scale(1.45D));
                    arrow.setCritArrow(true);
                    arrowData.putBoolean(SkillService.KEY_PIERCING_SHOT_ARROW, true);
                    shooter.setData(
                            ModAttachments.PROGRESSION,
                            prog.setCooldown(cz.wolfyr.nocturna.core.skill.HunterSkills.PIERCING_SHOT_TIMER, 0)
                    );
                    shooter.syncData(ModAttachments.PROGRESSION);
                    shooter.level().playSound(null, shooter.blockPosition(), SoundEvents.CROSSBOW_SHOOT, SoundSource.PLAYERS, 1.0F, 1.35F);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onWolfTick(EntityTickEvent.Post event) {
        if (event.getEntity() instanceof Wolf wolf && !wolf.level().isClientSide() && wolf.tickCount % 20 == 0) {
            var data = wolf.getPersistentData();
            if (data.contains(SkillService.KEY_BORN_LEADER_UNTIL)
                    || data.contains(SkillService.KEY_ALPHA_STRIKE_UNTIL)) {
                SkillService.reconcileWolfPackBuffs(wolf);
            }
        } else if (event.getEntity() instanceof net.minecraft.world.entity.AreaEffectCloud cloud
                && !cloud.level().isClientSide()
                && cloud.tickCount % 10 == 0
                && cloud.getPersistentData().contains(SkillService.KEY_GAS_TRAP_OWNER_UUID)) {
            SkillService.tickGasTrapCloud(cloud);
        }
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TransformationManager.syncLunarModifiers(player);
            player.syncData(ModAttachments.WEREWOLF_APPEARANCE);
        }
    }

    private static final Map<UUID, Long> LAST_FULL_MOON_WARNING_DAY = new ConcurrentHashMap<>();

    public static final Set<Item> RAW_MEATS = Set.of(
            Items.BEEF, Items.PORKCHOP, Items.CHICKEN, Items.MUTTON,
            Items.RABBIT, Items.COD, Items.SALMON
    );

    private static final Set<Item> COOKED_MEATS = Set.of(
            Items.COOKED_BEEF, Items.COOKED_PORKCHOP, Items.COOKED_CHICKEN, Items.COOKED_MUTTON,
            Items.COOKED_RABBIT, Items.COOKED_COD, Items.COOKED_SALMON
    );

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            TransformationManager.tickDireFormEffects(player);
            TransformationManager.tickDireFormSkyStare(player);
            TransformationManager.updateDireCrouchReach(player);
            SkillService.tickPassiveEffects(player);
            tickPlayerCooldowns(player);
            tickUtilityCompasses(player);
            tickMoonPendantRecharge(player);
            if (player.tickCount % 20 == 0) {
                tickWerewolfInfection(player);
                tickMoonCycleAndPendant(player);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (event.getEntity() instanceof Wolf wolf && wolf.level() instanceof ServerLevel level) {
            int looting = 0;
            if (event.getSource().getEntity() instanceof LivingEntity attacker) {
                looting = EnchantmentHelper.getEnchantmentLevel(
                        level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING),
                        attacker
                );
            }
            if (wolf.getRandom().nextFloat() < 0.80F) {
                int furCount = 1 + wolf.getRandom().nextInt(2 + looting);
                event.getDrops().add(new ItemEntity(
                        level, wolf.getX(), wolf.getY(), wolf.getZ(),
                        new ItemStack(ModItems.WOLF_FUR.get(), furCount)
                ));
            }
            if (wolf.getRandom().nextFloat() < (0.15F + 0.05F * looting)) {
                event.getDrops().add(new ItemEntity(
                        level, wolf.getX(), wolf.getY(), wolf.getZ(),
                        new ItemStack(ModItems.WOLF_HEART.get(), 1)
                ));
            }
        }
    }

    private static void tickUtilityCompasses(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        net.minecraft.nbt.CompoundTag data = player.getPersistentData();

        long trackingUntil = data.getLongOr("nocturna_tracking_until", 0L);
        if (trackingUntil > level.getGameTime()) {
            String uuidStr = data.getStringOr("nocturna_tracking_target_uuid", "");
            if (!uuidStr.isEmpty()) {
                try {
                    java.util.UUID targetUuid = java.util.UUID.fromString(uuidStr);
                    net.minecraft.world.entity.Entity target = level.getEntity(targetUuid);
                    if (target != null && target.isAlive()) {
                        int distance = (int) Math.round(Math.sqrt(target.distanceToSqr(player)));
                        String dirKey = cz.wolfyr.nocturna.core.skill.WerewolfUtilityRules.getCardinalDirectionKey(
                                target.getX() - player.getX(),
                                target.getZ() - player.getZ()
                        );
                        player.sendSystemMessage(
                                Component.translatable("message.nocturna.tracking_found",
                                        distance, Component.translatable(dirKey)),
                                true
                        );
                        return;
                    }
                } catch (IllegalArgumentException ignored) {
                }
            }
            data.remove("nocturna_tracking_until");
            data.remove("nocturna_tracking_target_uuid");
        }

        if (data.getBooleanOr("nocturna_bury_tracking", false)
                && data.getBooleanOr("nocturna_bury_has_stash", false)) {
            String dim = data.getStringOr("nocturna_bury_dim", "");
            if (level.dimension().identifier().toString().equals(dim)) {
                int bx = data.getIntOr("nocturna_bury_x", 0);
                int by = data.getIntOr("nocturna_bury_y", 0);
                int bz = data.getIntOr("nocturna_bury_z", 0);
                double dx = (bx + 0.5) - player.getX();
                double dy = (by + 0.5) - player.getY();
                double dz = (bz + 0.5) - player.getZ();
                int distance = (int) Math.round(Math.sqrt(dx * dx + dy * dy + dz * dz));
                String dirKey = cz.wolfyr.nocturna.core.skill.WerewolfUtilityRules.getCardinalDirectionKey(dx, dz);
                player.sendSystemMessage(
                        Component.translatable("message.nocturna.bury_tracking",
                                bx, by, bz, distance, Component.translatable(dirKey)),
                        true
                );
            }
        }
    }

    private static void tickWerewolfInfection(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        boolean hasAnyArchetype = trans.hasArchetype();
        boolean hasWolfGift = player.hasEffect(ModMobEffects.WOLF_GIFT);
        boolean isOverworld = level.dimension() == Level.OVERWORLD;
        long dayTime = level.getOverworldClockTime();
        long currentDay = MoonPhaseHelper.getDayNumber(dayTime);
        int moonPhase = (int) Math.floorMod(currentDay, 8L);
        boolean isNight = MoonPhaseHelper.isNight(dayTime);
        boolean isFullMoon = MoonPhaseHelper.isFullMoon(moonPhase);

        // 3-tier Wolf's Gift escalation at dusk before the first full moon
        long timeOfDay = Math.floorMod(dayTime, 24000L);
        if (!hasAnyArchetype && hasWolfGift && !isFullMoon && timeOfDay >= 12000L && timeOfDay < 12020L) {
            MobEffectInstance currentGift = player.getEffect(ModMobEffects.WOLF_GIFT);
            if (currentGift != null) {
                int nextAmp = Math.min(WolfGiftEffect.MAX_AMPLIFIER, currentGift.getAmplifier() + 1);
                if (nextAmp > currentGift.getAmplifier()) {
                    player.addEffect(new MobEffectInstance(
                            ModMobEffects.WOLF_GIFT,
                            currentGift.getDuration(),
                            nextAmp,
                            false,
                            true,
                            true
                    ));
                }
                player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 200, nextAmp, false, true, true));
                player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 60, 0, false, true, true));
                player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, true, true));
                player.sendSystemMessage(Component.translatable("message.nocturna.wolf_gift.dusk_seizure"), true);
            }
        }

        long infectedFullMoonDay = player.getPersistentData().getLongOr("nocturna_wolf_gift_infected_day", -1L);
        if (WerewolfInfectionRules.shouldTriggerFirstTransformation(
                hasAnyArchetype, hasWolfGift, isOverworld, isNight, isFullMoon, infectedFullMoonDay, currentDay)) {
            String infectionOrigin = player.getPersistentData().getStringOr("nocturna_wolf_gift_origin", "");
            player.removeEffect(ModMobEffects.WOLF_GIFT);
            player.getPersistentData().remove("nocturna_wolf_gift_infected_day");
            player.getPersistentData().remove("nocturna_wolf_gift_origin");

            // Painful first transformation agony
            player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 100, 0, false, true, true));
            player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 120, 0, false, true, true));
            player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1, false, true, true));

            float rejectionDamage = WerewolfInfectionRules.calculateFirstTransformationDamage(
                    player.getMaxHealth(), NocturnaConstants.FIRST_TRANSFORMATION_DAMAGE_RATIO);
            player.hurtServer(level, level.damageSources().source(LYCANTHROPY_REJECTION_KEY), rejectionDamage);

            if (player.isDeadOrDying() || !player.isAlive()) {
                return;
            }

            TransformationManager.setArchetype(player, NocturnaConstants.ARCHETYPE_WEREWOLF);
            TransformationManager.transformToWolf(player);
            PlayerQuests.TransformationOrigin origin = PlayerQuests.TransformationOrigin.fromId(infectionOrigin)
                    .orElse(PlayerQuests.TransformationOrigin.LEGACY_RECOVERY);
            cz.wolfyr.nocturna.core.quest.QuestService.recordFirstTransformationMilestone(player, origin);
            PlayerProgression prog = player.getData(ModAttachments.PROGRESSION)
                    .withFirstFullMoonTrialDay(currentDay);
            player.setData(ModAttachments.PROGRESSION, prog);
            player.syncData(ModAttachments.PROGRESSION);

            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    cz.wolfyr.nocturna.core.sound.ModSounds.WEREWOLF_DIRE_HOWL.value(),
                    SoundSource.PLAYERS, 1.5F, 1.1F);
            player.sendSystemMessage(Component.translatable("message.nocturna.werewolf.first_transformation"), false);

            AdvancementHolder adv = level.getServer().getAdvancements().get(
                    Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "werewolf/weird_feelings"));
            if (adv != null) {
                player.getAdvancements().award(adv, "transformed");
            }
        }
    }

    private static void tickMoonCycleAndPendant(ServerPlayer player) {
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }

        long dayTime = level.getOverworldClockTime();
        long currentDay = MoonPhaseHelper.getDayNumber(dayTime);
        int moonPhase = (int) Math.floorMod(currentDay, 8L);
        boolean isNight = MoonPhaseHelper.isNight(dayTime);
        boolean isFullMoonNight = isNight && MoonPhaseHelper.isFullMoon(moonPhase);

        // 1. Pre-sunset full moon warning (once per day)
        if (MoonPhaseHelper.isFullMoonApproaching(dayTime, moonPhase)) {
            Long lastWarned = LAST_FULL_MOON_WARNING_DAY.get(player.getUUID());
            if (lastWarned == null || lastWarned != currentDay) {
                LAST_FULL_MOON_WARNING_DAY.put(player.getUUID(), currentDay);
                player.sendSystemMessage(Component.translatable("message.nocturna.full_moon.approaching"), true);
                level.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.6F, 0.85F);
            }
        }

        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        boolean hasVoluntary = prog.hasAbility(WerewolfSkills.VOLUNTARY_SHAPESHIFTER);
        boolean hasMoonServant = prog.hasAbility(WerewolfSkills.MOON_SERVANT);
        boolean isSuppressed = prog.getSuppressedFullMoonDay() == currentDay;

        // 2. Forced full moon transformation (4:1 Wolf:Dire if Dire Form is unlocked)
        if (trans.isHuman() && TransformationRules.shouldForceFullMoonTransform(
                player.isCreative(), isFullMoonNight, hasVoluntary, hasMoonServant, isSuppressed)) {
            if (prog.hasAbility(WerewolfSkills.DIRE_FORM) && player.getRandom().nextInt(5) == 0) {
                TransformationManager.transformToDire(player);
            } else {
                TransformationManager.transformToWolf(player);
            }
            player.sendSystemMessage(Component.translatable("message.nocturna.full_moon.forced"), true);
        }

        // 2b. Auto-revert to human form at dawn if player lacks Voluntary Shapeshifter and has no bound Moon Pendant
        if (!trans.isHuman() && !isNight && !hasVoluntary && prog.getActivePendantId().isEmpty() && !player.isCreative()) {
            TransformationManager.revertToHuman(player);
            player.sendSystemMessage(Component.translatable("message.nocturna.full_moon.reverted"), true);
        }

        // 3. Moon Servant tax in human form during full moon night
        if (TransformationRules.shouldApplyMoonServantTax(
                player.isCreative(), isFullMoonNight, trans.isHuman(), hasMoonServant, hasVoluntary)) {
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0, true, false, true));
            player.addEffect(new MobEffectInstance(MobEffects.HUNGER, 60, 0, true, false, true));
        }

        // 4. Moon Pendant recharge is handled every server tick in tickMoonPendantRecharge(...)

        // 5. Lunar / Daylight attribute modifiers & full moon ambient particles
        LunarModifierRules.LunarFormState lunarState = TransformationManager.syncLunarModifiers(player);
        if (lunarState == LunarModifierRules.LunarFormState.FULL_MOON_APEX) {
            level.sendParticles(
                    ParticleTypes.END_ROD,
                    player.getX(),
                    player.getY() + player.getBbHeight() * 0.5,
                    player.getZ(),
                    3,
                    0.35D,
                    0.45D,
                    0.35D,
                    0.01D
            );
        }
    }

    private static void tickMoonPendantRecharge(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel level)) {
            PENDANT_RECHARGE_TRACKER.reset(player.getUUID());
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        boolean isWerewolf = trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
        boolean isOverworld = level.dimension() == Level.OVERWORLD;
        boolean isNight = MoonPhaseHelper.isNight(level.getOverworldClockTime());
        boolean canSeeSky = isOverworld && level.canSeeSky(player.blockPosition());
        boolean hasMatchingPendant = prog.getActivePendantId()
                .map(id -> hasMatchingBoundPendantInInventory(player, id))
                .orElse(false);

        boolean conditionsMet = cz.wolfyr.nocturna.core.transformation.MoonPendantRechargeTracker.canRecharge(
                player.isAlive() && !player.isDeadOrDying(),
                isWerewolf,
                isOverworld,
                isNight,
                canSeeSky,
                hasMatchingPendant,
                prog.getPendantCharges(),
                PlayerProgression.MAX_PENDANT_CHARGES
        );

        if (PENDANT_RECHARGE_TRACKER.tick(player.getUUID(), conditionsMet)) {
            player.setData(ModAttachments.PROGRESSION, prog.withPendantCharges(PlayerProgression.MAX_PENDANT_CHARGES));
            player.syncData(ModAttachments.PROGRESSION);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 1.25F);
            level.sendParticles(
                    ParticleTypes.END_ROD,
                    player.getX(),
                    player.getY() + player.getBbHeight() * 0.6,
                    player.getZ(),
                    12,
                    0.35D,
                    0.35D,
                    0.35D,
                    0.02D
            );
        }
    }

    private static boolean hasMatchingBoundPendantInInventory(ServerPlayer player, UUID activePendantId) {
        if (cz.wolfyr.nocturna.core.item.MoonPendantItem.isMatchingBoundPendant(
                player.getOffhandItem(), player.getUUID(), activePendantId)) {
            return true;
        }
        var inv = player.getInventory();
        for (int i = 0; i < net.minecraft.world.entity.player.Inventory.INVENTORY_SIZE; i++) {
            if (cz.wolfyr.nocturna.core.item.MoonPendantItem.isMatchingBoundPendant(
                    inv.getItem(i), player.getUUID(), activePendantId)) {
                return true;
            }
        }
        return cz.wolfyr.nocturna.core.compat.CuriosCompat.findEquippedItem(
                player,
                stack -> cz.wolfyr.nocturna.core.item.MoonPendantItem.isMatchingBoundPendant(
                        stack, player.getUUID(), activePendantId)
        ).isPresent();
    }

    @SubscribeEvent
    public static void onLivingEquipmentChange(LivingEquipmentChangeEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        EquipmentSlot slot = event.getSlot();
        if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
            HunterEquipmentService.syncSetBonusModifiers(player);
        }
        if (player.isCreative()) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF) || trans.isHuman()) {
            return;
        }
        ItemStack newStack = event.getTo();
        if (slot == EquipmentSlot.CHEST) {
            TransformationManager.syncWolfArmorAttribute(player);
        }
        if (newStack.isEmpty()) {
            return;
        }

        boolean disallow = false;
        if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR) {
            boolean wolfArmor = TransformationManager.isWolfFormArmor(newStack);
            if (!TransformationRules.isArmorAllowedInForm(trans.getActiveFormId(), slot, wolfArmor)) {
                disallow = true;
            }
        } else if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF) && slot == EquipmentSlot.OFFHAND) {
            disallow = true;
        } else if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)
                && (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND)
                && !TransformationManager.isAllowedInDireHand(newStack)) {
            disallow = true;
        }

        if (disallow) {
            player.setItemSlot(slot, ItemStack.EMPTY);
            if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)
                    && (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND)) {
                player.drop(newStack.copy(), false);
            } else {
                TransformationManager.moveOrDropItem(player, newStack.copy());
            }
        }
    }

    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)) {
            ItemStack stack = event.getItemStack();
            if (!TransformationManager.isWolfFormArmor(stack)) {
                return;
            }

            ItemStack currentChest = player.getItemBySlot(EquipmentSlot.CHEST);
            ItemStack toEquip = stack.copyWithCount(1);
            player.setItemSlot(EquipmentSlot.CHEST, toEquip);
            if (!player.isCreative()) {
                stack.shrink(1);
            }
            if (!currentChest.isEmpty()) {
                TransformationManager.moveOrDropItem(player, currentChest);
            }
            player.level().playSound(null, player.blockPosition(), SoundEvents.ARMOR_EQUIP_WOLF.value(), SoundSource.PLAYERS, 1.0F, 1.0F);
            TransformationManager.syncWolfArmorAttribute(player);
            event.setCanceled(true);
            return;
        }

        if (event.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND
                && player.isShiftKeyDown()
                && trans.isArchetype(NocturnaConstants.ARCHETYPE_HUNTER)
                && player.getData(ModAttachments.PROGRESSION).hasAbility(cz.wolfyr.nocturna.core.skill.HunterSkills.WEAPON_COATINGS)) {
            ItemStack mainHand = player.getMainHandItem();
            ItemStack offHand = player.getOffhandItem();
            boolean isMeleeWeapon = mainHand.getItem() instanceof cz.wolfyr.nocturna.core.item.DaggerItem
                    || mainHand.is(net.minecraft.tags.ItemTags.SWORDS)
                    || mainHand.is(net.minecraft.tags.ItemTags.AXES)
                    || mainHand.has(net.minecraft.core.component.DataComponents.WEAPON);
            boolean isSilverIngot = offHand.is(ModItems.SILVER_INGOT.get());
            boolean isSilverNugget = offHand.is(ModItems.SILVER_NUGGET.get());
            if (isMeleeWeapon && (isSilverIngot || isSilverNugget)) {
                int hits = isSilverIngot
                        ? cz.wolfyr.nocturna.core.item.WeaponCoatingData.INGOT_HITS
                        : cz.wolfyr.nocturna.core.item.WeaponCoatingData.NUGGET_HITS;
                mainHand.set(
                        cz.wolfyr.nocturna.core.item.ModDataComponents.WEAPON_COATING.get(),
                        new cz.wolfyr.nocturna.core.item.WeaponCoatingData(
                                cz.wolfyr.nocturna.core.item.WeaponCoatingData.CoatingType.SILVER,
                                hits
                        )
                );
                if (!player.isCreative()) {
                    offHand.shrink(1);
                }
                player.level().playSound(null, player.blockPosition(), SoundEvents.HONEYCOMB_WAX_ON, SoundSource.PLAYERS, 1.0F, 1.1F);
                player.sendSystemMessage(Component.translatable("message.nocturna.hunter.coating_applied", hits));
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative()) {
            return;
        }
        if (event.getInflictedDamage() <= 0.0F) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)) {
            return;
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (TransformationManager.isWolfFormArmor(chest) && chest.isDamageableItem()) {
            chest.hurtAndBreak(1, player, EquipmentSlot.CHEST);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer dyingPlayer
                && dyingPlayer.level() instanceof ServerLevel dyingLevel) {
            SkillService.clearAllArchetypeState(dyingPlayer);
            HunterEquipmentService.removeAllSetBonusModifiers(dyingPlayer);
            PENDANT_RECHARGE_TRACKER.reset(dyingPlayer.getUUID());
            PlayerTransformation trans = dyingPlayer.getData(ModAttachments.TRANSFORMATION);
            PlayerProgression prog = dyingPlayer.getData(ModAttachments.PROGRESSION);
            long dayTime = dyingLevel.getOverworldClockTime();
            long currentDay = MoonPhaseHelper.getDayNumber(dayTime);
            boolean isNight = MoonPhaseHelper.isNight(dayTime);
            boolean isFullMoon = MoonPhaseHelper.isFullMoon((int) Math.floorMod(currentDay, 8L));

            boolean canResetAsNotWorthy = !trans.hasArchetype() || trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
            if (canResetAsNotWorthy && WerewolfInfectionRules.isNotWorthyOnDeath(
                    dyingPlayer.hasEffect(ModMobEffects.WOLF_GIFT),
                    event.getSource().is(LYCANTHROPY_REJECTION_KEY),
                    trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF),
                    prog.getFirstFullMoonTrialDay(),
                    currentDay,
                    isNight,
                    isFullMoon)) {
                dyingPlayer.removeEffect(ModMobEffects.WOLF_GIFT);
                if (trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
                    TransformationManager.clearArchetype(dyingPlayer);
                    dyingPlayer.syncData(ModAttachments.TRANSFORMATION);
                    dyingPlayer.syncData(ModAttachments.PROGRESSION);
                }
                NOT_WORTHY_RESPAWN_PLAYERS.add(dyingPlayer.getUUID());
            }
            return;
        }

        if (!(event.getEntity() instanceof Monster) || !(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        long dayTime = level.getOverworldClockTime();
        boolean isFullMoonNight = MoonPhaseHelper.isNight(dayTime)
                && MoonPhaseHelper.isFullMoon((int) Math.floorMod(MoonPhaseHelper.getDayNumber(dayTime), 8L));
        var quests = player.getData(ModAttachments.QUESTS);
        boolean hasBloodpact = quests.getActiveHiddenPassive()
                .map(cz.wolfyr.nocturna.core.quest.QuestService.PASSIVE_BLOODPACT::equals)
                .orElse(false);
        boolean isLycanthropeVictim = event.getEntity() instanceof cz.wolfyr.nocturna.core.entity.WildWerewolfEntity
                || (event.getEntity() instanceof Player vp && vp.getData(ModAttachments.TRANSFORMATION).isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF));

        int xp = cz.wolfyr.nocturna.core.progression.ProgressionMath.calculateKillXp(
                trans, true, isFullMoonNight, hasBloodpact, isLycanthropeVictim);
        if (xp <= 0) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        player.setData(ModAttachments.PROGRESSION, prog.addExperience(xp));
        player.syncData(ModAttachments.PROGRESSION);
    }

    /**
     * Computes kill XP based on the killer's archetype.
     * Werewolf gains XP only while transformed; Hunter gains XP in human form from hostile kills.
     */
    public static int calculateKillXp(
            PlayerTransformation trans,
            boolean isHostileMonster,
            boolean isFullMoonNight,
            boolean hasBloodpact,
            boolean isLycanthropeVictim
    ) {
        if (!isHostileMonster || trans == null) {
            return 0;
        }
        if (trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            if (trans.isHuman()) {
                return 0;
            }
            int xp = TransformationRules.calculateFullMoonXp(10, true, isFullMoonNight);
            if (hasBloodpact && isLycanthropeVictim) {
                xp = Math.round(xp * 1.5F);
            }
            return xp;
        }
        if (trans.isArchetype(NocturnaConstants.ARCHETYPE_HUNTER)) {
            return 10;
        }
        return 0;
    }

    @SubscribeEvent
    public static void onUseItemFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative()) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        if (prog.hasAbility(WerewolfSkills.HUMAN_METABOLISM)) {
            return;
        }

        Item item = event.getItem().getItem();
        FoodData foodData = player.getFoodData();
        if (RAW_MEATS.contains(item)) {
            // Boost raw meat to cooked meat nutrition and remove raw chicken hunger
            foodData.eat(4, 0.5F);
            if (item == Items.CHICKEN) {
                player.removeEffect(MobEffects.HUNGER);
            }
        } else if (COOKED_MEATS.contains(item)) {
            // Reduce cooked meat nutrition down to raw meat level
            foodData.setFoodLevel(Math.max(0, foodData.getFoodLevel() - 4));
            foodData.setSaturation(Math.max(0.0F, foodData.getSaturationLevel() - 4.0F));
        }
    }

    private static final ThreadLocal<Boolean> WOLF_UNARMED_ATTACK_GUARD = ThreadLocal.withInitial(() -> false);

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        PlayerTransformation trans = player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
        if (trans == null || !trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            return;
        }
        float toolSpeed = held.getDestroySpeed(event.getState());
        if (toolSpeed > 1.0F) {
            event.setNewSpeed(event.getOriginalSpeed() / toolSpeed);
        }
    }

    @SubscribeEvent
    public static void onAttackEntity(AttackEntityEvent event) {
        if (WOLF_UNARMED_ATTACK_GUARD.get()) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)) {
            return;
        }
        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) {
            return;
        }

        // Cancel weapon attack and perform an unarmed wolf bite without weapon damage, enchants, or durability loss
        event.setCanceled(true);
        WOLF_UNARMED_ATTACK_GUARD.set(true);
        try {
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            held.forEachModifier(EquipmentSlot.MAINHAND, (holder, modifier) -> {
                var inst = player.getAttribute(holder);
                if (inst != null) {
                    inst.removeModifier(modifier.id());
                }
            });
            player.attack(event.getTarget());
        } finally {
            player.setItemSlot(EquipmentSlot.MAINHAND, held);
            held.forEachModifier(EquipmentSlot.MAINHAND, (holder, modifier) -> {
                var inst = player.getAttribute(holder);
                if (inst != null && !inst.hasModifier(modifier.id())) {
                    inst.addTransientModifier(modifier);
                }
            });
            WOLF_UNARMED_ATTACK_GUARD.set(false);
        }
    }

    private static void tickPlayerCooldowns(ServerPlayer player) {
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        if (!prog.hasAnyCooldown()) {
            return;
        }

        int activeTimerBefore = prog.getCooldown(WerewolfSkills.BESTIAL_RAGE_TIMER);
        int hyperBefore = prog.getCooldown(WerewolfSkills.HYPER_ARMOR_TIMER);
        int survivalSpeedBefore = prog.getCooldown(WerewolfSkills.SURVIVAL_INSTINCT_SPEED_TIMER);
        int berserkBefore = prog.getCooldown(cz.wolfyr.nocturna.core.skill.HunterSkills.BERSERK_TIMER);
        int ironWillBefore = prog.getCooldown(cz.wolfyr.nocturna.core.skill.HunterSkills.IRON_WILL_TIMER);
        PlayerProgression ticked = prog.tickCooldowns();
        int activeTimerAfter = ticked.getCooldown(WerewolfSkills.BESTIAL_RAGE_TIMER);
        int hyperAfter = ticked.getCooldown(WerewolfSkills.HYPER_ARMOR_TIMER);
        int survivalSpeedAfter = ticked.getCooldown(WerewolfSkills.SURVIVAL_INSTINCT_SPEED_TIMER);
        int berserkAfter = ticked.getCooldown(cz.wolfyr.nocturna.core.skill.HunterSkills.BERSERK_TIMER);
        int ironWillAfter = ticked.getCooldown(cz.wolfyr.nocturna.core.skill.HunterSkills.IRON_WILL_TIMER);

        // Remove transient modifiers when active duration expires
        if (activeTimerBefore > 0 && activeTimerAfter == 0) {
            SkillService.removeBestialRageModifiers(player);
        }
        if (hyperBefore > 0 && hyperAfter == 0) {
            SkillService.removeHyperArmorModifiers(player);
        }
        if (survivalSpeedBefore > 0 && survivalSpeedAfter == 0) {
            SkillService.removeSurvivalInstinctModifiers(player);
        }
        if (berserkBefore > 0 && berserkAfter == 0) {
            SkillService.removeBerserkModifiers(player);
        }
        if (ironWillBefore > 0 && ironWillAfter == 0) {
            SkillService.removeIronWillModifiers(player);
        }

        player.setData(ModAttachments.PROGRESSION, ticked);

        // Network optimization: do not sync every tick (20x/s).
        // Synchronize only when a cooldown expires or once per second (player.tickCount % 20 == 0).
        boolean anyExpired = prog.getCooldowns().size() != ticked.getCooldowns().size();
        boolean periodicSecondSync = (player.tickCount % 20 == 0);

        if (anyExpired || periodicSecondSync) {
            player.syncData(ModAttachments.PROGRESSION);
        }
    }

    @SubscribeEvent
    public static void onLivingIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        var source = event.getSource();
        boolean weaponIsSilver = isSilverAttack(source);
        ItemStack attackingWeapon = getAttackingWeapon(source);
        cz.wolfyr.nocturna.core.item.WeaponCoatingData coating = attackingWeapon.isEmpty()
                ? null
                : attackingWeapon.get(cz.wolfyr.nocturna.core.item.ModDataComponents.WEAPON_COATING.get());

        boolean hasHunterArms = false;
        boolean hasWeightedStrike = false;
        boolean isHunterWeapon = !attackingWeapon.isEmpty()
                && (attackingWeapon.getItem() instanceof cz.wolfyr.nocturna.core.item.DaggerItem
                || attackingWeapon.getItem() instanceof net.minecraft.world.item.CrossbowItem);
        boolean isHeavyWeapon = isHeavyHunterWeapon(attackingWeapon);
        float attackStrengthScale = 0.0F;
        if (source.getEntity() instanceof ServerPlayer attacker) {
            attackStrengthScale = attacker.getAttackStrengthScale(0.5F);
            PlayerTransformation attackerTrans = attacker.getData(ModAttachments.TRANSFORMATION);
            if (attackerTrans.isArchetype(NocturnaConstants.ARCHETYPE_HUNTER)) {
                PlayerProgression attackerProg = attacker.getData(ModAttachments.PROGRESSION);
                hasHunterArms = attackerProg.hasAbility(cz.wolfyr.nocturna.core.skill.HunterSkills.HUNTER_ARMS);
                hasWeightedStrike = attackerProg.hasAbility(cz.wolfyr.nocturna.core.skill.HunterSkills.WEIGHTED_STRIKE);
            }
        }

        if (!isSilverAlreadyApplied(source)) {
            float resolved = SilverCombatRules.resolveHunterCombatDamage(
                    event.getAmount(),
                    SilverCombatRules.isSilverSensitive(entity),
                    weaponIsSilver,
                    coating,
                    hasHunterArms,
                    isHunterWeapon,
                    hasWeightedStrike,
                    isHeavyWeapon,
                    attackStrengthScale
            );
            if (resolved != event.getAmount()) {
                event.setAmount(resolved);
            }
        }

        // Hunter's Signet ring: +10% melee damage vs. silver-sensitive targets (capped at +2.5F, single-resolution)
        if (source.getEntity() instanceof ServerPlayer attacker) {
            boolean signetActive = HunterEquipmentService.hasActiveRing(attacker, ModItems.HUNTERS_SIGNET.get());
            float withSignet = HunterEquipmentRules.applyHuntersSignetMeleeBonus(
                    event.getAmount(),
                    signetActive,
                    source.isDirect(),
                    SilverCombatRules.isSilverSensitive(entity)
            );
            if (withSignet != event.getAmount()) {
                event.setAmount(withSignet);
            }

            // Hunter Attack Light & Marksman specialization combat hooks
            PlayerTransformation attackerTrans = attacker.getData(ModAttachments.TRANSFORMATION);
            if (attackerTrans.isArchetype(NocturnaConstants.ARCHETYPE_HUNTER)) {
                PlayerProgression attackerProg = attacker.getData(ModAttachments.PROGRESSION);

                // Hunter Cloak breaks immediately when the Hunter attacks
                if (attackerProg.getCooldown(cz.wolfyr.nocturna.core.skill.HunterSkills.HUNTER_CLOAK_TIMER) > 0) {
                    SkillService.breakHunterCloak(attacker);
                }

                // Backstab (T4 Light): melee attack from behind target (+35%, capped at +6.0F)
                if (source.isDirect() && attackerProg.hasAbility(cz.wolfyr.nocturna.core.skill.HunterSkills.BACKSTAB)) {
                    var targetLook = entity.getLookAngle();
                    boolean fromBehind = HunterSpecializationRules.isBackstabPosition(
                            attacker.getX(), attacker.getZ(),
                            entity.getX(), entity.getZ(),
                            targetLook.x, targetLook.z
                    );
                    float afterBackstab = HunterSpecializationRules.applyBackstabBonus(
                            event.getAmount(), true, true, fromBehind
                    );
                    if (afterBackstab != event.getAmount()) {
                        event.setAmount(afterBackstab);
                    }
                }

                // Marksman ranged bonuses (Crossbow Handling, Measured Shot, Piercing Shot)
                if (source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow) {
                    if (attackerProg.hasAbility(cz.wolfyr.nocturna.core.skill.HunterSkills.CROSSBOW_HANDLING)) {
                        event.setAmount(HunterSpecializationRules.applyCrossbowHandlingBonus(event.getAmount(), true, true));
                    }
                    if (attackerProg.hasAbility(cz.wolfyr.nocturna.core.skill.HunterSkills.MEASURED_SHOT)) {
                        var arrowData = arrow.getPersistentData();
                        double dist;
                        if (arrowData.contains(SkillService.KEY_SHOT_ORIGIN_X)) {
                            double ox = arrowData.getDoubleOr(SkillService.KEY_SHOT_ORIGIN_X, attacker.getX());
                            double oy = arrowData.getDoubleOr(SkillService.KEY_SHOT_ORIGIN_Y, attacker.getY());
                            double oz = arrowData.getDoubleOr(SkillService.KEY_SHOT_ORIGIN_Z, attacker.getZ());
                            double dx = entity.getX() - ox;
                            double dy = entity.getY() - oy;
                            double dz = entity.getZ() - oz;
                            dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                        } else {
                            dist = attacker.distanceTo(entity);
                        }
                        event.setAmount(HunterSpecializationRules.applyMeasuredShotBonus(event.getAmount(), true, true, dist));
                    }
                    if (arrow.getPersistentData().getBooleanOr(SkillService.KEY_PIERCING_SHOT_ARROW, false)) {
                        event.setAmount(HunterSpecializationRules.applyPiercingShotBonus(event.getAmount(), true));
                    }
                }

                // Marker (T5 Marksman): +15% bonus damage against targets marked by this Hunter
                if (entity.level() instanceof ServerLevel serverLevel) {
                    var targetData = entity.getPersistentData();
                    long markedUntil = targetData.getLongOr(SkillService.KEY_MARKED_UNTIL, 0L);
                    if (markedUntil > serverLevel.getGameTime()
                            && attacker.getUUID().toString().equals(targetData.getStringOr(SkillService.KEY_MARKED_BY_UUID, ""))) {
                        event.setAmount(HunterSpecializationRules.applyMarkerBonus(event.getAmount(), true));
                    }
                }
            }
        }

        // Decrement finite-hit weapon coating on valid hits
        if (coating != null && coating.isActive() && event.getAmount() > 0.0F && !attackingWeapon.isEmpty()) {
            var nextCoating = coating.consumeHit();
            if (nextCoating.isPresent()) {
                attackingWeapon.set(cz.wolfyr.nocturna.core.item.ModDataComponents.WEAPON_COATING.get(), nextCoating.get());
            } else {
                attackingWeapon.remove(cz.wolfyr.nocturna.core.item.ModDataComponents.WEAPON_COATING.get());
            }
        }

        if (!(entity instanceof ServerPlayer target)) {
            return;
        }

        // Silver Vanguard full-set defense: -15% incoming damage from silver-sensitive supernatural foes
        float afterVanguard = HunterEquipmentRules.applySilverVanguardDefense(
                event.getAmount(),
                HunterEquipmentService.isWearingFullSilverVanguard(target),
                SilverCombatRules.isSilverSensitive(source.getEntity())
        );
        if (afterVanguard != event.getAmount()) {
            event.setAmount(afterVanguard);
        }

        // Silver Ward Ring: -15% incoming Poison or Wither damage (single-resolution)
        boolean incomingPoison = source.is(net.minecraft.world.damagesource.DamageTypes.MAGIC)
                && target.hasEffect(MobEffects.POISON);
        boolean incomingWither = source.is(net.minecraft.world.damagesource.DamageTypes.WITHER);
        float afterWardRing = HunterEquipmentRules.applySilverWardRingReduction(
                event.getAmount(),
                HunterEquipmentService.hasActiveRing(target, ModItems.SILVER_WARD_RING.get()),
                incomingPoison || incomingWither
        );
        if (afterWardRing != event.getAmount()) {
            event.setAmount(afterWardRing);
        }

        PlayerTransformation trans = target.getData(ModAttachments.TRANSFORMATION);
        PlayerProgression prog = target.getData(ModAttachments.PROGRESSION);
        boolean targetIsHunter = trans.isArchetype(NocturnaConstants.ARCHETYPE_HUNTER);
        if (targetIsHunter) {
            boolean isPoison = event.getSource().is(net.minecraft.world.damagesource.DamageTypes.MAGIC)
                    && target.hasEffect(MobEffects.POISON);
            if (isPoison && prog.hasAbility(cz.wolfyr.nocturna.core.skill.HunterSkills.POISON_TOLERANCE)) {
                event.setAmount(SkillService.applyHunterPoisonTolerance(event.getAmount(), true));
            }
            if (event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_EXPLOSION)
                    && prog.hasAbility(cz.wolfyr.nocturna.core.skill.HunterSkills.BLAST_PADDING)) {
                event.setAmount(SkillService.applyHunterBlastPadding(event.getAmount(), true));
            }
            if (event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)
                    && prog.hasAbility(cz.wolfyr.nocturna.core.skill.HunterSkills.WATCHFUL_GUARD)) {
                event.setAmount(HunterSpecializationRules.applyWatchfulGuardProjectileReduction(
                        event.getAmount(),
                        true,
                        true,
                        SkillService.hasShieldOrArmor(target)
                ));
            }
            if (prog.getCooldown(cz.wolfyr.nocturna.core.skill.HunterSkills.IRON_WILL_TIMER) > 0) {
                event.setAmount(SkillService.applyIronWillDamageReduction(event.getAmount(), true));
            }
            return;
        }

        boolean targetIsWerewolf = trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF);
        if (!targetIsWerewolf) {
            return;
        }

        float amount = event.getAmount();

        // Poison & Wither reductions
        boolean isPoison = event.getSource().is(net.minecraft.world.damagesource.DamageTypes.MAGIC)
                && target.hasEffect(MobEffects.POISON);
        boolean isWither = event.getSource().is(net.minecraft.world.damagesource.DamageTypes.WITHER);
        amount = WerewolfAbilityRules.applyPoisonWitherMultiplier(
                amount,
                isPoison,
                isWither,
                prog.hasAbility(WerewolfSkills.POISON_REDUCTION_1),
                prog.hasAbility(WerewolfSkills.POISON_REDUCTION_2),
                prog.hasAbility(WerewolfSkills.WITHER_REDUCTION)
        );

        // Defensive active/triggered reductions (Hyper Armor vs Survival Instinct, never stacked)
        boolean hyperArmorActive = prog.getCooldown(WerewolfSkills.HYPER_ARMOR_TIMER) > 0;
        boolean survivalInstinctActive = prog.getCooldown(WerewolfSkills.SURVIVAL_INSTINCT_TIMER) > 0;
        amount = WerewolfAbilityRules.applyDefensiveAbilityReduction(
                amount,
                hyperArmorActive,
                survivalInstinctActive,
                weaponIsSilver
        );

        if (amount != event.getAmount()) {
            event.setAmount(amount);
        }

        // Trigger Survival Instinct if health drops to or below 15%
        if (prog.hasAbility(WerewolfSkills.SURVIVAL_INSTINCT)
                && WerewolfAbilityRules.shouldTriggerSurvivalInstinct(
                        target.getHealth() - amount,
                        target.getMaxHealth(),
                        prog.isCooldownReady(WerewolfSkills.SURVIVAL_INSTINCT))) {
            SkillService.triggerSurvivalInstinct(target);
        }
    }

    private static ItemStack getAttackingWeapon(net.minecraft.world.damagesource.DamageSource source) {
        if (source.getDirectEntity() instanceof cz.wolfyr.nocturna.core.entity.ThrownDaggerEntity thrownDagger) {
            return thrownDagger.getDaggerStack();
        }
        if (source.getEntity() instanceof LivingEntity attacker) {
            var ctx = cz.wolfyr.nocturna.core.combat.CombatAttackContext.currentFor(attacker);
            return ctx != null ? ctx.weaponStack() : attacker.getMainHandItem();
        }
        return ItemStack.EMPTY;
    }

    private static boolean isSilverAttack(net.minecraft.world.damagesource.DamageSource source) {
        if (source.getDirectEntity() instanceof cz.wolfyr.nocturna.core.entity.ThrownDaggerEntity thrownDagger) {
            return thrownDagger.getDaggerStack().is(ModItems.SILVER_WEAPONS);
        }
        if (source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.AbstractArrow arrow) {
            var data = arrow.getPersistentData();
            if (data.getBooleanOr(cz.wolfyr.nocturna.core.item.SilverArrowItem.KEY_SILVER_ARROW, false)
                    || data.getBooleanOr(SkillService.KEY_PIERCING_SHOT_ARROW, false)) {
                return true;
            }
        }
        if (source.getEntity() instanceof LivingEntity attacker) {
            var ctx = cz.wolfyr.nocturna.core.combat.CombatAttackContext.currentFor(attacker);
            ItemStack weapon = ctx != null ? ctx.weaponStack() : attacker.getMainHandItem();
            return !weapon.isEmpty() && weapon.is(ModItems.SILVER_WEAPONS);
        }
        return false;
    }

    private static boolean isSilverAlreadyApplied(net.minecraft.world.damagesource.DamageSource source) {
        if (source.getDirectEntity() instanceof cz.wolfyr.nocturna.core.entity.ThrownDaggerEntity) {
            return true;
        }
        if (source.getEntity() instanceof LivingEntity attacker) {
            var ctx = cz.wolfyr.nocturna.core.combat.CombatAttackContext.currentFor(attacker);
            return ctx != null && ctx.silverAlreadyApplied();
        }
        return false;
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(event.getTarget() instanceof Wolf wolf) || wolf.isTame()) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return;
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        if (!prog.hasAbility(WerewolfSkills.WOLF_MASTER)) {
            return;
        }

        ItemStack stack = player.getItemInHand(event.getHand());
        boolean isBeastForm = trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)
                || trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE);

        if (stack.is(Items.BONE)) {
            if (!player.getAbilities().instabuild) {
                stack.shrink(1);
            }
            wolf.tame(player);
            wolf.setInSittingPose(false);
            wolf.level().broadcastEntityEvent(wolf, (byte) 7);
            event.setCanceled(true);
        } else if (stack.isEmpty() && isBeastForm) {
            if (player.getRandom().nextFloat() < 0.40F) {
                wolf.tame(player);
                wolf.setInSittingPose(false);
                wolf.level().broadcastEntityEvent(wolf, (byte) 7);
            } else {
                wolf.level().broadcastEntityEvent(wolf, (byte) 6);
            }
            event.setCanceled(true);
        }
    }

    private static boolean isHeavyHunterWeapon(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        var item = stack.getItem();
        return item == cz.wolfyr.nocturna.core.item.ModItems.IRON_TWO_HANDED_SWORD.get()
                || item == cz.wolfyr.nocturna.core.item.ModItems.SILVER_TWO_HANDED_SWORD.get()
                || item == cz.wolfyr.nocturna.core.item.ModItems.IRON_WIDE_SWORD.get()
                || item == cz.wolfyr.nocturna.core.item.ModItems.SILVER_WIDE_SWORD.get()
                || item == cz.wolfyr.nocturna.core.item.ModItems.IRON_NODACHI.get()
                || item == cz.wolfyr.nocturna.core.item.ModItems.SILVER_NODACHI.get()
                || item == cz.wolfyr.nocturna.core.item.ModItems.IRON_DOUBLE_AXE.get()
                || item == cz.wolfyr.nocturna.core.item.ModItems.SILVER_DOUBLE_AXE.get()
                || item == cz.wolfyr.nocturna.core.item.ModItems.IRON_WAR_HAMMER.get()
                || item == cz.wolfyr.nocturna.core.item.ModItems.SILVER_WAR_HAMMER.get();
    }
}
