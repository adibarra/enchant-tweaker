package com.adibarra.enchanttweaker.commands;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import com.adibarra.enchanttweaker.commands.suggestions.ValueSuggestion;

public class ConfigCommand implements Command<ServerCommandSource> {

    public static final SuggestionProvider<ServerCommandSource> ENTRY_SUGGESTIONS = (context, builder) -> {
        String input = builder.getRemaining();
        int keyEnd = skip(input, 0, false);
        if (keyEnd == input.length())
            return GetCommand.KEY_SUGGESTIONS.getSuggestions(context, builder);
        int valueStart = skip(input, keyEnd, true);
        return ValueSuggestion.suggest(input.substring(0, keyEnd), context.getSource().getRegistryManager(),
            builder.createOffset(builder.getStart() + valueStart));
    };

    /**
     * runs the config command with a key and optional value, showing the key when
     * no value is given and setting it otherwise
     *
     * @param context
     *            the command context
     * @return 1 on success, 0 on failure
     * @throws CommandSyntaxException
     *             if a quoted value has trailing text
     */
    public static int executeEntry(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        String input = StringArgumentType.getString(context, "entry");
        int keyEnd = skip(input, 0, false);
        String key = input.substring(0, keyEnd);
        int valueStart = skip(input, keyEnd, true);
        if (valueStart == input.length())
            return GetCommand.get(context.getSource(), key);
        String value = input.substring(valueStart).trim();
        if (!value.isEmpty() && StringReader.isQuotedStringStart(value.charAt(0))) {
            StringReader reader = new StringReader(value);
            value = reader.readQuotedString();
            reader.skipWhitespace();
            if (reader.canRead())
                throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().createWithContext(reader);
        }
        return SetCommand.set(context.getSource(), key, value);
    }

    /** advances past whitespace, or past non-whitespace when whitespace is false */
    private static int skip(String input, int index, boolean whitespace) {
        while (index < input.length() && Character.isWhitespace(input.charAt(index)) == whitespace)
            index++;
        return index;
    }

    @Override
    public int run(CommandContext<ServerCommandSource> context) {
        CommandFeedback.feedback(context.getSource(), Text.literal("Usage:"),
            Text.literal("\n  /et config ").formatted(Formatting.AQUA),
            Text.literal("<key> ").formatted(Formatting.RED), Text.literal("[value]").formatted(Formatting.GRAY),
            Text.literal("\n  /et config list ").formatted(Formatting.AQUA),
            Text.literal("[category] [page]").formatted(Formatting.GRAY),
            Text.literal("\n  /et config reset ").formatted(Formatting.AQUA),
            Text.literal("<key|all>").formatted(Formatting.RED));
        return Command.SINGLE_SUCCESS;
    }
}
