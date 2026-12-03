package cz.wolfyr.nocturna.core.item;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.effect.ModMobEffects;
import cz.wolfyr.nocturna.core.transformation.MoonPhaseHelper;
import cz.wolfyr.nocturna.core.transformation.WerewolfInfectionRules;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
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
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/**
 * Drinkable elixir that infects a human player with Wolf's Gift.
 */
public class ElixirDeLycanisItem extends Item {

    public static final int POISON_DURATION_TICKS = 120;       // 6 seconds
    public static final int NAUSEA_DURATION_TICKS = 200;       // 10 seconds
    public static final int BLINDNESS_DURATION_TICKS = 100;    // 5 seconds
    public static final int HUNGER_DURATION_TICKS = 300;       // 15 seconds

    public ElixirDeLycanisItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        PlayerTransformation trans = player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
        if (trans != null && trans.hasArchetype()) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                String msgKey = trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)
                        ? "message.nocturna.elixir.already_werewolf"
                        : "message.nocturna.elixir.other_archetype";
                sp.sendSystemMessage(Component.translatable(msgKey), true);
            }
            return InteractionResult.FAIL;
        }
        if (player.hasEffect(ModMobEffects.WOLF_GIFT)) {
            if (!level.isClientSide() && player instanceof ServerPlayer sp) {
                sp.sendSystemMessage(Component.translatable("message.nocturna.elixir.already_infected"), true);
            }
            return InteractionResult.FAIL;
        }
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof Player player) {
            PlayerTransformation trans = player.getExistingDataOrNull(ModAttachments.TRANSFORMATION);
            if ((trans != null && trans.hasArchetype()) || player.hasEffect(ModMobEffects.WOLF_GIFT)) {
                if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                    String msgKey;
                    if (trans != null && trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
                        msgKey = "message.nocturna.elixir.already_werewolf";
                    } else if (trans != null && trans.hasArchetype()) {
                        msgKey = "message.nocturna.elixir.other_archetype";
                    } else {
                        msgKey = "message.nocturna.elixir.already_infected";
                    }
                    serverPlayer.sendSystemMessage(Component.translatable(msgKey), true);
                }
                return stack;
            }
        }

        if (!level.isClientSide() && entity instanceof ServerPlayer player) {
            // Always inflict severe elixir toxicity for eligible human attempts
            player.addEffect(new MobEffectInstance(MobEffects.POISON, POISON_DURATION_TICKS, 1, false, true, true));
            player.addEffect(new MobEffectInstance(MobEffects.NAUSEA, NAUSEA_DURATION_TICKS, 0, false, true, true));
            player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, BLINDNESS_DURATION_TICKS, 0, false, true, true));
            player.addEffect(new MobEffectInstance(MobEffects.HUNGER, HUNGER_DURATION_TICKS, 1, false, true, true));

            if (WerewolfInfectionRules.rollElixirInfection(player.getRandom().nextDouble(), NocturnaConstants.ELIXIR_INFECTION_CHANCE)) {
                int durationTicks = WerewolfInfectionRules.WOLF_GIFT_DURATION_TICKS;
                if (level instanceof ServerLevel serverLevel) {
                    long dayTime = serverLevel.getOverworldClockTime();
                    durationTicks = WerewolfInfectionRules.calculateWolfGiftDurationTicks(dayTime);
                    long currentDay = MoonPhaseHelper.getDayNumber(dayTime);
                    boolean isFullMoonNight = MoonPhaseHelper.isNight(dayTime)
                            && MoonPhaseHelper.isFullMoon((int) Math.floorMod(currentDay, 8L));
                    if (isFullMoonNight) {
                        player.getPersistentData().putLong("nocturna_wolf_gift_infected_day", currentDay);
                    } else {
                        player.getPersistentData().remove("nocturna_wolf_gift_infected_day");
                    }
                }
                player.addEffect(new MobEffectInstance(ModMobEffects.WOLF_GIFT, durationTicks, 0, false, true, true));
                player.getPersistentData().putString("nocturna_wolf_gift_origin", "elixir");
                player.sendSystemMessage(Component.translatable("message.nocturna.elixir.infected"), true);
            } else {
                player.sendSystemMessage(Component.translatable("message.nocturna.elixir.rejected"), true);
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

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay tooltipDisplay,
            Consumer<Component> tooltipAdder,
            TooltipFlag flag
    ) {
        super.appendHoverText(stack, context, tooltipDisplay, tooltipAdder, flag);
        tooltipAdder.accept(Component.translatable("tooltip.nocturna.elixir.eligibility").withStyle(ChatFormatting.GRAY));
        int infectionPercent = (int) Math.round(NocturnaConstants.ELIXIR_INFECTION_CHANCE * 100.0D);
        tooltipAdder.accept(Component.translatable("tooltip.nocturna.elixir.risk", infectionPercent)
                .withStyle(ChatFormatting.DARK_GREEN));
    }
}
