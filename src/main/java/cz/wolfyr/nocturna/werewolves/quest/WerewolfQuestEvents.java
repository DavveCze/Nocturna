package cz.wolfyr.nocturna.werewolves.quest;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerQuests;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.entity.WildWerewolfEntity;
import cz.wolfyr.nocturna.core.item.ModItems;
import cz.wolfyr.nocturna.core.karma.KarmaAlignment;
import cz.wolfyr.nocturna.core.quest.QuestService;
import cz.wolfyr.nocturna.core.transformation.MoonPhaseHelper;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.hunters.entity.CampLeaderEntity;
import cz.wolfyr.nocturna.hunters.entity.HunterEntity;
import cz.wolfyr.nocturna.hunters.entity.MasterHunterEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.illager.AbstractIllager;
import net.minecraft.world.entity.npc.villager.Villager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.AnimalTameEvent;
import net.neoforged.neoforge.event.entity.living.BabyEntitySpawnEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side event hooks advancing Werewolf storyline quests.
 */
public final class WerewolfQuestEvents {

    private static final Map<UUID, Integer> HUNTER_SURVIVAL_SECONDS = new ConcurrentHashMap<>();

    private WerewolfQuestEvents() {}

    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player
                && event.getCrafting().is(ModItems.CODEX_LYCANIS.get())) {
            QuestService.completeQuest(player, WerewolfQuests.CRAFTED_CODEX);
        }
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer player)) {
            return;
        }
        var victim = event.getEntity();
        if (victim instanceof Monster) {
            QuestService.incrementProgress(player, WerewolfQuests.IM_NOT_A_KILLER, 1);
        }
        if (victim instanceof Villager) {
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
            HUNTER_SURVIVAL_SECONDS.remove(player.getUUID());
        }
        if (player.getLastHurtByMob() == victim) {
            cz.wolfyr.nocturna.core.skill.SkillService.addCarnageStack(player);
        }
        QuestService.incrementProgress(player, WerewolfQuests.HOW_MUCH_MORE_I_CAN_DO, 1);
    }

    @SubscribeEvent
    public static void onBabyEntitySpawn(BabyEntitySpawnEvent event) {
        if (event.getCausedByPlayer() instanceof ServerPlayer player) {
            QuestService.incrementProgress(player, WerewolfQuests.I_NEED_MORE_FOOD, 1);
        }
    }

    @SubscribeEvent
    public static void onAnimalTame(AnimalTameEvent event) {
        if (event.getTamer() instanceof ServerPlayer player && event.getAnimal() instanceof Wolf) {
            QuestService.incrementProgress(player, WerewolfQuests.I_NEED_TO_MAKE_AN_ARMY, 1);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 20 != 0) {
            return;
        }
        PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
        if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
            return;
        }
        ServerLevel level = player.level();
        boolean isFullMoon = MoonPhaseHelper.isFullMoon(
                (int) Math.floorMod(MoonPhaseHelper.getDayNumber(level.getOverworldClockTime()), 8L)
        );
        if (!trans.isHuman() && isFullMoon) {
            QuestService.completeQuest(player, WerewolfQuests.NEXT_FULLMOON);
        }
        if (!trans.isHuman() && !level.isBrightOutside() && player.getFoodData().getFoodLevel() >= 18) {
            QuestService.completeQuest(player, WerewolfQuests.SATURE_YOUR_HUNGER);
        }
        if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE) && isFullMoon) {
            QuestService.completeQuest(player, WerewolfQuests.UNLEASH_THE_BEAST);
        }
        PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
        if (prog.getLevel() >= 5) {
            QuestService.completeQuest(player, WerewolfQuests.LEARN_TO_CONTROL);
        }

        // Good branch: survive 15s within 16 blocks of a Hunter without killing one
        PlayerQuests quests = player.getData(ModAttachments.QUESTS);
        if (quests.getAlignment() == KarmaAlignment.GOOD && !quests.isCompleted(WerewolfQuests.THERE_IS_NO_SAFE_PLACE)) {
            boolean nearHunter = !level.getEntitiesOfClass(
                    HunterEntity.class,
                    player.getBoundingBox().inflate(16.0D),
                    HunterEntity::isAlive
            ).isEmpty();
            if (nearHunter) {
                int nextSeconds = HUNTER_SURVIVAL_SECONDS.getOrDefault(player.getUUID(), 0) + 1;
                if (nextSeconds >= 15) {
                    HUNTER_SURVIVAL_SECONDS.remove(player.getUUID());
                    QuestService.completeQuest(player, WerewolfQuests.THERE_IS_NO_SAFE_PLACE);
                } else {
                    HUNTER_SURVIVAL_SECONDS.put(player.getUUID(), nextSeconds);
                }
            } else {
                HUNTER_SURVIVAL_SECONDS.remove(player.getUUID());
            }
        }

        // Discover Hunter Village (entering nocturna:hunter_village or near CampLeaderEntity)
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
