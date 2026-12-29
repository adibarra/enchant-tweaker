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
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import com.adibarra.enchanttweaker.commands.CommandFeedback;
import com.adibarra.enchanttweaker.commands.ConfigCommand;
import com.adibarra.enchanttweaker.commands.DiagnoseCommand;
import com.adibarra.enchanttweaker.commands.ListCommand;
import com.adibarra.enchanttweaker.commands.WorldCommand;

public class ETCommands {
    public static final String BASE_CMD = "et";

    private record Subcommand(String name, String description,
        UnaryOperator<LiteralArgumentBuilder<ServerCommandSource>> body) {
    }

    private static final List<Subcommand> SUBCOMMANDS = List.of(
        new Subcommand("config", "Shows, sets, lists, or resets config keys.", node -> node
            .executes(ConfigCommand::usage)
            .then(CommandManager.literal("list").executes(ListCommand::overview)
                .then(CommandManager.argument("category", StringArgumentType.word())
                    .suggests(ListCommand.CATEGORY_SUGGESTIONS).executes(ListCommand::firstPage)
                    .then(CommandManager.argument("page", IntegerArgumentType.integer(1)).executes(ListCommand::page))))
            .then(CommandManager.literal("reset").executes(ConfigCommand::resetUsage)
                .then(CommandManager.argument("key", StringArgumentType.greedyString())
                    .suggests(ConfigCommand.RESET_SUGGESTIONS).executes(ConfigCommand::reset)))
            .then(CommandManager.argument("entry", StringArgumentType.greedyString())
                .suggests(ConfigCommand.ENTRY_SUGGESTIONS).executes(ConfigCommand::entry))),
        new Subcommand("diagnose", "Reports live runtime diagnostics.", node -> node.executes(DiagnoseCommand::run)),
        new Subcommand("reload", "Reloads the config file.", node -> node.executes(ETCommands::reload)),
        new Subcommand("world", "Shows or changes whether this world has its own settings.",
            node -> node.executes(WorldCommand::status)
                .then(CommandManager.literal("create").executes(WorldCommand::create))
                .then(CommandManager.literal("remove").executes(WorldCommand::removeUsage)
                    .then(CommandManager.literal("confirm").executes(WorldCommand::remove)))),
        new Subcommand("help", "Shows this help message.", node -> node.executes(ETCommands::help)));

    /** registers `/et` and its `/enchanttweaker` alias for operators */
    public static void registerCommands() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            LiteralArgumentBuilder<ServerCommandSource> root = CommandManager.literal(BASE_CMD)
                .requires(CommandManager.requirePermissionLevel(CommandManager.GAMEMASTERS_CHECK))
                .executes(ETCommands::hint);
            for (Subcommand subcommand : SUBCOMMANDS)
                root.then(subcommand.body().apply(CommandManager.literal(subcommand.name())));
            LiteralCommandNode<ServerCommandSource> node = dispatcher.register(root);
            dispatcher.register(CommandManager.literal("enchanttweaker").requires(node.getRequirement())
                .executes(node.getCommand()).redirect(node));
        });
    }

    /** tells operators whether the config survived a data pack reload */
    public static void registerEventListeners() {
        ServerLifecycleEvents.START_DATA_PACK_RELOAD.register((server, manager) -> {
            Text msg = CommandFeedback.message(List.of(reloadResult(ETConfig.reload(server))));
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                if (server.getPlayerManager().isOperator(player.getPlayerConfigEntry()))
                    player.sendMessage(msg);
            }
        });
    }

    private static int hint(CommandContext<ServerCommandSource> context) {
        CommandFeedback.feedback(context.getSource(), Text.literal("Try running ").formatted(Formatting.GRAY),
            CommandFeedback.commandLink("help"), Text.literal(" for more information.").formatted(Formatting.GRAY));
        return Command.SINGLE_SUCCESS;
    }

    private static int help(CommandContext<ServerCommandSource> context) {
        List<Text> msg = new ArrayList<>();
        for (Subcommand subcommand : SUBCOMMANDS) {
            msg.add(Text.literal("\n"));
            msg.add(CommandFeedback.commandLink(subcommand.name()));
            msg.add(Text.literal(" - " + subcommand.description()));
        }
        CommandFeedback.feedback(context.getSource(), msg);
        return Command.SINGLE_SUCCESS;
    }

    private static int reload(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        boolean loaded = ETConfig.reload(source.getServer());
        if (loaded)
            CommandFeedback.feedback(source, reloadResult(true));
        else
            CommandFeedback.error(source, reloadResult(false));
        return loaded ? Command.SINGLE_SUCCESS : 0;
    }

    private static Text reloadResult(boolean loaded) {
        return loaded
            ? Text.literal("Config reloaded.").formatted(Formatting.AQUA)
            : Text.literal("Config reload failed. The previous settings remain active.").formatted(Formatting.RED);
    }
}
