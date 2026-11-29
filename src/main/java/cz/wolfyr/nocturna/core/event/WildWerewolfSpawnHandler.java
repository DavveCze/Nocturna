package cz.wolfyr.nocturna.core.event;

import cz.wolfyr.nocturna.core.entity.ModEntities;
import cz.wolfyr.nocturna.core.entity.WildWerewolfEntity;
import cz.wolfyr.nocturna.core.entity.WildWerewolfRules;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * Replaces a small percentage of newly spawned village villagers with a disguised
 * {@link WildWerewolfEntity} in {@code HUMAN} state.
 */
public final class WildWerewolfSpawnHandler {

    private WildWerewolfSpawnHandler() {}

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (!(event.getEntity() instanceof Villager villager)) {
            return;
        }
        if (!(event.getLevel() instanceof ServerLevel serverLevel)) {
            return;
        }
        if (event.getSpawnType() == EntitySpawnReason.CONVERSION || event.getSpawnType() == EntitySpawnReason.SPAWN_ITEM_USE) {
            return;
        }

        BlockPos pos = villager.blockPosition();
        boolean inVillage = serverLevel.structureManager().getStructureWithPieceAt(pos, StructureTags.VILLAGE).isValid();
        boolean hasCustomName = villager.hasCustomName();
        boolean hasTrades = !villager.getOffers().isEmpty();
        AABB searchBox = AABB.ofSize(
                villager.position(),
                WildWerewolfRules.VILLAGE_EXCLUSION_RADIUS * 2.0D,
                WildWerewolfRules.VILLAGE_EXCLUSION_RADIUS * 2.0D,
                WildWerewolfRules.VILLAGE_EXCLUSION_RADIUS * 2.0D
        );
        boolean nearbyWerewolf = !serverLevel.getEntitiesOfClass(WildWerewolfEntity.class, searchBox).isEmpty();

        if (!WildWerewolfRules.canReplaceVillageSpawn(
                inVillage,
                hasCustomName,
                hasTrades,
                nearbyWerewolf,
                serverLevel.getRandom().nextDouble()
        )) {
            return;
        }

        WildWerewolfEntity werewolf = ModEntities.WILD_WEREWOLF.get().create(serverLevel, EntitySpawnReason.NATURAL);
        if (werewolf == null) {
            return;
        }
        werewolf.snapTo(villager.getX(), villager.getY(), villager.getZ(), villager.getYRot(), villager.getXRot());
        werewolf.finalizeSpawn(serverLevel, event.getDifficulty(), EntitySpawnReason.NATURAL, null);
        werewolf.setDireForm(false);
        werewolf.setPersistenceRequired();

        if (serverLevel.addFreshEntity(werewolf)) {
            event.setSpawnCancelled(true);
        }
    }
}
