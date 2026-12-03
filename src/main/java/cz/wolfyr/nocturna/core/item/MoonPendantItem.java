package cz.wolfyr.nocturna.core.item;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.skill.WerewolfSkills;
import cz.wolfyr.nocturna.core.transformation.MoonPhaseHelper;
import cz.wolfyr.nocturna.core.transformation.TransformationManager;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * 3-state Moon Pendant (UNBOUND -> BOUND -> EXHAUSTED/FOREIGN).
 */
public class MoonPendantItem extends Item {

    public MoonPendantItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        PendantData data = stack.getOrDefault(ModDataComponents.PENDANT_DATA.get(), PendantData.UNBOUND);
        if (!data.boundOnce()) {
            return false;
        }
        // On client, check against local player's activePendantId if available
        if (net.neoforged.fml.loading.FMLEnvironment.getDist() == net.neoforged.api.distmarker.Dist.CLIENT) {
            return ClientFoilHelper.isBoundToLocalPlayer(data);
        }
        return false;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide() || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }

        PlayerTransformation trans = serverPlayer.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            serverPlayer.sendSystemMessage(Component.translatable("message.nocturna.pendant.not_werewolf"), true);
            return InteractionResult.FAIL;
        }

        PendantData data = stack.getOrDefault(ModDataComponents.PENDANT_DATA.get(), PendantData.UNBOUND);
        PlayerProgression prog = serverPlayer.getData(ModAttachments.PROGRESSION);
        PendantData.PendantState state = data.evaluateState(serverPlayer.getUUID(), prog.getActivePendantId());

        switch (state) {
            case UNBOUND -> {
                UUID newPendantId = UUID.randomUUID();
                PendantData boundData = new PendantData(
                        Optional.of(serverPlayer.getUUID()),
                        Optional.of(newPendantId),
                        true
                );
                stack.set(ModDataComponents.PENDANT_DATA.get(), boundData);
                serverPlayer.setData(ModAttachments.PROGRESSION,
                        prog.withActivePendantId(newPendantId).withPendantCharges(PlayerProgression.MAX_PENDANT_CHARGES));
                serverPlayer.syncData(ModAttachments.PROGRESSION);
                level.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                        SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
                serverPlayer.sendSystemMessage(Component.translatable("message.nocturna.pendant.bound"), true);
                return InteractionResult.CONSUME;
            }
            case BOUND -> {
                ServerLevel serverLevel = (ServerLevel) level;
                long dayTime = serverLevel.getOverworldClockTime();
                long currentDay = MoonPhaseHelper.getDayNumber(dayTime);
                boolean isFullMoonNight = MoonPhaseHelper.isNight(dayTime)
                        && MoonPhaseHelper.isFullMoon((int) Math.floorMod(currentDay, 8L));

                if (!trans.isHuman()) {
                    boolean reverted = TransformationManager.revertToHuman(serverPlayer);
                    if (!reverted) {
                        return InteractionResult.FAIL;
                    }
                    PlayerProgression latestProg = serverPlayer.getData(ModAttachments.PROGRESSION);
                    if (isFullMoonNight && latestProg.getSuppressedFullMoonDay() != currentDay && latestProg.getPendantCharges() > 0) {
                        PlayerProgression updated = latestProg.withPendantCharges(latestProg.getPendantCharges() - 1)
                                .withSuppressedFullMoonDay(currentDay);
                        serverPlayer.setData(ModAttachments.PROGRESSION, updated);
                        serverPlayer.syncData(ModAttachments.PROGRESSION);
                        serverPlayer.sendSystemMessage(Component.translatable("message.nocturna.pendant.suppressed"), true);
                    }
                    level.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                            SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.1F);
                    return InteractionResult.CONSUME;
                }

                if (prog.getPendantCharges() <= 0) {
                    serverPlayer.sendSystemMessage(Component.translatable("message.nocturna.pendant.no_charges"), true);
                    return InteractionResult.FAIL;
                }

                boolean transformed;
                if (serverPlayer.isCrouching()) {
                    if (!prog.hasAbility(WerewolfSkills.DIRE_FORM)) {
                        serverPlayer.sendSystemMessage(Component.translatable("message.nocturna.transform.locked"), true);
                        return InteractionResult.FAIL;
                    }
                    transformed = TransformationManager.transformToDire(serverPlayer);
                } else {
                    transformed = TransformationManager.transformToWolf(serverPlayer);
                }
                if (!transformed) {
                    return InteractionResult.FAIL;
                }
                PlayerProgression latestProg = serverPlayer.getData(ModAttachments.PROGRESSION);
                cz.wolfyr.nocturna.core.transformation.MoonPendantRechargeTracker
                        .consumeChargeIfTransformed(latestProg, false, true).ifPresent(updated -> {
                    serverPlayer.setData(ModAttachments.PROGRESSION, updated);
                    serverPlayer.syncData(ModAttachments.PROGRESSION);
                });
                level.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                        SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9F, 1.1F);
                return InteractionResult.CONSUME;
            }
            case EXHAUSTED -> {
                serverPlayer.sendSystemMessage(Component.translatable("message.nocturna.pendant.exhausted"), true);
                return InteractionResult.FAIL;
            }
            case FOREIGN -> {
                serverPlayer.sendSystemMessage(Component.translatable("message.nocturna.pendant.foreign"), true);
                return InteractionResult.FAIL;
            }
        }
        return InteractionResult.PASS;
    }

    public static Optional<PlayerProgression> consumeChargeIfTransformed(
            PlayerProgression latestProg,
            boolean wasInTargetForm,
            boolean transformSucceeded
    ) {
        if (wasInTargetForm || !transformSucceeded || latestProg.getPendantCharges() <= 0) {
            return Optional.empty();
        }
        return Optional.of(latestProg.withPendantCharges(latestProg.getPendantCharges() - 1));
    }

    public static boolean isMatchingBoundPendant(ItemStack stack, UUID playerUuid, UUID activePendantId) {
        if (stack.isEmpty() || !stack.is(ModItems.MOON_PENDANT.get())) {
            return false;
        }
        PendantData data = stack.getOrDefault(ModDataComponents.PENDANT_DATA.get(), PendantData.UNBOUND);
        return data.evaluateState(playerUuid, Optional.of(activePendantId)) == PendantData.PendantState.BOUND;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay tooltipDisplay,
                                Consumer<Component> tooltipAdder, TooltipFlag flag) {
        PendantData data = stack.getOrDefault(ModDataComponents.PENDANT_DATA.get(), PendantData.UNBOUND);
        if (!data.boundOnce()) {
            tooltipAdder.accept(Component.translatable("tooltip.nocturna.pendant.unbound").withStyle(ChatFormatting.GRAY));
            return;
        }
        if (net.neoforged.fml.loading.FMLEnvironment.getDist() == net.neoforged.api.distmarker.Dist.CLIENT) {
            ClientFoilHelper.appendClientTooltip(data, tooltipAdder);
        }
    }

    private static final class ClientFoilHelper {
        private static boolean isBoundToLocalPlayer(PendantData data) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player == null) {
                return false;
            }
            PlayerProgression prog = mc.player.getExistingDataOrNull(ModAttachments.PROGRESSION);
            Optional<UUID> activeId = prog != null ? prog.getActivePendantId() : Optional.empty();
            return data.evaluateState(mc.player.getUUID(), activeId) == PendantData.PendantState.BOUND;
        }

        private static void appendClientTooltip(PendantData data, Consumer<Component> tooltipAdder) {
            net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player == null) {
                return;
            }
            PlayerProgression prog = mc.player.getExistingDataOrNull(ModAttachments.PROGRESSION);
            Optional<UUID> activeId = prog != null ? prog.getActivePendantId() : Optional.empty();
            PendantData.PendantState state = data.evaluateState(mc.player.getUUID(), activeId);
            switch (state) {
                case BOUND -> {
                    int charges = prog != null ? prog.getPendantCharges() : 0;
                    tooltipAdder.accept(Component.translatable("tooltip.nocturna.pendant.bound").withStyle(ChatFormatting.AQUA));
                    tooltipAdder.accept(Component.translatable("tooltip.nocturna.pendant.charges", charges, PlayerProgression.MAX_PENDANT_CHARGES)
                            .withStyle(ChatFormatting.GOLD));
                    int ticks = cz.wolfyr.nocturna.core.transformation.MoonPendantRechargeTracker.REQUIRED_TICKS;
                    tooltipAdder.accept(Component.translatable("tooltip.nocturna.pendant.recharge_hint", ticks, ticks / 20)
                            .withStyle(ChatFormatting.GRAY));
                }
                case EXHAUSTED -> tooltipAdder.accept(
                        Component.translatable("tooltip.nocturna.pendant.exhausted").withStyle(ChatFormatting.DARK_GRAY));
                case FOREIGN -> tooltipAdder.accept(
                        Component.translatable("tooltip.nocturna.pendant.foreign").withStyle(ChatFormatting.RED));
                case UNBOUND -> tooltipAdder.accept(
                        Component.translatable("tooltip.nocturna.pendant.unbound").withStyle(ChatFormatting.GRAY));
            }
        }
    }
}
