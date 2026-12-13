package com.adibarra.enchanttweaker.commands;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.command.CommandSource;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.commands.suggestions.ValueSuggestion;

/** `/et config [key] [value]` and `/et config reset <key|all>` */
public final class ConfigCommand {
    private static final Set<String> TRUE_ALIASES = Set.of("true", "t", "yes", "on", "enable", "enabled");
    private static final Set<String> FALSE_ALIASES = Set.of("false", "f", "no", "off", "disable", "disabled");

    /** suggests a key, then values for that key once a space follows it */
    public static final SuggestionProvider<ServerCommandSource> ENTRY_SUGGESTIONS = (context, builder) -> {
        String input = builder.getRemaining();
        int keyEnd = skip(input, 0, false);
        if (keyEnd == input.length()) {
            Stream<String> trades = context.getSource().getRegistryManager().get(RegistryKeys.ENCHANTMENT).getIds()
                .stream().map(id -> "trade_" + id);
            return CommandSource.suggestMatching(Stream.concat(editableKeys(), trades).distinct(), builder);
        }
        int valueStart = skip(input, keyEnd, true);
        return ValueSuggestion.suggest(input.substring(0, keyEnd), context.getSource().getRegistryManager(),
            builder.createOffset(builder.getStart() + valueStart));
    };

    /** suggests `all` and every saved key that can be reset */
    public static final SuggestionProvider<ServerCommandSource> RESET_SUGGESTIONS = (context, builder) -> CommandSource
        .suggestMatching(Stream.concat(Stream.of("all"), editableKeys()), builder);

    /**
     * shows how to use the config command
     *
     * @param context
     *            the command context
     * @return always 1
     */
    public static int usage(CommandContext<ServerCommandSource> context) {
        CommandFeedback.feedback(context.getSource(), Text.literal("Usage:"),
            Text.literal("\n  /et config ").formatted(Formatting.AQUA),
            Text.literal("<key> ").formatted(Formatting.RED), Text.literal("[value]").formatted(Formatting.GRAY),
            Text.literal("\n  /et config list ").formatted(Formatting.AQUA),
            Text.literal("[category] [page]").formatted(Formatting.GRAY),
            Text.literal("\n  /et config reset ").formatted(Formatting.AQUA),
            Text.literal("<key|all>").formatted(Formatting.RED));
        return Command.SINGLE_SUCCESS;
    }

    /**
     * shows a key when the entry has no value and sets it otherwise
     *
     * @param context
     *            the command context with an `entry` argument
     * @return 1 on success, 0 on failure
     * @throws CommandSyntaxException
     *             if a quoted value has trailing text
     */
    public static int entry(CommandContext<ServerCommandSource> context) throws CommandSyntaxException {
        String input = StringArgumentType.getString(context, "entry");
        int keyEnd = skip(input, 0, false);
        String key = input.substring(0, keyEnd);
        int valueStart = skip(input, keyEnd, true);
        if (valueStart == input.length())
            return get(context.getSource(), key);
        String value = input.substring(valueStart).trim();
        if (StringReader.isQuotedStringStart(value.charAt(0))) {
            StringReader reader = new StringReader(value);
            value = reader.readQuotedString();
            reader.skipWhitespace();
            if (reader.canRead())
                throw CommandSyntaxException.BUILT_IN_EXCEPTIONS.dispatcherUnknownArgument().createWithContext(reader);
        }
        return set(context.getSource(), key, value);
    }

    /**
     * shows how to use the reset command
     *
     * @param context
     *            the command context
     * @return always 1
     */
    public static int resetUsage(CommandContext<ServerCommandSource> context) {
        CommandFeedback.feedback(context.getSource(), Text.literal("Usage: "),
            Text.literal("/et config reset ").formatted(Formatting.AQUA),
            Text.literal("<key|all>").formatted(Formatting.RED));
        return Command.SINGLE_SUCCESS;
    }

    /**
     * restores one key, or every key for `all`, to its default
     *
     * @param context
     *            the command context with a `key` argument
     * @return 1 on success, 0 on failure
     */
    public static int reset(CommandContext<ServerCommandSource> context) {
        ServerCommandSource source = context.getSource();
        String typed = StringArgumentType.getString(context, "key");
        if (typed.equalsIgnoreCase("all"))
            return resetAll(source);

        String key = editableKey(source, typed, "reset");
        if (key == null)
            return 0;
        return save(source, key, ETConfigSchema.defaultOf(key), "' reset to '");
    }

    private static int get(ServerCommandSource source, String typed) {
        ETConfigSchema.Option option = ETConfigSchema.option(typed);
        if (option == null)
            return unknownKey(source, typed);
        String key = option.key();
        String saved = ETConfig.savedValues().getOrDefault(key, option.defaultValue());
        List<Text> msg = new ArrayList<>();
        msg.add(Text.literal("Key '" + key + "' is set to '").formatted(Formatting.GRAY));
        msg.add(CommandFeedback.value(saved));
        msg.add(Text.literal("'. Effective value is '").formatted(Formatting.GRAY));
        msg.add(CommandFeedback.value(ETConfig.getOrDefault(key, saved)));
        msg.add(Text.literal("'.").formatted(Formatting.GRAY));
        String reason = ETConfig.reason(key);
        if (!reason.isEmpty())
            msg.add(Text.literal("\n" + reason).formatted(Formatting.YELLOW));
        CommandFeedback.feedback(source, msg);
        return Command.SINGLE_SUCCESS;
    }

