package cz.wolfyr.nocturna.werewolves.quest;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerQuests;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.entity.WildWerewolfEntity;
import cz.wolfyr.nocturna.core.event.CommonPlayerEvents;
import cz.wolfyr.nocturna.core.item.ModItems;
import cz.wolfyr.nocturna.core.quest.QuestService;
import cz.wolfyr.nocturna.core.transformation.MoonPhaseHelper;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.hunters.entity.CampLeaderEntity;
import cz.wolfyr.nocturna.hunters.entity.HunterEntity;
import cz.wolfyr.nocturna.hunters.entity.MasterHunterEntity;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.AnimalTameEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Server-side event hooks advancing Werewolf storyline quests.
 */
public final class WerewolfQuestEvents {

    private static final TagKey<EntityType<?>> LIVESTOCK_QUEST_TARGETS_TAG =
            TagKey.create(Registries.ENTITY_TYPE, NocturnaConstants.TAG_LIVESTOCK_QUEST_TARGETS);

    private static final HunterSurvivalTracker HUNTER_SURVIVAL_TRACKER = new HunterSurvivalTracker();

    private WerewolfQuestEvents() {}

    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getCrafting().is(ModItems.CODEX_LYCANIS.get())) {
            QuestService.completeQuest(player, WerewolfQuests.CRAFTED_CODEX);
            QuestService.evaluateWerewolfMilestones(player);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer deadPlayer) {
            HUNTER_SURVIVAL_TRACKER.reset(deadPlayer.getUUID());
        }
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        var victim = event.getEntity();
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)
                && !trans.isHuman()
                && ((victim instanceof Animal && !(victim instanceof Wolf)) || victim instanceof Villager)) {
            QuestService.completeQuest(player, WerewolfQuests.WHAT_HAVE_I_DONE);
        }
        if (victim instanceof Monster) {
            QuestService.incrementProgress(player, WerewolfQuests.IM_NOT_A_KILLER, 1);
        }
        if (victim instanceof Villager) {
            if (QuestService.resetProgress(player, WerewolfQuests.IM_NOT_A_KILLER)) {
                player.sendSystemMessage(
                        Component.translatable("message.nocturna.quest.im_not_a_killer.oath_broken"),
                        false
                );
            }
            QuestService.incrementProgress(player, WerewolfQuests.PURE_CARNAGE, 1);
        }
        if (victim instanceof WildWerewolfEntity || victim instanceof AbstractIllager || victim instanceof HunterEntity) {
            QuestService.incrementProgress(player, WerewolfQuests.HARBINGER_OF_THE_DEATH, 1);
        }
        if (victim instanceof CampLeaderEntity) {
            QuestService.incrementProgress(player, WerewolfQuests.WAR_IS_NEAR, 1);
        } else if (victim instanceof MasterHunterEntity) {
            QuestService.incrementProgress(player, WerewolfQuests.WHO_ARE_THEY, 1);
        } else if (victim instanceof HunterEntity) {
            QuestService.incrementProgress(player, WerewolfQuests.IVE_GAINED_MORE_POWER, 1);
        }
        if (victim instanceof HunterEntity) {
            HUNTER_SURVIVAL_TRACKER.reset(player.getUUID());
        }
        if (player.getLastHurtByMob() == victim) {
            cz.wolfyr.nocturna.core.skill.SkillService.addCarnageStack(player);
        }
        QuestService.incrementProgress(player, WerewolfQuests.HOW_MUCH_MORE_I_CAN_DO, 1);
    }

    @SubscribeEvent
    public static void onBabyEntitySpawn(BabyEntitySpawnEvent event) {
        if (event.getCausedByPlayer() instanceof ServerPlayer player
                && event.getChild() instanceof Animal child
                && BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(child.getType()).is(LIVESTOCK_QUEST_TARGETS_TAG)) {
            Identifier entityTypeId = BuiltInRegistries.ENTITY_TYPE.getKey(child.getType());
            QuestService.recordUniqueBredLivestock(player, WerewolfQuests.I_NEED_MORE_FOOD, entityTypeId);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onItemUseFinish(LivingEntityUseItemEvent.Finish event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF) || trans.isHuman()) {
            return;
        }
        if (!CommonPlayerEvents.RAW_MEATS.contains(event.getItem().getItem())) {
            return;
        }
        if (MoonPhaseHelper.isNight(player.level().getOverworldClockTime())
                && player.getFoodData().getFoodLevel() >= 18) {
            QuestService.completeQuest(player, WerewolfQuests.SATURE_YOUR_HUNGER);
        }
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        HUNTER_SURVIVAL_TRACKER.reset(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        HUNTER_SURVIVAL_TRACKER.reset(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onAnimalTame(AnimalTameEvent event) {
        if (event.getTamer() instanceof ServerPlayer player && event.getAnimal() instanceof Wolf) {
            QuestService.incrementProgress(player, WerewolfQuests.I_NEED_TO_MAKE_AN_ARMY, 1);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            HUNTER_SURVIVAL_TRACKER.reset(player.getUUID());
            return;
        }
        ServerLevel level = player.level();

        // Good branch: survive 300 uninterrupted server ticks within 16 blocks of a living Hunter without killing one
        boolean nearLivingHunter = player.isAlive()
                && !player.isDeadOrDying()
                && QuestService.isQuestAvailable(player, WerewolfQuests.THERE_IS_NO_SAFE_PLACE)
                && !level.getEntitiesOfClass(
                        HunterEntity.class,
                        player.getBoundingBox().inflate(16.0D),
                        hunter -> hunter.isAlive() && hunter.distanceToSqr(player) <= 256.0D
                ).isEmpty();
        if (HUNTER_SURVIVAL_TRACKER.tick(player.getUUID(), nearLivingHunter)) {
            QuestService.completeQuest(player, WerewolfQuests.THERE_IS_NO_SAFE_PLACE);
        }

        if (player.tickCount % 20 != 0) {
            return;
        }
        long dayTime = level.getOverworldClockTime();
        boolean isNight = MoonPhaseHelper.isNight(dayTime);
        boolean isFullMoon = MoonPhaseHelper.isFullMoon(
                (int) Math.floorMod(MoonPhaseHelper.getDayNumber(dayTime), 8L)
        );
        boolean isFullMoonNight = isNight && isFullMoon;
        if (!trans.isHuman() && isFullMoonNight) {
            QuestService.completeQuest(player, WerewolfQuests.NEXT_FULLMOON);
        }
        if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE) && isFullMoonNight) {
            QuestService.completeQuest(player, WerewolfQuests.UNLEASH_THE_BEAST);
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        if (prog.getLevel() >= 5) {
            QuestService.completeQuest(player, WerewolfQuests.LEARN_TO_CONTROL);
        }

        // Discover Hunter Village (entering nocturna:hunter_village or near CampLeaderEntity)
        PlayerQuests quests = player.getData(ModAttachments.QUESTS);
        if (!quests.isCompleted(WerewolfQuests.FIND_AND_KILL)) {
            ResourceKey<Structure> hunterVillageKey = ResourceKey.create(
                    Registries.STRUCTURE,
                    Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "hunter_village")
            );
            boolean inHunterVillage = level.structureManager()
                    .getStructureWithPieceAt(player.blockPosition(), holder -> holder.is(hunterVillageKey))
                    .isValid();
            boolean nearCampLeader = !level.getEntitiesOfClass(
                    CampLeaderEntity.class,
                    player.getBoundingBox().inflate(24.0D),
                    CampLeaderEntity::isAlive
            ).isEmpty();
            if (inHunterVillage || nearCampLeader) {
                QuestService.completeQuest(player, WerewolfQuests.FIND_AND_KILL);
            }
        }
    }
}
