package cz.wolfyr.nocturna.core.attachment;

import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

import java.util.function.Supplier;

public final class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENT_TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, NocturnaConstants.MODID);

    /**
     * Public transformation attachment (archetype + active form).
     * Synchronized to all tracking clients.
     * On death, resets active form to nocturna:human while keeping archetype.
     */
    public static final Supplier<AttachmentType<PlayerTransformation>> TRANSFORMATION = ATTACHMENT_TYPES.register(
            "player_transformation",
            () -> AttachmentType.builder(() -> PlayerTransformation.DEFAULT)
                    .serialize(PlayerTransformation.MAP_CODEC)
                    .copyOnDeath()
                    .copyHandler((attachment, holder, provider) -> attachment.resetFormOnDeath())
                    .sync((holder, to) -> true, PlayerTransformation.STREAM_CODEC)
                    .build()
    );

    /**
     * Private progression attachment (level, XP, skill points, unlocked abilities, cooldowns).
     * Synchronized exclusively to the owner player.
     * Preserved on death and respawn.
     */
    public static final Supplier<AttachmentType<PlayerProgression>> PROGRESSION = ATTACHMENT_TYPES.register(
            "player_progression",
            () -> AttachmentType.builder(() -> PlayerProgression.DEFAULT)
                    .serialize(PlayerProgression.MAP_CODEC)
                    .copyOnDeath()
                    .sync((holder, to) -> holder == to, PlayerProgression.STREAM_CODEC)
                    .build()
    );

    /**
     * Private quest and karma attachment.
     * Synchronized exclusively to the owner player.
     * Preserved on death and respawn.
     */
    public static final Supplier<AttachmentType<PlayerQuests>> QUESTS = ATTACHMENT_TYPES.register(
            "player_quests",
            () -> AttachmentType.builder(() -> PlayerQuests.DEFAULT)
                    .serialize(PlayerQuests.MAP_CODEC)
                    .copyOnDeath()
                    .sync((holder, to) -> holder == to, PlayerQuests.STREAM_CODEC)
                    .build()
    );

    /**
     * Public werewolf cosmetic appearance attachment shared across Wolf and Dire forms.
     * Synchronized to all tracking clients and preserved across death and respawn.
     */
    public static final Supplier<AttachmentType<PlayerWerewolfAppearance>> WEREWOLF_APPEARANCE = ATTACHMENT_TYPES.register(
            "player_werewolf_appearance",
            () -> AttachmentType.builder(() -> PlayerWerewolfAppearance.DEFAULT)
                    .serialize(PlayerWerewolfAppearance.MAP_CODEC)
                    .copyOnDeath()
                    .sync((holder, to) -> true, PlayerWerewolfAppearance.STREAM_CODEC)
                    .build()
    );

    private ModAttachments() {}
}
