package cz.wolfyr.nocturna;

import com.mojang.logging.LogUtils;
import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.command.NocturnaCommand;
import cz.wolfyr.nocturna.core.event.CommonPlayerEvents;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import org.slf4j.Logger;

@Mod(Nocturna.MODID)
public final class Nocturna {
    public static final String MODID = NocturnaConstants.MODID;
    public static final Logger LOGGER = LogUtils.getLogger();

    public Nocturna(IEventBus modEventBus) {
        LOGGER.info("Initializing Nocturna Mod [{}]", MODID);

        // Register data attachments on the mod event bus
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);

        // Register effects, data components, blocks, items, creative tabs, and sounds
        cz.wolfyr.nocturna.core.effect.ModMobEffects.MOB_EFFECTS.register(modEventBus);
        cz.wolfyr.nocturna.core.item.ModDataComponents.DATA_COMPONENT_TYPES.register(modEventBus);
        cz.wolfyr.nocturna.core.block.ModBlocks.BLOCKS.register(modEventBus);
        cz.wolfyr.nocturna.core.block.ModBlockEntities.BLOCK_ENTITY_TYPES.register(modEventBus);
        cz.wolfyr.nocturna.core.item.ModItems.ITEMS.register(modEventBus);
        cz.wolfyr.nocturna.core.entity.ModEntities.ENTITY_TYPES.register(modEventBus);
        cz.wolfyr.nocturna.core.item.ModCreativeTabs.CREATIVE_MODE_TABS.register(modEventBus);
        cz.wolfyr.nocturna.core.sound.ModSounds.SOUND_EVENTS.register(modEventBus);

        // Register custom network payloads on the mod event bus
        modEventBus.addListener(cz.wolfyr.nocturna.core.network.ModNetwork::registerPayloadHandlers);
        modEventBus.addListener(cz.wolfyr.nocturna.core.entity.ModEntities::onRegisterAttributes);
        modEventBus.addListener(cz.wolfyr.nocturna.core.entity.ModEntities::onRegisterSpawnPlacements);

        // Register client-side mappings on the mod event bus
        if (net.neoforged.fml.loading.FMLEnvironment.getDist() == net.neoforged.api.distmarker.Dist.CLIENT) {
            modEventBus.addListener(cz.wolfyr.nocturna.client.event.ClientModEvents::onRegisterKeyMappings);
            modEventBus.addListener(cz.wolfyr.nocturna.client.event.ClientModEvents::onRegisterRenderers);
            modEventBus.addListener(cz.wolfyr.nocturna.client.event.ClientModEvents::onRegisterPictureInPictureRenderers);
        }

        // Register gameplay lifecycle and command listeners on the game event bus
        cz.wolfyr.nocturna.core.skill.WerewolfSkills.register();
        cz.wolfyr.nocturna.core.skill.HunterSkills.register();
        cz.wolfyr.nocturna.werewolves.quest.WerewolfQuests.register();
        cz.wolfyr.nocturna.hunters.quest.HunterQuests.register();
        cz.wolfyr.nocturna.werewolves.codex.WerewolfCodexPages.register();
        cz.wolfyr.nocturna.hunters.codex.HunterCodexPages.register();
        NeoForge.EVENT_BUS.register(CommonPlayerEvents.class);
        NeoForge.EVENT_BUS.register(cz.wolfyr.nocturna.core.karma.KarmaEvents.class);
        NeoForge.EVENT_BUS.register(cz.wolfyr.nocturna.werewolves.quest.WerewolfQuestEvents.class);
        NeoForge.EVENT_BUS.register(cz.wolfyr.nocturna.hunters.quest.HunterQuestEvents.class);
        NeoForge.EVENT_BUS.register(cz.wolfyr.nocturna.core.combat.CombatEventHandler.class);
        NeoForge.EVENT_BUS.register(cz.wolfyr.nocturna.core.event.WildWerewolfSpawnHandler.class);
        NeoForge.EVENT_BUS.addListener(this::onRegisterCommands);
    }

    private void onRegisterCommands(RegisterCommandsEvent event) {
        NocturnaCommand.register(event.getDispatcher());
    }
}
