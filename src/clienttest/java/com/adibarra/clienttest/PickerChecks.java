package com.adibarra.clienttest;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.screens.Screen;

/**
 * checks the enchantment picker, which has no world to read enchantments from
 * on the title screen
 */
final class PickerChecks {
    private static final String KEY = "disable_enchantments";

    private final Minecraft client;
    private final Script script;
    private final Input input;
    private final ConfigScreenDriver config;

    /** check the picker with the shared input and screen driver */
    PickerChecks(Minecraft client, Script script, Input input, ConfigScreenDriver config) {
        this.client = client;
        this.script = script;
        this.input = input;
        this.config = config;
    }

    /** queue opening the picker, reading its rows and going back */
    void plan(String where) {
        script.section(where + " picker");
        Screen[] before = new Screen[1];
        script.step("remember the screen", 1, () -> before[0] = client.screen);
        script.step("resize to wide", 20, () -> Layout.WIDE.apply(client));
        config.open();
        config.clickTab(ConfigScreenDriver.tabIndex(ConfigScreenDriver.categoryOf(KEY)));
        config.turnOn(KEY + "_enabled");
        config.reveal(KEY);
        script.step("open the picker", 5, () -> input.click(config.editorX(KEY) + 2, config.rowTop(KEY) + 10));
        script.step("read the picker", 1, () -> {
            boolean open = client.screen != config.opened();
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
        ContainerObjectSelectionList<?> list = (ContainerObjectSelectionList<?>) ConfigScreenDriver.read(client.screen,
            "list");
        return list.children().stream().map(row -> ((Checkbox) row.children().get(0)).getMessage().getString())
            .toList();
    }
}
