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
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.commands.suggestions.ValueSuggestion;

/** `/et config [key] [value]` and `/et config reset <key|all>` */
public final class ConfigCommand {
    private static final Set<String> TRUE_ALIASES = Set.of("true", "t", "yes", "on", "enable", "enabled");
    private static final Set<String> FALSE_ALIASES = Set.of("false", "f", "no", "off", "disable", "disabled");

    /** suggests a key, then values for that key once a space follows it */
    public static final SuggestionProvider<CommandSourceStack> ENTRY_SUGGESTIONS = (context, builder) -> {
        String input = builder.getRemaining();
        int keyEnd = skip(input, 0, false);
        if (keyEnd == input.length()) {
            Stream<String> trades = context.getSource().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).keySet()
                .stream().map(id -> "trade_" + id);
            return SharedSuggestionProvider.suggest(Stream.concat(editableKeys(), trades).distinct(), builder);
        }
        int valueStart = skip(input, keyEnd, true);
        return ValueSuggestion.suggest(input.substring(0, keyEnd), context.getSource().registryAccess(),
            builder.createOffset(builder.getStart() + valueStart));
    };

    /** suggests `all` and every saved key that can be reset */
    public static final SuggestionProvider<CommandSourceStack> RESET_SUGGESTIONS = (context,
        builder) -> SharedSuggestionProvider.suggest(Stream.concat(Stream.of("all"), editableKeys()), builder);

    /**
     * shows how to use the config command
     *
     * @param context
     *            the command context
     * @return always 1
     */
    public static int usage(CommandContext<CommandSourceStack> context) {
        CommandFeedback.feedback(context.getSource(), Component.literal("Usage:"),
            Component.literal("\n  /et config ").withStyle(ChatFormatting.AQUA),
            Component.literal("<key> ").withStyle(ChatFormatting.RED),
            Component.literal("[value]").withStyle(ChatFormatting.GRAY),
            Component.literal("\n  /et config list ").withStyle(ChatFormatting.AQUA),
            Component.literal("[category] [page]").withStyle(ChatFormatting.GRAY),
            Component.literal("\n  /et config reset ").withStyle(ChatFormatting.AQUA),
            Component.literal("<key|all>").withStyle(ChatFormatting.RED));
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
    public static int entry(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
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
    public static int resetUsage(CommandContext<CommandSourceStack> context) {
        CommandFeedback.feedback(context.getSource(), Component.literal("Usage: "),
            Component.literal("/et config reset ").withStyle(ChatFormatting.AQUA),
            Component.literal("<key|all>").withStyle(ChatFormatting.RED));
        return Command.SINGLE_SUCCESS;
    }

    /**
     * restores one key, or every key for `all`, to its default
     *
     * @param context
     *            the command context with a `key` argument
     * @return 1 on success, 0 on failure
     */
    public static int reset(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        String typed = StringArgumentType.getString(context, "key");
        if (typed.equalsIgnoreCase("all"))
            return resetAll(source);

        String key = editableKey(source, typed, "reset");
        if (key == null)
            return 0;
        return save(source, key, ETConfigSchema.defaultOf(key), "' reset to '");
    }

    private static int get(CommandSourceStack source, String typed) {
        ETConfigSchema.Option option = ETConfigSchema.option(typed);
        if (option == null)
            return unknownKey(source, typed);
        String key = option.key();
        String saved = ETConfig.savedValues().getOrDefault(key, option.defaultValue());
        List<Component> msg = new ArrayList<>();
        msg.add(Component.literal("Key '" + key + "' is set to '").withStyle(ChatFormatting.GRAY));
        msg.add(CommandFeedback.value(saved));
        msg.add(Component.literal("'. Effective value is '").withStyle(ChatFormatting.GRAY));
        msg.add(CommandFeedback.value(ETConfig.getOrDefault(key, saved)));
        msg.add(Component.literal("'.").withStyle(ChatFormatting.GRAY));
        String reason = ETConfig.reason(key);
        if (!reason.isEmpty())
            msg.add(Component.literal("\n" + reason).withStyle(ChatFormatting.YELLOW));
        CommandFeedback.feedback(source, msg);
        return Command.SINGLE_SUCCESS;
    }

    private static int set(CommandSourceStack source, String typed, String rawValue) {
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
            CommandFeedback.error(source, Component.literal("Value '").withStyle(ChatFormatting.GRAY),
                Component.literal(input).withStyle(ChatFormatting.RED),
                Component.literal("' is not valid for '").withStyle(ChatFormatting.GRAY), Component.literal(key),
                Component.literal("'. Expected ").withStyle(ChatFormatting.GRAY),
                Component.literal(ETConfigSchema.expected(key)).withStyle(ChatFormatting.AQUA),
                Component.literal(".").withStyle(ChatFormatting.GRAY));
            return 0;
        }
        return save(source, key, value, "' set to '");
    }

    private static int resetAll(CommandSourceStack source) {
        Map<String, String> defaults = new LinkedHashMap<>(ETConfigSchema.defaults());
        ETConfig.savedValues().keySet().stream().filter(ETConfigSchema::isDynamicKey)
            .forEach(key -> defaults.put(key, ETConfigSchema.defaultOf(key)));

        int restored = 0;
        for (Map.Entry<String, String> entry : defaults.entrySet()) {
            if (!entry.getValue().equals(ETConfig.savedValues().get(entry.getKey())))
                restored++;
        }

        if (!ETConfig.apply(defaults, source.getServer())) {
            CommandFeedback.error(source, Component.literal("Could not save the config file. No values were changed.")
                .withStyle(ChatFormatting.GRAY));
            return 0;
        }

        List<Component> msg = new ArrayList<>();
        msg.add(Component.literal("Restored ").withStyle(ChatFormatting.GRAY));
        msg.add(Component.literal(String.valueOf(restored)).withStyle(ChatFormatting.AQUA));
        msg.add(Component.literal(" config key" + (restored == 1 ? "" : "s") + " to defaults.")
            .withStyle(ChatFormatting.GRAY));
        if (defaults.entrySet().stream().anyMatch(entry -> ETConfig.needsRestart(entry.getKey(), entry.getValue())))
            msg.add(restartNotice(source));
        CommandFeedback.feedback(source, msg);
        return Command.SINGLE_SUCCESS;
    }

    /**
     * saves one value and reports the result, with verb placed between the key and
     * the value
     */
    private static int save(CommandSourceStack source, String key, String value, String verb) {
        if (!ETConfig.apply(Map.of(key, value), source.getServer())) {
            CommandFeedback.error(source, Component.literal("Could not save key '").withStyle(ChatFormatting.GRAY),
                Component.literal(key).withStyle(ChatFormatting.RED),
                Component.literal("' to the config file. The value was not changed.").withStyle(ChatFormatting.GRAY));
            return 0;
        }

        List<Component> msg = new ArrayList<>();
        msg.add(Component.literal("Key '").withStyle(ChatFormatting.GRAY));
        msg.add(Component.literal(key));
        msg.add(Component.literal(verb).withStyle(ChatFormatting.GRAY));
        msg.add(CommandFeedback.value(value));
        msg.add(Component.literal("'.").withStyle(ChatFormatting.GRAY));
        if (ETConfig.needsRestart(key, value))
            msg.add(restartNotice(source));
        CommandFeedback.feedback(source, msg);
        return Command.SINGLE_SUCCESS;
    }

    /**
     * resolves a typed key to its canonical spelling, or reports why it cannot be
     * edited and returns null
     */
    private static String editableKey(CommandSourceStack source, String typed, String action) {
        ETConfigSchema.Option option = ETConfigSchema.option(typed);
        if (option == null) {
            unknownKey(source, typed);
            return null;
        }
        if (ETConfigSchema.isReserved(option.key())) {
            CommandFeedback.error(source, Component.literal("Key '").withStyle(ChatFormatting.GRAY),
                Component.literal(option.key()).withStyle(ChatFormatting.RED),
                Component.literal("' is reserved and cannot be " + action + ".").withStyle(ChatFormatting.GRAY));
            return null;
        }
        return option.key();
    }

    private static int unknownKey(CommandSourceStack source, String key) {
        CommandFeedback.error(source, Component.literal("Key '").withStyle(ChatFormatting.GRAY),
            Component.literal(key).withStyle(ChatFormatting.RED),
            Component.literal("' does not exist.").withStyle(ChatFormatting.GRAY));
        return 0;
    }

    private static Component restartNotice(CommandSourceStack source) {
        String server = source.getServer().isDedicatedServer() ? "server " : "";
        return Component.literal("\nThis change requires a " + server + "restart to take effect.")
            .withStyle(ChatFormatting.LIGHT_PURPLE);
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
