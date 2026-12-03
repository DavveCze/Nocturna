package cz.wolfyr.nocturna.core.item;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.effect.ModMobEffects;
import cz.wolfyr.nocturna.core.transformation.WerewolfInfectionRules;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

/**
 * Drinkable elixir that infects a human player with Wolf's Gift.
 */
public class ElixirDeLycanisItem extends Item {

    public static final int WOLF_GIFT_DURATION_TICKS = 168000; // 7 Minecraft days
    public static final int POISON_DURATION_TICKS = 120;       // 6 seconds
    public static final int NAUSEA_DURATION_TICKS = 200;       // 10 seconds
    public static final int BLINDNESS_DURATION_TICKS = 100;    // 5 seconds
    public static final int HUNGER_DURATION_TICKS = 300;       // 15 seconds

    public ElixirDeLycanisItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide() && entity instanceof ServerPlayer player) {
            PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
            if (trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
                player.sendSystemMessage(Component.translatable("message.nocturna.elixir.already_werewolf"), true);
            } else if (player.hasEffect(ModMobEffects.WOLF_GIFT)) {
                player.sendSystemMessage(Component.translatable("message.nocturna.elixir.already_infected"), true);
            } else {
                // Always inflict severe elixir toxicity
                player.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_DURATION_TICKS, 1, false, true, true));
                player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, NAUSEA_DURATION_TICKS, 0, false, true, true));
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLINDNESS_DURATION_TICKS, 0, false, true, true));
                player.addEffect(new MobEffectInstance(MobEffects.HUNGER, HUNGER_DURATION_TICKS, 1, false, true, true));

                if (WerewolfInfectionRules.rollElixirInfection(player.getRandom().nextDouble(), NocturnaConstants.ELIXIR_INFECTION_CHANCE)) {
                    player.addEffect(new MobEffectInstance(ModMobEffects.WOLF_GIFT, WOLF_GIFT_DURATION_TICKS, 0, false, true, true));
                    player.getPersistentData().putString("nocturna_wolf_gift_origin", "elixir");
                    player.sendSystemMessage(Component.translatable("message.nocturna.elixir.infected"), true);
                } else {
                    player.sendSystemMessage(Component.translatable("message.nocturna.elixir.rejected"), true);
                }
            }
        }

        if (entity instanceof Player player) {
            return ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE));
        }
        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 32;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.DRINK;
    }
}
