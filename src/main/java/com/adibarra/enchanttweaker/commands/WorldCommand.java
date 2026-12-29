package com.adibarra.enchanttweaker.commands;

import java.nio.file.Files;
import java.nio.file.Path;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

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
    public static int status(CommandContext<CommandSourceStack> context) {
        Path file = ETConfig.worldFile();
        if (ETConfig.worldFailed()) {
            CommandFeedback.feedback(context.getSource(),
                Component
                    .literal("This world's settings file could not be loaded. The previous settings remain active.")
                    .withStyle(ChatFormatting.RED),
                path(file.toAbsolutePath().toString()));
        } else if (ETConfig.worldSettings()) {
            CommandFeedback.feedback(context.getSource(),
                Component.literal("This world uses its own settings.").withStyle(ChatFormatting.GRAY),
                path(ETConfig.storage().getConfigPath()), Component.literal("\nRun ").withStyle(ChatFormatting.GRAY),
                CommandFeedback.commandLink("world remove"),
                Component.literal(" to use the settings for all worlds again.").withStyle(ChatFormatting.GRAY));
        } else {
            CommandFeedback.feedback(context.getSource(),
                Component.literal("This world uses the settings for all worlds.").withStyle(ChatFormatting.GRAY),
                path(ETConfig.storage().getConfigPath()), Component.literal("\nRun ").withStyle(ChatFormatting.GRAY),
                CommandFeedback.commandLink("world create"),
                Component.literal(" to give this world its own copy.").withStyle(ChatFormatting.GRAY));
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
    public static int create(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (Files.exists(ETConfig.worldFile())) {
            CommandFeedback.error(source,
                Component.literal("This world already has its own settings.").withStyle(ChatFormatting.GRAY));
            return 0;
        }
        if (!ETConfig.createWorldSettings(source.getServer())) {
            CommandFeedback.error(source,
                Component.literal("Could not create this world's settings file.").withStyle(ChatFormatting.GRAY));
            return 0;
        }
        CommandFeedback.feedback(source,
            Component.literal("This world now uses its own copy of the settings.").withStyle(ChatFormatting.AQUA),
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
    public static int removeUsage(CommandContext<CommandSourceStack> context) {
        if (!Files.exists(ETConfig.worldFile()))
            return noWorldFile(context.getSource());
        CommandFeedback.feedback(context.getSource(),
            Component.literal("This deletes this world's own settings. Run ").withStyle(ChatFormatting.GRAY),
            CommandFeedback.commandLink("world remove confirm"),
            Component.literal(" to go ahead.").withStyle(ChatFormatting.GRAY));
        return Command.SINGLE_SUCCESS;
    }

    /**
     * deletes this world's own file and goes back to the settings for all worlds
     *
     * @param context
     *            the command context
     * @return 1 on success, 0 when there is no file or it could not be deleted
     */
    public static int remove(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        if (!Files.exists(ETConfig.worldFile()))
            return noWorldFile(source);
        if (!ETConfig.removeWorldSettings(source.getServer())) {
            CommandFeedback.error(source,
                Component.literal("Could not delete this world's settings file.").withStyle(ChatFormatting.GRAY));
            return 0;
        }
        CommandFeedback.feedback(source,
            Component.literal("This world now uses the settings for all worlds.").withStyle(ChatFormatting.AQUA));
        return Command.SINGLE_SUCCESS;
    }

    private static int noWorldFile(CommandSourceStack source) {
        CommandFeedback.error(source,
            Component.literal("This world has no settings of its own.").withStyle(ChatFormatting.GRAY));
        return 0;
    }

    private static Component path(String file) {
        return Component.literal("\n  " + file).withStyle(ChatFormatting.DARK_AQUA);
    }
}
