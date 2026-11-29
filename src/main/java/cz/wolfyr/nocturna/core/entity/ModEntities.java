package cz.wolfyr.nocturna.core.entity;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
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

    private ModEntities() {}
}
