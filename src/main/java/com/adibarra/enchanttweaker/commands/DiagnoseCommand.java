package com.adibarra.enchanttweaker.commands;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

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
    public static int run(CommandContext<ServerCommandSource> context) {
        ADConfig config = ETConfig.storage();
        List<Text> msg = new ArrayList<>();

        Map<String, String> activeCompat = ETConfig.compatOverrides();

        header(msg, "Mod Status");
        row(msg, "saved mod_enabled",
            CommandFeedback.value(ETConfig.savedValues().getOrDefault("mod_enabled", "false")));
        row(msg, "startup enabled", CommandFeedback.value(Boolean.toString(ETConfig.startupEnabled())));
        row(msg, "effective mod_enabled", CommandFeedback.value(Boolean.toString(ETConfig.enabled("mod_enabled"))));
        row(msg, "applied mixins",
            Text.literal(String.valueOf(ETMixinPlugin.getNumMixins())).formatted(Formatting.AQUA));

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
            row(msg, key,
                Text.literal("saved " + entry.getValue() + ", effective " + effective).formatted(Formatting.YELLOW));
            String reason = ETConfig.reason(key);
            if (!reason.isEmpty())
                msg.add(Text.literal(" (" + reason + ")").formatted(Formatting.GRAY));
        }
        if (!anyDifference)
            msg.add(Text.literal("\n  (none)").formatted(Formatting.DARK_GRAY));

        header(msg, "Compatibility Overrides");
        if (activeCompat.isEmpty()) {
            msg.add(Text.literal("\n  (none)").formatted(Formatting.DARK_GRAY));
        } else {
            for (Map.Entry<String, String> entry : activeCompat.entrySet()) {
                msg.add(Text.literal("\n  "));
                msg.add(Text.literal(entry.getKey()).formatted(Formatting.GOLD));
                msg.add(Text.literal(" -> " + entry.getValue()).formatted(Formatting.GRAY));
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
        row(msg, "cost", Text.literal(repairCost + " ingots" + costNote).formatted(Formatting.BLUE));

        header(msg, "Config File");
        String source = ETConfig.worldSettings() ? "this world" : "all worlds";
        if (ETConfig.worldFailed())
            source += " (this world's file could not be loaded)";
        row(msg, "source", Text.literal(source).formatted(ETConfig.worldFailed() ? Formatting.RED : Formatting.AQUA));
        row(msg, "path", Text.literal(config.getConfigPath()).formatted(Formatting.AQUA));
        row(msg, "keys", Text.literal(String.valueOf(config.getKeys().size())).formatted(Formatting.AQUA));
        row(msg, "config_version", CommandFeedback.value(config.getOrDefault("config_version", "?")));
        row(msg, "loaded", CommandFeedback.value(Boolean.toString(config.isLoaded())));

        CommandFeedback.feedback(context.getSource(), msg);
        return Command.SINGLE_SUCCESS;
    }

    private static void header(List<Text> msg, String title) {
        msg.add(
            Text.literal("\n").append(Text.literal("== " + title + " ==").formatted(Formatting.AQUA, Formatting.BOLD)));
    }

    private static void row(List<Text> msg, String label, Text value) {
        msg.add(Text.literal("\n  " + label + ": ").formatted(Formatting.GRAY));
        msg.add(value);
    }
}
