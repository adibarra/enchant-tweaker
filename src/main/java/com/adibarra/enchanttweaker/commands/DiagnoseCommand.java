package com.adibarra.enchanttweaker.commands;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.ETMixinPlugin;
import com.adibarra.utils.ADConfig;

/** reports active settings, conflicts, and config details */
public final class DiagnoseCommand {
    /**
     * sends the diagnostics report
     *
     * @param context
     *            the command context
     * @return always 1
     */
    public static int run(CommandContext<CommandSourceStack> context) {
        ADConfig config = ETConfig.storage();
        List<Component> msg = new ArrayList<>();

        Map<String, String> activeCompat = ETConfig.compatOverrides();

        header(msg, "Mod Status");
        row(msg, "saved mod_enabled",
            CommandFeedback.value(ETConfig.savedValues().getOrDefault("mod_enabled", "false")));
        row(msg, "startup enabled", CommandFeedback.value(Boolean.toString(ETConfig.startupEnabled())));
        row(msg, "effective mod_enabled", CommandFeedback.value(Boolean.toString(ETConfig.enabled("mod_enabled"))));
        row(msg, "applied mixins",
            Component.literal(String.valueOf(ETMixinPlugin.getNumMixins())).withStyle(ChatFormatting.AQUA));

        header(msg, "Saved and Effective Differences");
        boolean anyDifference = false;
        for (Map.Entry<String, String> entry : ETConfig.savedValues().entrySet()) {
            String key = entry.getKey();
            if (!ETConfigSchema.isKnown(key) || ETConfigSchema.isReserved(key))
                continue;
            String effective = ETConfig.getOrDefault(key, entry.getValue());
            if (Objects.equals(entry.getValue(), effective))
                continue;
            anyDifference = true;
            row(msg, key, Component.literal("saved " + entry.getValue() + ", effective " + effective)
                .withStyle(ChatFormatting.YELLOW));
            String reason = ETConfig.reason(key);
            if (!reason.isEmpty())
                msg.add(Component.literal(" (" + reason + ")").withStyle(ChatFormatting.GRAY));
        }
        if (!anyDifference)
            msg.add(Component.literal("\n  (none)").withStyle(ChatFormatting.DARK_GRAY));

        header(msg, "Compatibility Overrides");
        if (activeCompat.isEmpty()) {
            msg.add(Component.literal("\n  (none)").withStyle(ChatFormatting.DARK_GRAY));
        } else {
            for (Map.Entry<String, String> entry : activeCompat.entrySet()) {
                msg.add(Component.literal("\n  "));
                msg.add(Component.literal(entry.getKey()).withStyle(ChatFormatting.GOLD));
                msg.add(Component.literal(" -> " + entry.getValue()).withStyle(ChatFormatting.GRAY));
            }
        }

        header(msg, "Anvil Repair");
        row(msg, "anvil_repair", CommandFeedback.value(Boolean.toString(ETConfig.enabled("anvil_repair"))));
        int repairCost = ETConfig.getOrDefault("anvil_repair_ingot_cost", 9);
        String costNote;
        if (repairCost <= 0) {
            costNote = " (repair disabled)";
        } else if (repairCost % 9 == 0) {
            int blocks = repairCost / 9;
            costNote = " (payable with " + blocks + " iron block" + (blocks == 1 ? "" : "s") + ")";
        } else {
            costNote = " (cannot be paid with iron blocks)";
        }
        row(msg, "cost", Component.literal(repairCost + " ingots" + costNote).withStyle(ChatFormatting.BLUE));

        header(msg, "Config File");
        String source = ETConfig.worldSettings() ? "this world" : "all worlds";
        if (ETConfig.worldFailed())
            source += " (this world's file could not be loaded)";
        row(msg, "source",
            Component.literal(source).withStyle(ETConfig.worldFailed() ? ChatFormatting.RED : ChatFormatting.AQUA));
        row(msg, "path", Component.literal(config.getConfigPath()).withStyle(ChatFormatting.AQUA));
        row(msg, "keys", Component.literal(String.valueOf(config.getKeys().size())).withStyle(ChatFormatting.AQUA));
        row(msg, "config_version", CommandFeedback.value(config.getOrDefault("config_version", "?")));
        row(msg, "loaded", CommandFeedback.value(Boolean.toString(config.isLoaded())));

        CommandFeedback.feedback(context.getSource(), msg);
        return Command.SINGLE_SUCCESS;
    }

    private static void header(List<Component> msg, String title) {
        msg.add(Component.literal("\n")
            .append(Component.literal("== " + title + " ==").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)));
    }

    private static void row(List<Component> msg, String label, Component value) {
        msg.add(Component.literal("\n  " + label + ": ").withStyle(ChatFormatting.GRAY));
        msg.add(value);
    }
}
