package cz.wolfyr.nocturna.core.item;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registers custom DataComponentTypes for Nocturna items.
 */
public final class ModDataComponents {

    public static final DeferredRegister.DataComponents DATA_COMPONENT_TYPES =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, NocturnaConstants.MODID);

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PendantData>> PENDANT_DATA =
            DATA_COMPONENT_TYPES.registerComponentType(
                    "pendant_data",
                    builder -> builder
                            .persistent(PendantData.CODEC)
                            .networkSynchronized(PendantData.STREAM_CODEC)
            );

    public static final DeferredHolder<DataComponentType<?>, DataComponentType<WeaponCoatingData>> WEAPON_COATING =
            DATA_COMPONENT_TYPES.registerComponentType(
                    "weapon_coating",
                    builder -> builder
                            .persistent(WeaponCoatingData.CODEC)
                            .networkSynchronized(WeaponCoatingData.STREAM_CODEC)
            );

    private ModDataComponents() {}
}
