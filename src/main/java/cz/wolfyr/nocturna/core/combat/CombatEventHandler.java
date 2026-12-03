package cz.wolfyr.nocturna.core.combat;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.effect.ModMobEffects;
import cz.wolfyr.nocturna.core.skill.WerewolfSkills;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.core.weapon.NocturnaWeaponItem;
import cz.wolfyr.nocturna.core.weapon.WeaponRequirement;
import cz.wolfyr.nocturna.core.weapon.WeaponRules;
import cz.wolfyr.nocturna.hunters.entity.HunterEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingEquipmentChangeEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-authoritative combat event listener for Werewolf Attack branch passive abilities:
 * - Bleeding: 10% chance to apply or deepen Bleeding on melee hits.
 * - Rending Slashes: damages a random worn piece of armor on target (with a 2.5% chance for severe wear).
 * - Bloodlust: restores 1 food & 0.3f saturation with a 1-second internal per-player cooldown.
 */
public final class CombatEventHandler {

    public static final List<EquipmentSlot> ARMOR_SLOTS = List.of(
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    );

    private static final Map<UUID, BlockSession> BLOCK_SESSIONS = new ConcurrentHashMap<>();

    private record BlockSession(
            InteractionHand hand,
            Item item,
            int startTick,
            int lastUseTicks,
            float blockedDamage,
            int blockedHits
    ) {}

