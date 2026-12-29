package com.adibarra.enchanttweaker.commands;

import java.util.List;
import java.util.Locale;

import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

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
    public static MutableComponent message(List<Component> parts) {
        MutableComponent out = Component.empty()
            .append(Component.literal(EnchantTweaker.PREFIX).withStyle(ChatFormatting.GREEN));
        for (Component part : parts)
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
    public static void feedback(CommandSourceStack source, List<Component> parts) {
        MutableComponent out = message(parts);
        source.sendSuccess(() -> out, false);
    }

    /**
     * sends a prefixed message to the command source
     *
     * @param source
     *            the command source
     * @param parts
     *            the message parts in order
     */
    public static void feedback(CommandSourceStack source, Component... parts) {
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
    public static void error(CommandSourceStack source, Component... parts) {
        source.sendFailure(message(List.of(parts)));
    }

    /**
     * builds a clickable link that runs an `/et` command
     *
     * @param args
     *            the text after `/et `
     * @return the link text
     */
    public static MutableComponent commandLink(String args) {
        String cmd = "/" + ETCommands.BASE_CMD + " " + args;
        return Component.literal(cmd)
            .setStyle(Style.EMPTY.withColor(ChatFormatting.AQUA).withClickEvent(new ClickEvent.RunCommand(cmd))
                .withHoverEvent(new HoverEvent.ShowText(Component.literal("Click to run " + cmd))));
    }

    /**
     * colors a config value by its kind, showing an empty value as (empty)
     *
     * @param value
     *            the value to show
     * @return the colored value
     */
    public static MutableComponent value(String value) {
        if (value.isEmpty())
            return Component.literal("(empty)").withStyle(ChatFormatting.DARK_GRAY);
        return Component.literal(value).withStyle(switch (value.toLowerCase(Locale.ROOT)) {
            case "true" -> ChatFormatting.GREEN;
            case "false" -> ChatFormatting.RED;
            default -> isNumber(value) ? ChatFormatting.BLUE : ChatFormatting.GOLD;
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
