package cz.wolfyr.nocturna.core.combat;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.effect.ModMobEffects;
import cz.wolfyr.nocturna.core.skill.WerewolfSkills;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import java.util.ArrayList;
import java.util.List;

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

    @SubscribeEvent
    public static void onLivingDamagePost(LivingDamageEvent.Post event) {
        LivingEntity target = event.getEntity();
        if (target.level().isClientSide()) {
            return;
        }

        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer attacker)) {
            return;
        }

        // Direct melee attack verification
        if (!source.isDirect()) {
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

    private CombatEventHandler() {}
}
