package com.adibarra.enchanttweaker.commands;

import java.util.stream.Stream;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.command.CommandSource;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.utils.ADText;

public final class GetCommand {

    // reserved keys are read-only from commands, so keep them out of tab-completion
    public static final SuggestionProvider<ServerCommandSource> KEY_SUGGESTIONS = (context, builder) -> CommandSource
        .suggestMatching(
            Stream.concat(ETConfig.savedValues().keySet().stream().filter(key -> !ETConfigSchema.isReserved(key)),
                context.getSource().getRegistryManager().get(RegistryKeys.ENCHANTMENT).getIds().stream()
                    .map(id -> "trade_" + id))
                .distinct(),
            builder);

    /**
     * shows a key's saved and effective values
     *
     * @param source
     *            the command source
     * @param requestedKey
     *            the key as typed
     * @return 1 on success, 0 if the key does not exist
     */
    public static int get(ServerCommandSource source, String requestedKey) {
        ETConfigSchema.Option option = ETConfigSchema.option(requestedKey);
        String key = option == null ? requestedKey : option.key();
        String value = option == null ? null : ETConfig.savedValues().getOrDefault(key, option.defaultValue());

        if (value != null) {
            Text message = Text.literal("Key '" + key + "' is set to '").formatted(Formatting.GRAY)
                .append(ADText.colorValue(value.isEmpty() ? "(empty)" : value))
                .append(Text.literal("'. Effective value ").formatted(Formatting.GRAY))
                .append(ADText.colorValue(ETConfig.getOrDefault(key, value)));
            String reason = ETConfig.reason(key);
            if (!reason.isEmpty())
                message = message.copy().append(Text.literal("\n" + reason).formatted(Formatting.YELLOW));
            CommandFeedback.feedback(source, message);
            return Command.SINGLE_SUCCESS;
        }

        CommandFeedback.error(source, Text.literal("Key '").formatted(Formatting.GRAY),
            Text.literal(key).formatted(Formatting.RED), Text.literal("' does not exist.").formatted(Formatting.GRAY));
        return 0;
    }
}
