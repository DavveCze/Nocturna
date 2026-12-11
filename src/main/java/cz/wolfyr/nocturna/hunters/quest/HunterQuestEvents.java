package cz.wolfyr.nocturna.hunters.quest;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.item.DaggerItem;
import cz.wolfyr.nocturna.core.item.ModItems;
import cz.wolfyr.nocturna.core.quest.QuestService;
import cz.wolfyr.nocturna.core.transformation.TransformationManager;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.hunters.entity.CampLeaderEntity;
import cz.wolfyr.nocturna.hunters.entity.MasterHunterEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Event hooks for Hunter Becoming and Core quests.
 */
public final class HunterQuestEvents {

    private static final ResourceKey<Structure> HUNTER_CAMP_STRUCTURE =
            ResourceKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter_camp"));
    private static final ResourceKey<Structure> HUNTER_VILLAGE_STRUCTURE =
            ResourceKey.create(Registries.STRUCTURE, Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter_village"));

    private HunterQuestEvents() {}

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (event.getTarget() instanceof CampLeaderEntity && trans.getArchetypeId().isEmpty()) {
            if (QuestService.completeQuest(player, HunterQuests.CALL_OF_THE_ORDER)) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("quest.nocturna.hunter.call_of_the_order.hint"));
            }
        } else if (event.getTarget() instanceof MasterHunterEntity && trans.isArchetype(NocturnaConstants.ARCHETYPE_HUNTER)) {
            QuestService.completeQuest(player, HunterQuests.FIRST_CONTRACT);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (player.tickCount % 20 != 0) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.getArchetypeId().isEmpty()) {
            return;
        }
        if (!QuestService.isQuestAvailable(player, HunterQuests.CALL_OF_THE_ORDER)) {
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        BlockPos pos = player.blockPosition();
        var structureRegistry = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
        boolean inCamp = structureRegistry.get(HUNTER_CAMP_STRUCTURE)
                .map(holder -> level.structureManager().getStructureWithPieceAt(pos, holder.value()).isValid())
                .orElse(false);
        boolean inVillage = !inCamp && structureRegistry.get(HUNTER_VILLAGE_STRUCTURE)
                .map(holder -> level.structureManager().getStructureWithPieceAt(pos, holder.value()).isValid())
                .orElse(false);
        if (inCamp || inVillage) {
            if (QuestService.completeQuest(player, HunterQuests.CALL_OF_THE_ORDER)) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("quest.nocturna.hunter.call_of_the_order.hint"));
            }
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        ServerLevel level = (ServerLevel) player.level();
        boolean isNight = !level.isBrightOutside();
        boolean isHostile = victim instanceof Enemy || victim.getType().getCategory() == MobCategory.MONSTER;
        ItemStack weapon = player.getMainHandItem();

        if (trans.getArchetypeId().isEmpty()) {
            if (isNight && isHostile && isInitiationWeapon(weapon)) {
                if (QuestService.completeQuest(player, HunterQuests.HUNTERS_OATH)) {
                    if (player.getData(ModAttachments.TRANSFORMATION).getArchetypeId().isEmpty()) {
                        TransformationManager.setArchetype(player, NocturnaConstants.ARCHETYPE_HUNTER);
                    }
                }
            }
            return;
        }

        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_HUNTER)) {
            return;
        }

        boolean isSupernaturalPlayer = victim instanceof ServerPlayer targetPlayer
                && targetPlayer.getData(ModAttachments.TRANSFORMATION).getArchetypeId()
                        .filter(id -> !NocturnaConstants.ARCHETYPE_HUNTER.equals(id))
                        .isPresent();

        if ((isHostile || isSupernaturalPlayer) && isSilverOrDagger(weapon)) {
            QuestService.incrementProgress(player, HunterQuests.SILVER_AND_STEEL, 1);
        }

        if (isNight && isHostile) {
            QuestService.incrementProgress(player, HunterQuests.VILLAGE_WATCH, 1);
            QuestService.incrementProgress(player, HunterQuests.SHIELD_OF_THE_VILLAGE, 1);
            QuestService.incrementProgress(player, HunterQuests.NO_MERCY, 1);
            QuestService.incrementProgress(player, HunterQuests.SHADOW_STALKER, 1);
        }

        boolean hasCoating = !weapon.isEmpty()
                && weapon.get(cz.wolfyr.nocturna.core.item.ModDataComponents.WEAPON_COATING.get()) != null;
        if ((isHostile || isSupernaturalPlayer) && (isNight || hasCoating || weapon.is(ModItems.SILVER_WEAPONS))) {
            QuestService.incrementProgress(player, HunterQuests.COIN_AND_STEEL, 1);
            QuestService.incrementProgress(player, HunterQuests.MASTER_OF_THE_ORDER, 1);
        }
        if ((isHostile || isSupernaturalPlayer) && hasCoating) {
            QuestService.incrementProgress(player, HunterQuests.TOOLS_OF_THE_TRADE, 1);
        }
        if ((isHostile || isSupernaturalPlayer) && (weapon.is(ModItems.SILVER_WEAPONS) || isSpecialistHeavyWeapon(weapon))) {
            QuestService.incrementProgress(player, HunterQuests.SEASONED_BLADE, 1);
        }

        if ((isHostile || isSupernaturalPlayer) && weapon.is(ModItems.SILVER_WEAPONS)) {
            QuestService.incrementProgress(player, HunterQuests.SILVER_PURGE, 1);
        }

        if ((isHostile || isSupernaturalPlayer) && isSpecialistHeavyWeapon(weapon)) {
            QuestService.incrementProgress(player, HunterQuests.HEAVY_ARMAMENT, 1);
        }

        boolean isEliteSupernatural = victim instanceof cz.wolfyr.nocturna.core.entity.WildWerewolfEntity || isSupernaturalPlayer;
        if (isEliteSupernatural) {
            QuestService.completeQuest(player, HunterQuests.BANE_OF_THE_NIGHT);
            QuestService.completeQuest(player, HunterQuests.SWORN_GUARDIAN);
            QuestService.completeQuest(player, HunterQuests.ELITE_CONTRACT);
            QuestService.completeQuest(player, HunterQuests.BULWARK_AGAINST_THE_NIGHT);
        }
    }

    private static boolean isSpecialistHeavyWeapon(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        var item = stack.getItem();
        return item == ModItems.IRON_TWO_HANDED_SWORD.get()
                || item == ModItems.SILVER_TWO_HANDED_SWORD.get()
                || item == ModItems.IRON_WIDE_SWORD.get()
                || item == ModItems.SILVER_WIDE_SWORD.get()
                || item == ModItems.IRON_NODACHI.get()
                || item == ModItems.SILVER_NODACHI.get()
                || item == ModItems.IRON_DOUBLE_AXE.get()
                || item == ModItems.SILVER_DOUBLE_AXE.get()
                || item == ModItems.IRON_WAR_HAMMER.get()
                || item == ModItems.SILVER_WAR_HAMMER.get();
    }

    private static boolean isInitiationWeapon(ItemStack stack) {
        return stack.getItem() instanceof DaggerItem || stack.getItem() instanceof CrossbowItem;
    }

    private static boolean isSilverOrDagger(ItemStack stack) {
        return stack.is(ModItems.SILVER_WEAPONS) || stack.getItem() instanceof DaggerItem;
    }
}
