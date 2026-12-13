package com.adibarra.enchanttweaker.commands;

import java.util.List;
import java.util.Locale;

import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import com.adibarra.enchanttweaker.ETCommands;
import com.adibarra.enchanttweaker.EnchantTweaker;

/** formatting shared by every command reply */
public final class CommandFeedback {

    private CommandFeedback() {
        throw new IllegalStateException("Utility class. Do not instantiate.");
    }

    /**
     * joins text parts behind the mod prefix
     *
     * @param parts
     *            the message parts in order
     * @return the prefixed message
     */
    public static MutableText message(List<Text> parts) {
        MutableText out = Text.empty().append(Text.literal(EnchantTweaker.PREFIX).formatted(Formatting.GREEN));
        for (Text part : parts)
            out.append(part);
        return out;
    }

    /**
     * sends a prefixed message to the command source
     *
     * @param source
     *            the command source
     * @param parts
     *            the message parts in order
     */
    public static void feedback(ServerCommandSource source, List<Text> parts) {
        MutableText out = message(parts);
        source.sendFeedback(() -> out, false);
    }

    /**
     * sends a prefixed message to the command source
     *
     * @param source
     *            the command source
     * @param parts
     *            the message parts in order
     */
    public static void feedback(ServerCommandSource source, Text... parts) {
        feedback(source, List.of(parts));
    }

    /**
     * sends a prefixed error to the command source
     *
     * @param source
     *            the command source
     * @param parts
     *            the message parts in order
     */
    public static void error(ServerCommandSource source, Text... parts) {
        source.sendError(message(List.of(parts)));
    }

    /**
     * builds a clickable link that runs an `/et` command
     *
     * @param args
     *            the text after `/et `
     * @return the link text
     */
    public static MutableText commandLink(String args) {
        String cmd = "/" + ETCommands.BASE_CMD + " " + args;
        return Text.literal(cmd)
            .setStyle(Style.EMPTY.withColor(Formatting.AQUA)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, cmd))
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, Text.literal("Click to run " + cmd))));
    }

    /**
     * colors a config value by its kind, showing an empty value as (empty)
     *
     * @param value
     *            the value to show
     * @return the colored value
     */
    public static MutableText value(String value) {
        if (value.isEmpty())
            return Text.literal("(empty)").formatted(Formatting.DARK_GRAY);
        return Text.literal(value).formatted(switch (value.toLowerCase(Locale.ROOT)) {
            case "true" -> Formatting.GREEN;
            case "false" -> Formatting.RED;
            default -> isNumber(value) ? Formatting.BLUE : Formatting.GOLD;
        });
    }

    private static boolean isNumber(String value) {
        try {
            Double.parseDouble(value);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
