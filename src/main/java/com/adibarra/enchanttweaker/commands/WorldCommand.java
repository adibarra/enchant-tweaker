package com.adibarra.enchanttweaker.commands;

import java.nio.file.Files;
import java.nio.file.Path;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import com.adibarra.enchanttweaker.ETConfig;

/** `/et world`, `/et world create` and `/et world remove confirm` */
public final class WorldCommand {

    private WorldCommand() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    /**
     * shows which settings this world uses and where the file is
     *
     * @param context
     *            the command context
     * @return always 1
     */
    public static int status(CommandContext<ServerCommandSource> context) {
        Path file = ETConfig.worldFile();
        if (ETConfig.worldFailed()) {
            CommandFeedback.feedback(context.getSource(),
                Text.literal("This world's settings file could not be loaded. The previous settings remain active.")
                    .formatted(Formatting.RED),
                path(file.toAbsolutePath().toString()));
        } else if (ETConfig.worldSettings()) {
            CommandFeedback.feedback(context.getSource(),
                Text.literal("This world uses its own settings.").formatted(Formatting.GRAY),
                path(ETConfig.storage().getConfigPath()), Text.literal("\nRun ").formatted(Formatting.GRAY),
                CommandFeedback.commandLink("world remove"),
                Text.literal(" to use the settings for all worlds again.").formatted(Formatting.GRAY));
        } else {
            CommandFeedback.feedback(context.getSource(),
                Text.literal("This world uses the settings for all worlds.").formatted(Formatting.GRAY),
                path(ETConfig.storage().getConfigPath()), Text.literal("\nRun ").formatted(Formatting.GRAY),
                CommandFeedback.commandLink("world create"),
                Text.literal(" to give this world its own copy.").formatted(Formatting.GRAY));
        }
        return Command.SINGLE_SUCCESS;
    }

    /**
     * copies the settings for all worlds into this world's own file
     *
     * @param context
     *            the command context
     * @return 1 on success, 0 when the file exists or could not be written
     */
    public static int create(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        if (Files.exists(ETConfig.worldFile())) {
            CommandFeedback.error(source,
                Text.literal("This world already has its own settings.").formatted(Formatting.GRAY));
            return 0;
        }
        if (!ETConfig.createWorldSettings(source.getServer())) {
            CommandFeedback.error(source,
                Text.literal("Could not create this world's settings file.").formatted(Formatting.GRAY));
            return 0;
        }
        CommandFeedback.feedback(source,
            Text.literal("This world now uses its own copy of the settings.").formatted(Formatting.AQUA),
            path(ETConfig.storage().getConfigPath()));
        return Command.SINGLE_SUCCESS;
    }

    /**
     * explains that removing deletes the world file and asks for confirmation
     *
     * @param context
     *            the command context
     * @return 1 when the world has its own file, otherwise 0
     */
    public static int removeUsage(CommandContext<ServerCommandSource> context) {
        if (!Files.exists(ETConfig.worldFile()))
            return noWorldFile(context.getSource());
        CommandFeedback.feedback(context.getSource(),
            Text.literal("This deletes this world's own settings. Run ").formatted(Formatting.GRAY),
            CommandFeedback.commandLink("world remove confirm"),
            Text.literal(" to go ahead.").formatted(Formatting.GRAY));
        return Command.SINGLE_SUCCESS;
    }

    /**
     * deletes this world's own file and goes back to the settings for all worlds
     *
     * @param context
     *            the command context
     * @return 1 on success, 0 when there is no file or it could not be deleted
     */
    public static int remove(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        if (!Files.exists(ETConfig.worldFile()))
            return noWorldFile(source);
        if (!ETConfig.removeWorldSettings(source.getServer())) {
            CommandFeedback.error(source,
                Text.literal("Could not delete this world's settings file.").formatted(Formatting.GRAY));
            return 0;
        }
        CommandFeedback.feedback(source,
            Text.literal("This world now uses the settings for all worlds.").formatted(Formatting.AQUA));
        return Command.SINGLE_SUCCESS;
    }

    private static int noWorldFile(ServerCommandSource source) {
        CommandFeedback.error(source,
            Text.literal("This world has no settings of its own.").formatted(Formatting.GRAY));
        return 0;
    }

    private static Text path(String file) {
        return Text.literal("\n  " + file).formatted(Formatting.DARK_AQUA);
    }
}
