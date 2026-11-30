package cz.wolfyr.nocturna.core.entity;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import cz.wolfyr.nocturna.hunters.entity.CampLeaderEntity;
import cz.wolfyr.nocturna.hunters.entity.HunterEntity;
import cz.wolfyr.nocturna.hunters.entity.MasterHunterEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {

    public static final DeferredRegister.Entities ENTITY_TYPES =
            DeferredRegister.createEntities(NocturnaConstants.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ThrownDaggerEntity>> THROWN_DAGGER =
            ENTITY_TYPES.registerEntityType(
                    "thrown_dagger",
                    ThrownDaggerEntity::new,
                    MobCategory.MISC,
                    builder -> builder
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(4)
                            .updateInterval(20)
            );

    public static final DeferredHolder<EntityType<?>, EntityType<WildWerewolfEntity>> WILD_WEREWOLF =
            ENTITY_TYPES.registerEntityType(
                    "wild_werewolf",
                    WildWerewolfEntity::new,
                    MobCategory.MONSTER,
                    builder -> builder
                            .sized(0.6F, 1.95F)
                            .clientTrackingRange(8)
                            .updateInterval(3)
            );

    public static final DeferredHolder<EntityType<?>, EntityType<HunterEntity>> HUNTER =
            ENTITY_TYPES.registerEntityType(
                    "hunter",
                    HunterEntity::new,
                    MobCategory.CREATURE,
                    builder -> builder
                            .sized(0.6F, 1.95F)
                            .clientTrackingRange(8)
                            .updateInterval(3)
            );

    public static final DeferredHolder<EntityType<?>, EntityType<MasterHunterEntity>> MASTER_HUNTER =
            ENTITY_TYPES.registerEntityType(
                    "master_hunter",
                    MasterHunterEntity::new,
                    MobCategory.CREATURE,
                    builder -> builder
                            .sized(0.6F, 1.95F)
                            .clientTrackingRange(8)
                            .updateInterval(3)
            );

    public static final DeferredHolder<EntityType<?>, EntityType<CampLeaderEntity>> CAMP_LEADER =
            ENTITY_TYPES.registerEntityType(
                    "camp_leader",
                    CampLeaderEntity::new,
                    MobCategory.CREATURE,
                    builder -> builder
                            .sized(0.6F, 1.95F)
                            .clientTrackingRange(8)
                            .updateInterval(3)
            );

    public static void onRegisterAttributes(EntityAttributeCreationEvent event) {
        event.put(WILD_WEREWOLF.get(), WildWerewolfEntity.createAttributes().build());
        event.put(HUNTER.get(), HunterEntity.createAttributes().build());
        event.put(MASTER_HUNTER.get(), MasterHunterEntity.createAttributes().build());
        event.put(CAMP_LEADER.get(), CampLeaderEntity.createAttributes().build());
    }

    public static void onRegisterSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(
                WILD_WEREWOLF.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                WildWerewolfEntity::checkWildWerewolfSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                HUNTER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                HunterEntity::checkHunterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                MASTER_HUNTER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                HunterEntity::checkHunterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
        event.register(
                CAMP_LEADER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                HunterEntity::checkHunterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE
        );
    }

    private ModEntities() {}
}
