package cz.wolfyr.nocturna.core.network;

import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.skill.WerewolfSkills;
import cz.wolfyr.nocturna.core.transformation.TransformationManager;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Client -> Server packet payload requesting a form toggle.
 * The server authoritatively validates that the player has the werewolf archetype
 * and the unlocked ability (wolf_form or dire_form) before executing the transformation.
 */
public record ToggleFormPayload(Identifier targetForm) implements CustomPacketPayload {
    public static final CustomPacketPayload.Type<ToggleFormPayload> TYPE =
            new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(NocturnaConstants.MODID, "toggle_form"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ToggleFormPayload> STREAM_CODEC =
            StreamCodec.composite(
                    Identifier.STREAM_CODEC,
                    ToggleFormPayload::targetForm,
                    ToggleFormPayload::new
            );

    public ToggleFormPayload() {
        this(NocturnaConstants.FORM_WEREWOLF_WOLF);
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(ToggleFormPayload payload, IPayloadContext context) {
        context.enqueueWork(() -> {
            if (context.player() instanceof ServerPlayer player) {
                PlayerTransformation trans = player.getData(ModAttachments.TRANSFORMATION);
                if (!trans.isArchetype(NocturnaConstants.ARCHETYPE_WEREWOLF)) {
                    return;
                }
                PlayerProgression prog = player.getData(ModAttachments.PROGRESSION);
                Identifier target = payload.targetForm();

                if (NocturnaConstants.FORM_WEREWOLF_DIRE.equals(target)) {
                    if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_DIRE)) {
                        TransformationManager.revertToHuman(player);
                    } else if (prog.hasAbility(WerewolfSkills.DIRE_FORM)) {
                        TransformationManager.transformToDire(player);
                    }
                } else if (NocturnaConstants.FORM_WEREWOLF_WOLF.equals(target)) {
                    if (trans.isForm(NocturnaConstants.FORM_WEREWOLF_WOLF)) {
                        TransformationManager.revertToHuman(player);
                    } else if (prog.hasAbility(NocturnaConstants.SKILL_WOLF_FORM)) {
                        TransformationManager.transformToWolf(player);
                    }
                } else if (NocturnaConstants.FORM_HUMAN.equals(target)) {
                    TransformationManager.revertToHuman(player);
                }
            }
        });
    }
}
