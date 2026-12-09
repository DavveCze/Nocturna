package cz.wolfyr.nocturna.core.item;

import cz.wolfyr.nocturna.core.effect.ModMobEffects;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.Level;

/**
 * Bandage item: cures Bleeding and restores 2-4 HP. Max stack 16.
 * Features classic use animation with a 1.5-second application duration.
 */
public class BandageItem extends Item {

    public BandageItem(Item.Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean isBleeding = player.hasEffect(ModMobEffects.BLEEDING);
        boolean isHurt = player.getHealth() < player.getMaxHealth();

        if (!isBleeding && !isHurt) {
            return InteractionResult.FAIL;
        }

        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide()) {
            if (entity.hasEffect(ModMobEffects.BLEEDING)) {
                entity.removeEffect(ModMobEffects.BLEEDING);
            }
            float healAmount = 2.0F + (entity.getRandom().nextFloat() * 2.0F); // 2.0 to 4.0 HP
            boolean consumeBandage = true;
            if (entity instanceof net.minecraft.server.level.ServerPlayer player) {
                var trans = player.getData(cz.wolfyr.nocturna.core.attachment.ModAttachments.TRANSFORMATION);
                if (trans.isArchetype(cz.wolfyr.nocturna.core.util.NocturnaConstants.ARCHETYPE_HUNTER)) {
                    var prog = player.getData(cz.wolfyr.nocturna.core.attachment.ModAttachments.PROGRESSION);
                    if (prog.hasAbility(cz.wolfyr.nocturna.core.skill.HunterSkills.FIELD_PREPARATION)) {
                        healAmount += 1.0F;
                    }
                    if (prog.hasAbility(cz.wolfyr.nocturna.core.skill.HunterSkills.EFFICIENT_SUPPLIES)
                            && entity.getRandom().nextFloat() < 0.25F) {
                        consumeBandage = false;
                    }
                    cz.wolfyr.nocturna.core.quest.QuestService.incrementProgress(
                            player, cz.wolfyr.nocturna.hunters.quest.HunterQuests.FIELD_MEDIC, 1);
                }
            }
            entity.heal(healAmount);
            if (consumeBandage) {
                stack.consume(1, entity);
            }

            level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.ARMOR_EQUIP_LEATHER, SoundSource.PLAYERS, 1.0F, 1.0F);
        }

        return stack;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return 30; // 1.5 seconds
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.BOW;
    }
}
