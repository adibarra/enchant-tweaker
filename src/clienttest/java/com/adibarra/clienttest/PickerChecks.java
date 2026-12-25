package com.adibarra.clienttest;

import java.util.List;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.CheckboxWidget;
import net.minecraft.client.gui.widget.ElementListWidget;

/**
 * checks the enchantment picker, which has no world to read enchantments from
 * on the title screen
 */
final class PickerChecks {
    private static final String KEY = "disable_enchantments";

    private final MinecraftClient client;
    private final Script script;
    private final Input input;
    private final ConfigScreenDriver config;

    /** check the picker with the shared input and screen driver */
    PickerChecks(MinecraftClient client, Script script, Input input, ConfigScreenDriver config) {
        this.client = client;
        this.script = script;
        this.input = input;
        this.config = config;
    }

    /** queue opening the picker, reading its rows and going back */
    void plan(String where) {
        script.section(where + " picker");
        Screen[] before = new Screen[1];
        script.step("remember the screen", 1, () -> before[0] = client.currentScreen);
        script.step("resize to wide", 20, () -> Layout.WIDE.apply(client));
        config.open();
        config.clickTab(ConfigScreenDriver.tabIndex(ConfigScreenDriver.categoryOf(KEY)));
        config.turnOn(KEY + "_enabled");
        config.reveal(KEY);
        script.step("open the picker", 5, () -> input.click(config.editorX(KEY) + 2, config.rowTop(KEY) + 10));
        script.step("read the picker", 1, () -> {
            boolean open = client.currentScreen != config.opened();
            List<String> labels = open ? labels() : List.of();
            script.check("the picker lists enchantments with their items",
                labels.size() >= 42 && labels.stream().anyMatch(label -> label.startsWith("Mending  "))
                    && labels.stream().noneMatch(label -> label.contains("enchantment.minecraft")),
                labels.size() + " rows " + labels.stream().limit(3).toList());
            script.shot("picker");
            client.setScreen(before[0]);
        });
    }

    private List<String> labels() {
        ElementListWidget<?> list = (ElementListWidget<?>) ConfigScreenDriver.read(client.currentScreen, "list");
        return list.children().stream().map(row -> ((CheckboxWidget) row.children().get(0)).getMessage().getString())
            .toList();
    }
}
