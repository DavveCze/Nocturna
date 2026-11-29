package cz.wolfyr.nocturna.core.effect;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * Latent lycanthropy infection effect ("Wolf's Gift") with 3 escalation tiers (amplifier 0..2).
 * Grants mild regeneration and movement speed scaling with tier, while escalating symptoms
 * (hunger and dusk seizures) before the first full moon transformation.
 */
public class WolfGiftEffect extends MobEffect {

    public static final int MAX_AMPLIFIER = 2;
    private static final Identifier SPEED_MODIFIER_ID =
            Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "wolf_gift_speed");

    public WolfGiftEffect(MobEffectCategory category, int color) {
        super(category, color);
        this.addAttributeModifier(
                Attributes.MOVEMENT_SPEED,
                SPEED_MODIFIER_ID,
                0.05D,
                AttributeModifier.Operation.ADD_MULTIPLIED_BASE
        );
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity mob, int amplification) {
        if (mob.getHealth() < mob.getMaxHealth()) {
            mob.heal(1.0F);
        }
        return true;
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int tickCount, int amplification) {
        int interval = Math.max(20, 100 / (Math.max(0, amplification) + 1));
        return tickCount % interval == 0;
    }
}