    private static int set(ServerCommandSource source, String typed, String rawValue) {
        String key = editableKey(source, typed, "changed");
        if (key == null)
            return 0;

        String input = rawValue;
        if (ETConfigSchema.typeOf(key) == ETConfigSchema.ValueType.BOOLEAN) {
            String lower = rawValue.toLowerCase(Locale.ROOT);
            input = TRUE_ALIASES.contains(lower) ? "true" : FALSE_ALIASES.contains(lower) ? "false" : rawValue;
        }
        String value = ETConfigSchema.normalizeValue(key, input);
        if (value == null) {
            CommandFeedback.error(source, Text.literal("Value '").formatted(Formatting.GRAY),
                Text.literal(input).formatted(Formatting.RED),
                Text.literal("' is not valid for '").formatted(Formatting.GRAY), Text.literal(key),
                Text.literal("'. Expected ").formatted(Formatting.GRAY),
                Text.literal(ETConfigSchema.expected(key)).formatted(Formatting.AQUA),
                Text.literal(".").formatted(Formatting.GRAY));
            return 0;
        }
        return save(source, key, value, "' set to '");
    }

    private static int resetAll(ServerCommandSource source) {
        Map<String, String> defaults = new LinkedHashMap<>(ETConfigSchema.defaults());
        ETConfig.savedValues().keySet().stream().filter(ETConfigSchema::isDynamicKey)
            .forEach(key -> defaults.put(key, ETConfigSchema.defaultOf(key)));

        int restored = 0;
        for (Map.Entry<String, String> entry : defaults.entrySet()) {
            if (!entry.getValue().equals(ETConfig.savedValues().get(entry.getKey())))
                restored++;
        }

        if (!ETConfig.apply(defaults, source.getServer())) {
            CommandFeedback.error(source,
                Text.literal("Could not save the config file. No values were changed.").formatted(Formatting.GRAY));
            return 0;
        }

        List<Text> msg = new ArrayList<>();
        msg.add(Text.literal("Restored ").formatted(Formatting.GRAY));
        msg.add(Text.literal(String.valueOf(restored)).formatted(Formatting.AQUA));
        msg.add(Text.literal(" config key" + (restored == 1 ? "" : "s") + " to defaults.").formatted(Formatting.GRAY));
        if (defaults.entrySet().stream().anyMatch(entry -> needsRestart(entry.getKey(), entry.getValue())))
            msg.add(restartNotice(source));
        CommandFeedback.feedback(source, msg);
        return Command.SINGLE_SUCCESS;
    }

    /**
     * saves one value and reports the result, with verb placed between the key and
     * the value
     */
    private static int save(ServerCommandSource source, String key, String value, String verb) {
        if (!ETConfig.apply(Map.of(key, value), source.getServer())) {
            CommandFeedback.error(source, Text.literal("Could not save key '").formatted(Formatting.GRAY),
                Text.literal(key).formatted(Formatting.RED),
                Text.literal("' to the config file. The value was not changed.").formatted(Formatting.GRAY));
            return 0;
        }

        List<Text> msg = new ArrayList<>();
        msg.add(Text.literal("Key '").formatted(Formatting.GRAY));
        msg.add(Text.literal(key));
        msg.add(Text.literal(verb).formatted(Formatting.GRAY));
        msg.add(CommandFeedback.value(value));
        msg.add(Text.literal("'.").formatted(Formatting.GRAY));
        if (needsRestart(key, value))
            msg.add(restartNotice(source));
        CommandFeedback.feedback(source, msg);
        return Command.SINGLE_SUCCESS;
    }

    /**
     * resolves a typed key to its canonical spelling, or reports why it cannot be
     * edited and returns null
     */
    private static String editableKey(ServerCommandSource source, String typed, String action) {
        ETConfigSchema.Option option = ETConfigSchema.option(typed);
        if (option == null) {
            unknownKey(source, typed);
            return null;
        }
        if (ETConfigSchema.isReserved(option.key())) {
            CommandFeedback.error(source, Text.literal("Key '").formatted(Formatting.GRAY),
                Text.literal(option.key()).formatted(Formatting.RED),
                Text.literal("' is reserved and cannot be " + action + ".").formatted(Formatting.GRAY));
            return null;
        }
        return option.key();
    }

    private static int unknownKey(ServerCommandSource source, String key) {
        CommandFeedback.error(source, Text.literal("Key '").formatted(Formatting.GRAY),
            Text.literal(key).formatted(Formatting.RED), Text.literal("' does not exist.").formatted(Formatting.GRAY));
        return 0;
    }

    private static boolean needsRestart(String key, String value) {
        return ETConfigSchema.needsRestart(key, value, ETConfig.startupEnabled());
    }

    private static Text restartNotice(ServerCommandSource source) {
        String server = source.getServer().isDedicated() ? "server " : "";
        return Text.literal("\nThis change requires a " + server + "restart to take effect.")
            .formatted(Formatting.LIGHT_PURPLE);
    }

    /** reserved keys are read-only from commands, so they are never suggested */
    private static Stream<String> editableKeys() {
        return ETConfig.savedValues().keySet().stream().filter(key -> !ETConfigSchema.isReserved(key));
    }

    /** advances past whitespace, or past non-whitespace when whitespace is false */
    private static int skip(String input, int index, boolean whitespace) {
        while (index < input.length() && Character.isWhitespace(input.charAt(index)) == whitespace)
            index++;
        return index;
    }
}