    /**
     * Damage pipeline order in {@code LivingDamageEvent.Pre}:
     * 1. Apply attacker's mainhand {@link NocturnaWeaponItem} multiplier to {@code event.getNewDamage()}
     *    (skipped for synthetic offhand dagger or secondary cleave hits via {@link CombatAttackContext}).
     * 2. Evaluate defender's weapon block against {@code event.getNewDamage()} if the damage source
     *    does not bypass shields/invulnerability and originates from the defender's front hemisphere.
     */
    @SubscribeEvent
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) {
            return;
        }

        DamageSource source = event.getSource();
        if (source.isDirect() && source.getEntity() instanceof LivingEntity attacker) {
            CombatAttackContext.Entry ctx = CombatAttackContext.currentFor(attacker);
            if (ctx == null) {
                ItemStack mainHand = attacker.getMainHandItem();
                if (mainHand.getItem() instanceof NocturnaWeaponItem weaponItem) {
                    WeaponRequirement req = weaponItem.getRequirement();
                    boolean isCreative = attacker instanceof ServerPlayer sp && sp.isCreative();
                    boolean isHunter = isHunterAttacker(attacker);
                    boolean hasOffhand = !attacker.getOffhandItem().isEmpty();
                    boolean isUndeadOrSpirit = isUndeadOrSpirit(target);

                    float multiplier = WeaponRules.calculateDamageMultiplier(
                            req, isCreative, isHunter, hasOffhand, isUndeadOrSpirit
                    );
                    if (multiplier != 1.0F) {
                        event.setNewDamage(WeaponRules.applyDamageMultiplier(event.getNewDamage(), multiplier));
                    }

                    if (attacker instanceof ServerPlayer sp && WeaponRules.shouldShowHunterWarning(req, isCreative, isHunter)) {
                        sp.sendSystemMessage(
                                Component.translatable("message.nocturna.weapon.hunter_required").withStyle(ChatFormatting.RED),
                                true
                        );
                    }
                }
            } else if (ctx.kind() == CombatAttackContext.AttackKind.CLEAVE
                    && ctx.weaponStack().getItem() instanceof NocturnaWeaponItem weaponItem) {
                float targetMultiplier = WeaponRules.calculateTargetWeaponMultiplier(
                        weaponItem.getRequirement(),
                        isUndeadOrSpirit(target)
                );
                if (targetMultiplier != 1.0F) {
                    event.setNewDamage(WeaponRules.applyDamageMultiplier(event.getNewDamage(), targetMultiplier));
                }
            }
        }

        if (target instanceof ServerPlayer defender) {
            if (!defender.isUsingItem()) {
                BLOCK_SESSIONS.remove(defender.getUUID());
            } else if (event.getNewDamage() > 0.0F) {
                ItemStack useStack = defender.getUseItem();
                if (useStack.getItem() instanceof NocturnaWeaponItem blockWeapon
                        && blockWeapon.getRequirement().canBlock()
                        && canBlockDamageSource(defender, source)) {
                    InteractionHand usedHand = defender.getUsedItemHand();
                    int useTicks = defender.getTicksUsingItem();
                    int startTick = defender.tickCount - useTicks;
                    BlockSession prev = BLOCK_SESSIONS.get(defender.getUUID());
                    if (prev == null
                            || prev.hand() != usedHand
                            || prev.item() != useStack.getItem()
                            || useTicks < prev.lastUseTicks()
                            || Math.abs(startTick - prev.startTick()) > 2) {
                        prev = new BlockSession(usedHand, useStack.getItem(), startTick, useTicks, 0.0F, 0);
                    }
                    WeaponRules.BlockOutcome outcome = WeaponRules.evaluateBlock(
                            blockWeapon.getRequirement(),
                            event.getNewDamage(),
                            prev.blockedDamage(),
                            prev.blockedHits()
                    );
                    event.setNewDamage(outcome.resultingDamage());

                    EquipmentSlot usedSlot = usedHand == InteractionHand.MAIN_HAND
                            ? EquipmentSlot.MAINHAND
                            : EquipmentSlot.OFFHAND;
                    useStack.hurtAndBreak(1, defender, usedSlot);

                    if (outcome.exhausted()) {
                        BLOCK_SESSIONS.remove(defender.getUUID());
                        defender.stopUsingItem();
                        defender.getCooldowns().addCooldown(useStack, 40);
                        defender.level().playSound(null, defender.blockPosition(), SoundEvents.SHIELD_BREAK.value(), SoundSource.PLAYERS, 0.9F, 1.0F);
                    } else {
                        BLOCK_SESSIONS.put(defender.getUUID(), new BlockSession(
                                usedHand, useStack.getItem(), prev.startTick(), useTicks,
                                outcome.newBlockedDamage(), outcome.newBlockedHits()
                        ));
                        defender.level().playSound(null, defender.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.9F, 1.0F);
                    }
                }
            }
        }
    }

    private static boolean canBlockDamageSource(ServerPlayer defender, DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_SHIELD) || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        if (source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0) {
            return false;
        }
        return WeaponRules.isFrontalAttack(
                defender.position(),
                defender.getEyePosition(),
                defender.calculateViewVector(0.0F, defender.getYHeadRot()),
                defender.getLookAngle(),
                source.getSourcePosition()
        );
    }

    @SubscribeEvent
    public static void onUseItemStop(LivingEntityUseItemEvent.Stop event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BLOCK_SESSIONS.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onUseItemFinish(LivingEntityUseItemEvent.Finish event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BLOCK_SESSIONS.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onEquipmentChange(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && (event.getSlot() == EquipmentSlot.MAINHAND || event.getSlot() == EquipmentSlot.OFFHAND)) {
            BLOCK_SESSIONS.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            BLOCK_SESSIONS.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        BLOCK_SESSIONS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) {
            return;
        }
        float inflictedDamage = event.getInflictedDamage();
        if (inflictedDamage <= 0.0F) {
            return;
        }

        DamageSource source = event.getSource();
        if (!source.isDirect() || !(source.getEntity() instanceof LivingEntity livingAttacker)) {
            return;
        }

        CombatAttackContext.Entry ctx = CombatAttackContext.currentFor(livingAttacker);
        if (ctx == null) {
            ItemStack mainHand = livingAttacker.getMainHandItem();
            if (mainHand.getItem() instanceof NocturnaWeaponItem weaponItem) {
                applyWeaponEffects(livingAttacker, target, mainHand, weaponItem.getRequirement(), event.getOriginalDamage());
            }
        }

        if (!(livingAttacker instanceof ServerPlayer attacker)) {
            return;
        }

        PlayerTransformation trans = attacker.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return;
        }

        PlayerProgression prog = attacker.getData(ModAttachments.PROGRESSION);

        // 1. Bleeding passive: 10% chance to apply or deepen bleeding
        if (prog.hasAbility(WerewolfSkills.BLEEDING)) {
            if (attacker.getRandom().nextFloat() < 0.10F) {
                applyOrDeepenBleeding(target);
            }
        }

        // 2. Rending Slashes passive: damages a random worn armor piece
        if (prog.hasAbility(WerewolfSkills.RENDING_SLASHES)) {
            applyRendingSlashes(attacker, target, event.getInflictedDamage());
        }

        // 3. Bloodlust passive: restores +1 food, +0.3f saturation (1s internal cooldown)
        if (prog.hasAbility(WerewolfSkills.BLOODLUST)) {
            if (prog.isCooldownReady(WerewolfSkills.BLOODLUST)) {
                attacker.getFoodData().eat(new FoodProperties(1, 0.3F, true));
                PlayerProgression updatedProg = prog.setCooldown(WerewolfSkills.BLOODLUST, 20);
                attacker.setData(ModAttachments.PROGRESSION, updatedProg);
            }
        }
    }

    public static void applyOrDeepenBleeding(LivingEntity target) {
        if (target.hasEffect(ModMobEffects.BLEEDING)) {
            MobEffectInstance current = target.getEffect(ModMobEffects.BLEEDING);
            int currentAmp = current != null ? current.getAmplifier() : 0;
            int currentDepth = BleedingMath.amplifierToDepth(currentAmp);

            if (currentDepth < BleedingMath.MAX_DEPTH
                    && target.getRandom().nextFloat() < BleedingMath.getDeepenChance(currentDepth)) {
                int nextAmp = BleedingMath.nextAmplifier(currentAmp);
                int nextDepth = BleedingMath.amplifierToDepth(nextAmp);
                int duration = BleedingMath.getDurationTicks(nextDepth);
                target.addEffect(new MobEffectInstance(ModMobEffects.BLEEDING, duration, nextAmp));
                spawnBleedingDeepenParticles(target);
            } else {
                int duration = BleedingMath.getDurationTicks(currentDepth);
                target.addEffect(new MobEffectInstance(ModMobEffects.BLEEDING, duration, currentAmp));
            }
        } else {
            int depth = 1;
            int amp = BleedingMath.depthToAmplifier(depth);
            int duration = BleedingMath.getDurationTicks(depth);
            target.addEffect(new MobEffectInstance(ModMobEffects.BLEEDING, duration, amp));
        }
    }

    private static void spawnBleedingDeepenParticles(LivingEntity target) {
        if (target.level() instanceof net.minecraft.server.level.ServerLevel serverLevel) {
            serverLevel.sendParticles(
                    new net.minecraft.core.particles.DustParticleOptions(0xAA0000, 1.3F),
                    target.getX(),
                    target.getY() + target.getBbHeight() * 0.5,
                    target.getZ(),
                    18,
                    0.35, 0.35, 0.35,
                    0.08
            );
        }
    }

    public static void applyRendingSlashes(ServerPlayer attacker, LivingEntity target, float damageInflicted) {
        List<EquipmentSlot> validSlots = new ArrayList<>();
        for (EquipmentSlot slot : ARMOR_SLOTS) {
            ItemStack stack = target.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.isDamageableItem()) {
                validSlots.add(slot);
            }
        }

        if (validSlots.isEmpty()) {
            return;
        }

        EquipmentSlot chosenSlot = validSlots.get(attacker.getRandom().nextInt(validSlots.size()));
        ItemStack chosenPiece = target.getItemBySlot(chosenSlot);

        int durabilityDamage = Math.max(1, (int) (damageInflicted * 0.5F) + 1);
        // 2.5% chance for a severe rending cut
        if (attacker.getRandom().nextFloat() < 0.025F) {
            durabilityDamage *= 3;
        }

        chosenPiece.hurtAndBreak(durabilityDamage, target, chosenSlot);
    }

    private static void applyWeaponEffects(
            LivingEntity attacker,
            LivingEntity target,
            ItemStack weaponStack,
            WeaponRequirement req,
            float originalAttackDamage
    ) {
        if (req.bleedChance() > 0.0F && attacker.getRandom().nextFloat() < req.bleedChance()) {
            target.addEffect(new MobEffectInstance(ModMobEffects.BLEEDING, 60, 0));
        }

        if (req.slamKnockback() > 0.0F) {
            double dx = attacker.getX() - target.getX();
            double dz = attacker.getZ() - target.getZ();
            target.knockback(req.slamKnockback(), dx, dz);
        }

        if (req.cleave() && target.level() instanceof ServerLevel serverLevel) {
            boolean isCreative = attacker instanceof ServerPlayer sp && sp.isCreative();
            boolean isHunter = isHunterAttacker(attacker);
            boolean hasOffhand = !attacker.getOffhandItem().isEmpty();
            float attackerWeaponMultiplier = WeaponRules.calculateAttackerWeaponMultiplier(
                    req, isCreative, isHunter, hasOffhand
            );
            float cleaveDamage = WeaponRules.calculateCleaveBaseDamage(originalAttackDamage, attackerWeaponMultiplier);
            if (cleaveDamage > 0.0F) {
                AABB area = target.getBoundingBox().inflate(2.0D);
                List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(
                        LivingEntity.class,
                        area,
                        entity -> entity != target && entity != attacker && entity.isAlive() && !entity.isAlliedTo(attacker)
                );
                if (!nearby.isEmpty()) {
                    DamageSource cleaveSource = attacker instanceof ServerPlayer sp
                            ? serverLevel.damageSources().playerAttack(sp)
                            : serverLevel.damageSources().mobAttack(attacker);
                    try (CombatAttackContext.Scope ignored = CombatAttackContext.push(
                            CombatAttackContext.AttackKind.CLEAVE, attacker, weaponStack, false)) {
                        for (LivingEntity extra : nearby) {
                            extra.hurtServer(serverLevel, cleaveSource, cleaveDamage);
                        }
                    }
                }
            }
        }
    }

    private static boolean isHunterAttacker(LivingEntity attacker) {
        return attacker instanceof HunterEntity
                || (attacker instanceof ServerPlayer sp && WeaponRules.isHunterTrained(
                        sp.getData(ModAttachments.TRANSFORMATION).getArchetypeId().orElse(null)));
    }

    private static boolean isUndeadOrSpirit(LivingEntity target) {
        return target.is(EntityTypeTags.UNDEAD)
                || target instanceof Vex
                || target instanceof Allay;
    }

    private CombatEventHandler() {}
}
