package cz.wolfyr.nocturna.core.effect;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModMobEffects {
    public static final DeferredRegister<MobEffect> MOB_EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, NocturnaConstants.MODID);

    /**
     * Bleeding effect: HARMFUL, crimson red color (0x8A0303).
     */
    public static final DeferredHolder<MobEffect, MobEffect> BLEEDING = MOB_EFFECTS.register(
            "bleeding",
            () -> new BleedingEffect(MobEffectCategory.HARMFUL, 0x8A0303)
    );

    private ModMobEffects() {}
}
