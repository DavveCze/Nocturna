package cz.wolfyr.nocturna.core.item;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(NocturnaConstants.MODID);

    public static final DeferredItem<BandageItem> BANDAGE = ITEMS.registerItem(
            "bandage",
            BandageItem::new,
            properties -> properties.stacksTo(16)
    );

    public static final DeferredItem<MoonPendantItem> MOON_PENDANT = ITEMS.registerItem(
            "moon_pendant",
            MoonPendantItem::new,
            properties -> properties.stacksTo(1)
    );

    private ModItems() {}
}
