package cz.wolfyr.nocturna.core.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import cz.wolfyr.nocturna.core.attachment.ModAttachments;
import cz.wolfyr.nocturna.core.attachment.PlayerProgression;
import cz.wolfyr.nocturna.core.attachment.PlayerTransformation;
import cz.wolfyr.nocturna.core.transformation.TransformationManager;
import cz.wolfyr.nocturna.core.util.NocturnaConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

public final class NocturnaCommand {

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("nocturna")
                        .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                        .then(Commands.literal("set")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.literal("werewolf")
                                                .executes(ctx -> {
                                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                                    TransformationManager.setArchetype(target, NocturnaConstants.ARCHETYPE_WEREWOLF);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "Archetyp hráče " + target.getName().getString() + " nastaven na werewolf."
                                                    ), true);
                                                    return 1;
                                                })
                                        )
                                        .then(Commands.literal("hunter")
                                                .executes(ctx -> {
                                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                                    TransformationManager.setArchetype(target, NocturnaConstants.ARCHETYPE_HUNTER);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "Archetyp hráče " + target.getName().getString() + " nastaven na hunter."
                                                    ), true);
                                                    return 1;
                                                })
                                        )
                                )
                        )
                        .then(Commands.literal("archetype")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.literal("werewolf")
                                                .executes(ctx -> {
                                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                                    TransformationManager.setArchetype(target, NocturnaConstants.ARCHETYPE_WEREWOLF);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "Archetyp hráče " + target.getName().getString() + " nastaven na werewolf."
                                                    ), true);
                                                    return 1;
                                                })
                                        )
                                        .then(Commands.literal("hunter")
                                                .executes(ctx -> {
                                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                                    TransformationManager.setArchetype(target, NocturnaConstants.ARCHETYPE_HUNTER);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "Archetyp hráče " + target.getName().getString() + " nastaven na hunter."
                                                    ), true);
                                                    return 1;
                                                })
                                        )
                                )
                        )
                        .then(Commands.literal("clear")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                            TransformationManager.clearArchetype(target);
                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                    "Archetyp a data hráče " + target.getName().getString() + " vyčištěny."
                                            ), true);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("info")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                            PlayerTransformation trans = target.getData(ModAttachments.TRANSFORMATION);
                                            PlayerProgression prog = target.getData(ModAttachments.PROGRESSION);

                                            String arch = trans.getArchetypeId().map(Object::toString).orElse("none");
                                            String form = trans.getActiveFormId().toString();

                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                    "=== Nocturna Info: " + target.getName().getString() + " ===\n" +
                                                            "- Archetyp: " + arch + "\n" +
                                                            "- Aktivní forma: " + form + "\n" +
                                                            "- Úroveň: " + prog.getLevel() + " (XP: " + prog.getExperience() + ")\n" +
                                                            "- Body schopností (SP): " + prog.getSkillPoints() + "\n" +
                                                            "- Odemčené schopnosti: " + prog.getUnlockedAbilities().size()
                                            ), false);
                                            return 1;
                                        })
                                )
                        )
                        .then(Commands.literal("form")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.literal("wolf")
                                                .executes(ctx -> {
                                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                                    boolean success = TransformationManager.transformToWolf(target);
                                                    if (success) {
                                                        ctx.getSource().sendSuccess(() -> Component.literal(
                                                                "Hráč " + target.getName().getString() + " přeměněn do wolf_form."
                                                        ), true);
                                                        return 1;
                                                    } else {
                                                        ctx.getSource().sendFailure(Component.literal(
                                                                "Hráč " + target.getName().getString() + " není vlkodlak."
                                                        ));
                                                        return 0;
                                                    }
                                                })
                                        )
                                        .then(Commands.literal("dire")
                                                .executes(ctx -> {
                                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                                    boolean success = TransformationManager.transformToDire(target);
                                                    if (success) {
                                                        ctx.getSource().sendSuccess(() -> Component.literal(
                                                                "Hráč " + target.getName().getString() + " přeměněn do dire_form."
                                                        ), true);
                                                        return 1;
                                                    } else {
                                                        ctx.getSource().sendFailure(Component.literal(
                                                                "Hráč " + target.getName().getString() + " není vlkodlak nebo nemá odemčenou schopnost dire_form."
                                                        ));
                                                        return 0;
                                                    }
                                                })
                                        )
                                        .then(Commands.literal("human")
                                                .executes(ctx -> {
                                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                                    TransformationManager.revertToHuman(target);
                                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                                            "Hráč " + target.getName().getString() + " vrácen do human formy."
                                                    ), true);
                                                    return 1;
                                                })
                                        )
                                )
                        )
                        .then(Commands.literal("xp")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.literal("add")
                                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                                        .executes(ctx -> {
                                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                                            PlayerProgression current = target.getData(ModAttachments.PROGRESSION);
                                                            PlayerProgression updated = current.addExperience(amount);
                                                            target.setData(ModAttachments.PROGRESSION, updated);

                                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                                    "Přidáno " + amount + " XP hráči " + target.getName().getString() +
                                                                            " (Úroveň: " + updated.getLevel() + ", SP: " + updated.getSkillPoints() + ")"
                                                            ), true);
                                                            return 1;
                                                        })
                                                )
                                        )
                                )
                        )
                        .then(Commands.literal("points")
                                .then(Commands.argument("target", EntityArgument.player())
                                        .then(Commands.literal("add")
                                                .then(Commands.argument("amount", IntegerArgumentType.integer(1))
                                                        .executes(ctx -> {
                                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "target");
                                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                                            PlayerProgression current = target.getData(ModAttachments.PROGRESSION);
                                                            PlayerProgression updated = current.addSkillPoints(amount);
                                                            target.setData(ModAttachments.PROGRESSION, updated);
                                                            target.syncData(ModAttachments.PROGRESSION);

                                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                                    "Přidáno " + amount + " bodů schopností hráči " + target.getName().getString() +
                                                                            " (Celkem SP: " + updated.getSkillPoints() + ")"
                                                            ), true);
                                                            return 1;
                                                        })
                                                )
                                        )
                                )
                        )
        );
    }

    private NocturnaCommand() {}
}
