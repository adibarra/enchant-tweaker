package com.adibarra.enchanttweaker;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import com.adibarra.enchanttweaker.commands.CommandFeedback;
import com.adibarra.enchanttweaker.commands.ConfigCommand;
import com.adibarra.enchanttweaker.commands.DiagnoseCommand;
import com.adibarra.enchanttweaker.commands.ListCommand;
import com.adibarra.enchanttweaker.commands.WorldCommand;

public class ETCommands {
    public static final String BASE_CMD = "et";

    private record Subcommand(String name, String description,
        UnaryOperator<LiteralArgumentBuilder<CommandSourceStack>> body) {
    }

    private static final List<Subcommand> SUBCOMMANDS = List.of(
        new Subcommand("config", "Shows, sets, lists, or resets config keys.",
            node -> node.executes(ConfigCommand::usage)
                .then(Commands.literal("list").executes(ListCommand::overview)
                    .then(Commands.argument("category", StringArgumentType.word())
                        .suggests(ListCommand.CATEGORY_SUGGESTIONS).executes(ListCommand::firstPage)
                        .then(Commands.argument("page", IntegerArgumentType.integer(1)).executes(ListCommand::page))))
                .then(Commands.literal("reset").executes(ConfigCommand::resetUsage)
                    .then(Commands.argument("key", StringArgumentType.greedyString())
                        .suggests(ConfigCommand.RESET_SUGGESTIONS).executes(ConfigCommand::reset)))
                .then(Commands.argument("entry", StringArgumentType.greedyString())
                    .suggests(ConfigCommand.ENTRY_SUGGESTIONS).executes(ConfigCommand::entry))),
        new Subcommand("diagnose", "Reports live runtime diagnostics.", node -> node.executes(DiagnoseCommand::run)),
        new Subcommand("reload", "Reloads the config file.", node -> node.executes(ETCommands::reload)),
        new Subcommand("world", "Shows or changes whether this world has its own settings.",
            node -> node.executes(WorldCommand::status).then(Commands.literal("create").executes(WorldCommand::create))
                .then(Commands.literal("remove").executes(WorldCommand::removeUsage)
                    .then(Commands.literal("confirm").executes(WorldCommand::remove)))),
        new Subcommand("help", "Shows this help message.", node -> node.executes(ETCommands::help)));

    /** registers `/et` and its `/enchanttweaker` alias for operators */
    public static void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal(BASE_CMD)
                .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS)).executes(ETCommands::hint);
            for (Subcommand subcommand : SUBCOMMANDS)
                root.then(subcommand.body().apply(Commands.literal(subcommand.name())));
            LiteralCommandNode<CommandSourceStack> node = dispatcher.register(root);
            dispatcher.register(Commands.literal("enchanttweaker").requires(node.getRequirement())
                .executes(node.getCommand()).redirect(node));
        });
    }

    /** tells operators whether the config survived a data pack reload */
    public static void registerEventListeners() {
        ServerLifecycleEvents.START_DATA_PACK_RELOAD.register((server, manager) -> {
            Component msg = CommandFeedback.message(List.of(reloadResult(ETConfig.reload(server))));
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                if (server.getPlayerList().isOp(player.nameAndId()))
                    player.sendSystemMessage(msg);
            }
        });
    }

    private static int hint(CommandContext<CommandSourceStack> context) {
        CommandFeedback.feedback(context.getSource(), Component.literal("Try running ").withStyle(ChatFormatting.GRAY),
            CommandFeedback.commandLink("help"),
            Component.literal(" for more information.").withStyle(ChatFormatting.GRAY));
        return Command.SINGLE_SUCCESS;
    }

    private static int help(CommandContext<CommandSourceStack> context) {
        List<Component> msg = new ArrayList<>();
        for (Subcommand subcommand : SUBCOMMANDS) {
            msg.add(Component.literal("\n"));
            msg.add(CommandFeedback.commandLink(subcommand.name()));
            msg.add(Component.literal(" - " + subcommand.description()));
        }
        CommandFeedback.feedback(context.getSource(), msg);
        return Command.SINGLE_SUCCESS;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        boolean loaded = ETConfig.reload(source.getServer());
        if (loaded)
            CommandFeedback.feedback(source, reloadResult(true));
        else
            CommandFeedback.error(source, reloadResult(false));
        return loaded ? Command.SINGLE_SUCCESS : 0;
    }

    private static Component reloadResult(boolean loaded) {
        return loaded
            ? Component.literal("Config reloaded.").withStyle(ChatFormatting.AQUA)
            : Component.literal("Config reload failed. The previous settings remain active.")
                .withStyle(ChatFormatting.RED);
    }
}
