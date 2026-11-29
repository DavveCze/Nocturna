package cz.wolfyr.nocturna.core.item;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, NocturnaConstants.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> NOCTURNA_TAB = CREATIVE_MODE_TABS.register(
            "nocturna_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.nocturna"))
                    .icon(() -> new ItemStack(ModItems.BANDAGE.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(ModItems.BANDAGE.get());
                        output.accept(ModItems.MOON_PENDANT.get());
                    })
                    .build()
    );

    private ModCreativeTabs() {}
}
