package com.adibarra.enchanttweaker.commands;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.mojang.brigadier.Command;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.utils.ADText;

public final class SetCommand {

    /**
     * validates and saves a new value for a key
     *
     * @param source
     *            the command source
     * @param key
     *            the key as typed
     * @param rawValue
     *            the value as typed
     * @return 1 on success, 0 if the key or value was rejected
     */
    public static int set(ServerCommandSource source, String key, String rawValue) {
        String value = ETConfigSchema.typeOf(key) == ETConfigSchema.ValueType.BOOLEAN ? boolString(rawValue) : rawValue;

        // key must exist before we can set it
        if (!ETConfigSchema.isKnown(key)) {
            CommandFeedback.error(source, Text.literal("Key '").formatted(Formatting.GRAY),
                Text.literal(key).formatted(Formatting.RED),
                Text.literal("' does not exist.").formatted(Formatting.GRAY));
            return 0;
        }

        // reserved config keys are managed internally and cannot be changed
        if (ETConfigSchema.isReserved(key)) {
            CommandFeedback.error(source, Text.literal("Key '").formatted(Formatting.GRAY),
                Text.literal(key).formatted(Formatting.RED),
                Text.literal("' is reserved and cannot be changed.").formatted(Formatting.GRAY));
            return 0;
        }
        key = ETConfigSchema.option(key).key();

        // value must be valid for the key's type
        if (!ETConfigSchema.isValid(key, value)) {
            CommandFeedback.error(source, Text.literal("Value '").formatted(Formatting.GRAY),
                Text.literal(value).formatted(Formatting.RED),
                Text.literal("' is not valid for '").formatted(Formatting.GRAY), Text.literal(key),
                Text.literal("'. Expected ").formatted(Formatting.GRAY),
                Text.literal(ETConfigSchema.expected(key)).formatted(Formatting.AQUA),
                Text.literal(".").formatted(Formatting.GRAY));
            return 0;
        }

        // save to disk, then publish to gameplay and clients
        value = ETConfigSchema.normalizeValue(key, value);
        if (!ETConfig.apply(Map.of(key, value), source.getServer())) {
            CommandFeedback.error(source, Text.literal("Failed to persist key '").formatted(Formatting.GRAY),
                Text.literal(key).formatted(Formatting.RED),
                Text.literal("'. The value was not changed.").formatted(Formatting.GRAY));
            return 0;
        }

        List<Text> msg = new ArrayList<>();
        msg.add(Text.literal("Key '").formatted(Formatting.GRAY));
        msg.add(Text.literal(key));
        msg.add(Text.literal("' set to '").formatted(Formatting.GRAY));
        msg.add(ADText.colorValue(value));
        msg.add(Text.literal("'.").formatted(Formatting.GRAY));
        if (key.equals("mod_enabled") && Boolean.parseBoolean(value) != ETConfig.startupEnabled()) {
            String isServer = source.getServer().isDedicated() ? "server " : "";
            msg.add(Text.literal("\nThis change requires a " + isServer + "restart to take effect.")
                .formatted(Formatting.LIGHT_PURPLE));
        }
        CommandFeedback.feedback(source, msg);
        return Command.SINGLE_SUCCESS;
    }

    private static String boolString(String value) {
        String normalized = value.toLowerCase(Locale.ROOT);
        if (ADText.TRUE_VALUES.contains(normalized))
            return "true";
        if (ADText.FALSE_VALUES.contains(normalized))
            return "false";
        return value;
    }
}
