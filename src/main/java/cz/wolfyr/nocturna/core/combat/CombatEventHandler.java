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
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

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

    private static final ThreadLocal<Boolean> IN_CLEAVE = ThreadLocal.withInitial(() -> false);
    private static final Map<UUID, BlockSession> BLOCK_SESSIONS = new ConcurrentHashMap<>();

    private record BlockSession(int lastUseTicks, float blockedDamage, int blockedHits) {}

    @SubscribeEvent
    public static void onLivingDamagePre(LivingDamageEvent.Pre event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) {
            return;
        }

        if (target instanceof ServerPlayer defender && defender.isUsingItem()) {
            ItemStack useStack = defender.getUseItem();
            if (useStack.getItem() instanceof NocturnaWeaponItem blockWeapon && blockWeapon.getRequirement().canBlock()) {
                int useTicks = defender.getTicksUsingItem();
                BlockSession prev = BLOCK_SESSIONS.get(defender.getUUID());
                if (prev == null || useTicks < prev.lastUseTicks()) {
                    prev = new BlockSession(useTicks, 0.0F, 0);
                }
                WeaponRules.BlockOutcome outcome = WeaponRules.evaluateBlock(
                        blockWeapon.getRequirement(),
                        event.getNewDamage(),
                        prev.blockedDamage(),
                        prev.blockedHits()
                );
                event.setNewDamage(outcome.resultingDamage());

                EquipmentSlot usedSlot = defender.getUsedItemHand() == InteractionHand.MAIN_HAND
                        ? EquipmentSlot.MAINHAND
                        : EquipmentSlot.OFFHAND;
                useStack.hurtAndBreak(1, defender, usedSlot);

                if (outcome.exhausted()) {
                    BLOCK_SESSIONS.remove(defender.getUUID());
                    defender.stopUsingItem();
                    defender.getCooldowns().addCooldown(useStack, 40);
                    defender.level().playSound(null, defender.blockPosition(), SoundEvents.SHIELD_BREAK.value(), SoundSource.PLAYERS, 0.9F, 1.0F);
                } else {
                    BLOCK_SESSIONS.put(defender.getUUID(), new BlockSession(useTicks, outcome.newBlockedDamage(), outcome.newBlockedHits()));
                    defender.level().playSound(null, defender.blockPosition(), SoundEvents.SHIELD_BLOCK.value(), SoundSource.PLAYERS, 0.9F, 1.0F);
                }
            }
        }

        DamageSource source = event.getSource();
        if (!source.isDirect() || !(source.getEntity() instanceof LivingEntity attacker)) {
            return;
        }

        ItemStack mainHand = attacker.getMainHandItem();
        if (!(mainHand.getItem() instanceof NocturnaWeaponItem weaponItem)) {
            return;
        }

        WeaponRequirement req = weaponItem.getRequirement();
        boolean isCreative = attacker instanceof ServerPlayer sp && sp.isCreative();
        boolean isHunter = attacker instanceof HunterEntity
                || (attacker instanceof ServerPlayer sp && WeaponRules.isHunterTrained(
                        sp.getData(ModAttachments.TRANSFORMATION).getArchetypeId().orElse(null)));
        boolean hasOffhand = !attacker.getOffhandItem().isEmpty();
        boolean isUndeadOrSpirit = target.is(EntityTypeTags.UNDEAD)
                || target instanceof Vex
                || target instanceof Allay;

        float multiplier = WeaponRules.calculateDamageMultiplier(
                req, isCreative, isHunter, hasOffhand, isUndeadOrSpirit
        );
        if (multiplier != 1.0F) {
            event.setNewDamage(event.getOriginalDamage() * multiplier);
        }

        if (attacker instanceof ServerPlayer sp && WeaponRules.shouldShowHunterWarning(req, isCreative, isHunter)) {
            sp.sendSystemMessage(
                    Component.translatable("message.nocturna.weapon.hunter_required").withStyle(ChatFormatting.RED),
                    true
            );
        }
    }

    @SubscribeEvent
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) {
            return;
        }

        DamageSource source = event.getSource();
        if (!source.isDirect() || !(source.getEntity() instanceof LivingEntity livingAttacker)) {
            return;
        }

        ItemStack mainHand = livingAttacker.getMainHandItem();
        if (mainHand.getItem() instanceof NocturnaWeaponItem weaponItem) {
            applyWeaponEffects(livingAttacker, target, weaponItem.getRequirement(), event.getInflictedDamage());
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
            WeaponRequirement req,
            float inflictedDamage
    ) {
        if (req.bleedChance() > 0.0F && attacker.getRandom().nextFloat() < req.bleedChance()) {
            target.addEffect(new MobEffectInstance(ModMobEffects.BLEEDING, 60, 0));
        }

        if (req.slamKnockback() > 0.0F) {
            double dx = attacker.getX() - target.getX();
            double dz = attacker.getZ() - target.getZ();
            target.knockback(req.slamKnockback(), dx, dz);
        }

        if (req.cleave() && !IN_CLEAVE.get() && target.level() instanceof ServerLevel serverLevel) {
            IN_CLEAVE.set(true);
            try {
                float cleaveDamage = inflictedDamage * 0.5F;
                if (cleaveDamage > 0.0F) {
                    AABB area = target.getBoundingBox().inflate(2.0D);
                    List<LivingEntity> nearby = serverLevel.getEntitiesOfClass(
                            LivingEntity.class,
                            area,
                            entity -> entity != target && entity != attacker && entity.isAlive() && !entity.isAlliedTo(attacker)
                    );
                    DamageSource cleaveSource = attacker instanceof ServerPlayer sp
                            ? serverLevel.damageSources().playerAttack(sp)
                            : serverLevel.damageSources().mobAttack(attacker);
                    for (LivingEntity extra : nearby) {
                        extra.hurtServer(serverLevel, cleaveSource, cleaveDamage);
                    }
                }
            } finally {
                IN_CLEAVE.set(false);
            }
        }
    }

    private CombatEventHandler() {}
}
