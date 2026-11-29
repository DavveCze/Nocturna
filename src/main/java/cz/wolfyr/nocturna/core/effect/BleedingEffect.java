package cz.wolfyr.nocturna.core.effect;

import cz.wolfyr.nocturna.core.combat.BleedingMath;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;

/**
 * Custom Bleeding status effect (HARMFUL, deep crimson red).
 * Amplifier (0..3) represents wound depth (1..4).
 * Higher wound depth increases damage tick frequency and duration.
 */
public class BleedingEffect extends MobEffect {

    public BleedingEffect(MobEffectCategory category, int color) {
        super(category, color);
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity mob, int amplification) {
        mob.hurtServer(level, level.damageSources().magic(), 1.0F);
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int tickCount, int amplification) {
        int depth = BleedingMath.amplifierToDepth(amplification);
        return BleedingMath.isTickReady(tickCount, depth);
    }
}
