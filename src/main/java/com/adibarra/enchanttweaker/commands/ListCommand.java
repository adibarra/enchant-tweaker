package com.adibarra.enchanttweaker.commands;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.command.CommandSource;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;

/** `/et config list [category] [page]` */
public final class ListCommand {
    private static final int PAGE_SIZE = 15;

    /** suggests `all` and every category */
    public static final SuggestionProvider<ServerCommandSource> CATEGORY_SUGGESTIONS = (context,
        builder) -> CommandSource.suggestMatching(Stream.concat(Stream.of("all"), ETConfigSchema.categories().stream()),
            builder);

    /**
     * lists every category with a link and its key count
     *
     * @param context
     *            the command context
     * @return always 1
     */
    public static int overview(CommandContext<ServerCommandSource> context) {
        List<Text> msg = new ArrayList<>();
        msg.add(Text.literal("Config categories:").formatted(Formatting.GRAY));
        for (String slug : ETConfigSchema.categories()) {
            int count = categoryKeys(slug).size();
            msg.add(Text.literal("\n  "));
            msg.add(CommandFeedback.commandLink("config list " + slug));
            msg.add(Text.literal(" - " + count + " key" + (count == 1 ? "" : "s")).formatted(Formatting.GRAY));
        }
        CommandFeedback.feedback(context.getSource(), msg);
        return Command.SINGLE_SUCCESS;
    }

    /**
     * lists the first page of a category
     *
     * @param context
     *            the command context with a `category` argument
     * @return 1 on success, 0 if the category does not exist
     */
    public static int firstPage(CommandContext<ServerCommandSource> context) {
        return list(context.getSource(), StringArgumentType.getString(context, "category"), 1);
    }

    /**
     * lists one page of a category
     *
     * @param context
     *            the command context with `category` and `page` arguments
     * @return 1 on success, 0 if the category or page does not exist
     */
    public static int page(CommandContext<ServerCommandSource> context) {
        return list(context.getSource(), StringArgumentType.getString(context, "category"),
            IntegerArgumentType.getInteger(context, "page"));
    }

    private static int list(ServerCommandSource source, String typedCategory, int page) {
        String category = typedCategory.toLowerCase(Locale.ROOT);
        List<String> keys = new ArrayList<>();
        if (category.equals("all")) {
            for (String slug : ETConfigSchema.categories())
                keys.addAll(categoryKeys(slug));
        } else if (ETConfigSchema.categories().contains(category)) {
            keys = categoryKeys(category);
        } else {
            CommandFeedback.error(source, Text.literal("Unknown category '").formatted(Formatting.GRAY),
                Text.literal(category).formatted(Formatting.RED), Text.literal("'.").formatted(Formatting.GRAY));
            return 0;
        }

        int totalPages = Math.max(1, (keys.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        if (page > totalPages) {
            CommandFeedback.error(source, Text.literal("Page ").formatted(Formatting.GRAY),
                Text.literal(String.valueOf(page)).formatted(Formatting.RED),
                Text.literal(" is out of range (1-" + totalPages + ").").formatted(Formatting.GRAY));
            return 0;
        }

        List<Text> msg = new ArrayList<>();
        msg.add(Text.literal(category).formatted(Formatting.AQUA));
        msg.add(Text.literal(" (page " + page + "/" + totalPages + ")").formatted(Formatting.GRAY));
        for (String key : keys.subList((page - 1) * PAGE_SIZE, Math.min(page * PAGE_SIZE, keys.size()))) {
            msg.add(Text.literal("\n  "));
            msg.add(Text.literal(key));
            msg.add(Text.literal(": ").formatted(Formatting.GRAY));
            msg.add(CommandFeedback.value(ETConfig.savedValues().getOrDefault(key, "")));
        }
        CommandFeedback.feedback(source, msg);
        return Command.SINGLE_SUCCESS;
    }

    /** gets the bundled keys in a category plus any saved namespaced trade keys */
    private static List<String> categoryKeys(String category) {
        List<String> keys = new ArrayList<>(ETConfigSchema.keysIn(category));
        ETConfig.savedValues().keySet().stream().filter(ETConfigSchema::isDynamicKey)
            .filter(key -> category.equals(ETConfigSchema.categoryOf(key))).sorted().forEach(keys::add);
        return keys;
    }
}
