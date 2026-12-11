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
                        output.accept(ModItems.WOLF_FUR.get());
                        output.accept(ModItems.WOLF_HEART.get());
                        output.accept(ModItems.ELIXIR_DE_LYCANIS.get());
                        output.accept(ModItems.CODEX_LYCANIS.get());
                        output.accept(ModItems.SILVER_ORE.get());
                        output.accept(ModItems.DEEPSLATE_SILVER_ORE.get());
                        output.accept(ModItems.SILVER_BLOCK.get());
                        output.accept(ModItems.RAW_SILVER.get());
                        output.accept(ModItems.SILVER_INGOT.get());
                        output.accept(ModItems.SILVER_NUGGET.get());
                        output.accept(ModItems.REINFORCED_HAFT.get());
                        output.accept(ModItems.FORGED_BLADE_BLANK.get());
                        output.accept(ModItems.SILVER_BINDING.get());
                        // Hunter armor sets
                        output.accept(ModItems.HUNTER_SCOUT_HELMET.get());
                        output.accept(ModItems.HUNTER_SCOUT_CHESTPLATE.get());
                        output.accept(ModItems.HUNTER_SCOUT_LEGGINGS.get());
                        output.accept(ModItems.HUNTER_SCOUT_BOOTS.get());
                        output.accept(ModItems.SILVER_VANGUARD_HELMET.get());
                        output.accept(ModItems.SILVER_VANGUARD_CHESTPLATE.get());
                        output.accept(ModItems.SILVER_VANGUARD_LEGGINGS.get());
                        output.accept(ModItems.SILVER_VANGUARD_BOOTS.get());
                        // Hunter Curios rings
                        output.accept(ModItems.SILVER_WARD_RING.get());
                        output.accept(ModItems.HUNTERS_SIGNET.get());
                        output.accept(ModItems.SILVER_SWORD.get());
                        output.accept(ModItems.SILVER_DAGGER.get());
                        output.accept(ModItems.SILVER_ARROW.get());
                        // Universal melee weapons
                        output.accept(ModItems.IRON_WIDE_SWORD.get());
                        output.accept(ModItems.SILVER_WIDE_SWORD.get());
                        output.accept(ModItems.IRON_TWO_HANDED_SWORD.get());
                        output.accept(ModItems.SILVER_TWO_HANDED_SWORD.get());
                        // Hunter-exclusive melee weapons
                        output.accept(ModItems.IRON_NODACHI.get());
                        output.accept(ModItems.SILVER_NODACHI.get());
                        output.accept(ModItems.IRON_DOUBLE_AXE.get());
                        output.accept(ModItems.SILVER_DOUBLE_AXE.get());
                        output.accept(ModItems.IRON_WAR_HAMMER.get());
                        output.accept(ModItems.SILVER_WAR_HAMMER.get());
                        output.accept(ModItems.IRON_FIST_BOXER.get());
                        output.accept(ModItems.SILVER_FIST_BOXER.get());
                        output.accept(ModItems.WILD_WEREWOLF_SPAWN_EGG.get());
                        output.accept(ModItems.HUNTER_SPAWN_EGG.get());
                        output.accept(ModItems.MASTER_HUNTER_SPAWN_EGG.get());
                        output.accept(ModItems.CAMP_LEADER_SPAWN_EGG.get());
                    })
                    .build()
    );

    private ModCreativeTabs() {}
}
