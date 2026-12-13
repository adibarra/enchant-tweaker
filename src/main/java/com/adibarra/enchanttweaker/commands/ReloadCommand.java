package com.adibarra.enchanttweaker.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import com.adibarra.enchanttweaker.ETConfig;

public class ReloadCommand implements Command<ServerCommandSource> {

    @Override
    public int run(CommandContext<ServerCommandSource> context) {
        if (!ETConfig.reload(context.getSource().getServer())) {
            CommandFeedback.error(context.getSource(),
                Text.literal("Config reload failed. The previous settings remain active.").formatted(Formatting.RED));
            return 0;
        }

        CommandFeedback.feedback(context.getSource(), Text.literal("Config Reloaded!").formatted(Formatting.AQUA));
        return Command.SINGLE_SUCCESS;
    }
}
