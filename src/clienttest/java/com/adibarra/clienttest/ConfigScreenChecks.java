package com.adibarra.clienttest;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ConfirmScreen;
import org.lwjgl.glfw.GLFW;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;

/**
 * checks the config screen in one layout with real clicks, drags and key
 * presses, from opening it to leaving it with escape or save
 */
final class ConfigScreenChecks {
    private static final String TOGGLE = "cheap_names";
    private static final String SLIDER = "anvil_damage_chance";
    private static final String TEXT = "nte_max_cost";
    private static final int ANVIL = ConfigScreenDriver.tabIndex("anvil_tweaks");

    private final MinecraftClient client;
    private final Script script;
    private final Input input;
    private final ConfigScreenDriver config;
    private final List<String> sliderValues = new ArrayList<>();
    private Map<String, String> draft = Map.of();

    /** check the screen with the shared input and screen driver */
    ConfigScreenChecks(MinecraftClient client, Script script, Input input, ConfigScreenDriver config) {
        this.client = client;
        this.script = script;
        this.input = input;
        this.config = config;
    }

    /**
     * queue every check in a layout, leaving with discard in the wide layout and
     * with save in the narrow one
     */
    void plan(Layout layout) {
        script.section(layout.name());
        script.step("resize to " + layout.name(), 20, () -> layout.apply(client));
        config.open();
        script.step("check layout", 1, () -> checkLayout(layout, "opens"));
        tabClicks();
        tabShortcuts();
        hover(layout);
        pendingDot();
        resetAndUndo();
        presets();
        resetAll();
        slider();
        textBox(layout);
        escape();
        if (layout.wide())
            discard();
        else
            save();
    }

    private void checkLayout(Layout layout, String when) {
        input.move(1, 1);
        List<String> problems = config.layoutProblems();
        boolean fits = client.currentScreen == config.opened() && config.wide() == layout.wide();
        String evidence = config.window() + " side panel " + config.wide() + " problems " + problems;
        script.check("config screen " + when + " in the " + layout.name() + " layout", fits && problems.isEmpty(),
            evidence);
        script.shot(when.replace(' ', '-'));
    }

    private void tabClicks() {
        List<Integer> order = new ArrayList<>(IntStream.range(1, ConfigScreenDriver.tabCount()).boxed().toList());
        order.add(0);
        for (int tab : order) {
            config.clickTab(tab);
            String name = "clicking tab " + tab + " shows '" + ConfigScreenDriver.category(tab) + "'";
            script.step("check tab " + tab, 1, () -> script.check(name, config.onTab(tab), config.tabState()));
        }
    }

    private void tabShortcuts() {
        for (int tab = 0; tab < ConfigScreenDriver.tabCount(); tab++) {
            int index = tab;
            String name = "ctrl+" + (index + 1) + " shows '" + ConfigScreenDriver.category(index) + "'";
            script.step("press ctrl+" + (index + 1), 3, () -> input.ctrl(GLFW.GLFW_KEY_1 + index));
            script.step("check ctrl+" + (index + 1), 1,
                () -> script.check(name, config.onTab(index), config.tabState()));
        }
    }

    private void hover(Layout layout) {
        config.clickTab(ANVIL);
        config.reveal(TOGGLE);
        script.step("hover a setting name", 4, () -> {
            Input.tooltip = "";
            config.hoverName(TOGGLE);
        });
        script.step("check hover details", 1, () -> {
            if (layout.wide())
                script.check("hovering a setting shows it in the side panel", TOGGLE.equals(config.panelKey()),
                    "panel shows '" + config.panelKey() + "'");
            else
                script.check("hovering a setting shows its tooltip",
                    Input.tooltip.startsWith(ConfigScreenDriver.name(TOGGLE)), "tooltip '" + Input.tooltip + "'");
            script.shot("hover");
        });
    }

    private void pendingDot() {
        script.step("click " + TOGGLE, 4, () -> config.clickEditor(TOGGLE));
        script.step("check pending dot", 1, () -> {
            List<Integer> dotted = config.dottedTabs();
            boolean on = "true".equals(config.value(TOGGLE));
            script.check("an edit puts a dot on its tab and the all tab", on && dotted.equals(List.of(0, ANVIL)),
                TOGGLE + " draft " + config.value(TOGGLE) + " dotted tabs " + dotted);
            script.shot("pending-dot");
        });
    }

    private void resetAndUndo() {
        script.step("click reset on " + TOGGLE, 4, () -> config.clickReset(TOGGLE));
        script.step("check reset", 1, () -> {
            boolean reset = ETConfigSchema.defaultOf(TOGGLE).equals(config.value(TOGGLE));
            boolean clean = !config.model().isPending(TOGGLE) && config.dottedTabs().isEmpty();
            script.check("the reset icon puts the default back", reset && clean,
                TOGGLE + " draft " + config.value(TOGGLE) + " dotted tabs " + config.dottedTabs());
        });
        script.step("press ctrl+z", 4, () -> input.ctrl(GLFW.GLFW_KEY_Z));
        script.step("check ctrl+z", 1, () -> script.check("ctrl+z undoes the reset",
            "true".equals(config.value(TOGGLE)), TOGGLE + " draft " + config.value(TOGGLE)));
        script.step("click undo", 4, () -> input.click(config.button("config.enchanttweaker.undo")));
        script.step("check undo", 1, () -> {
            boolean undone = "false".equals(config.value(TOGGLE)) && !config.model().isDirty();
            script.check("the undo button undoes the first edit", undone && !config.model().canUndo(),
                TOGGLE + " draft " + config.value(TOGGLE) + " changes " + config.model().changes());
        });
    }

    private void presets() {
        script.step("click presets", 4, () -> input.click(config.button("config.enchanttweaker.presets")));
        script.step("check presets", 1, () -> {
            script.check("the presets button opens the presets",
                client.currentScreen.getTitle().getString().equals(ConfigScreenDriver.text("presets.title")),
                "screen " + ConfigScreenDriver.describe(client.currentScreen));
            script.shot("presets");
            input.click(config.button("config.enchanttweaker.bulk.confirm"));
        });
        script.step("check applied preset", 4,
            () -> script.check("applying a preset changes the draft",
                client.currentScreen == config.opened() && config.model().isDirty(),
                "changes " + config.model().changes()));
    }

    private void resetAll() {
        script.step("click reset all", 4, () -> input.click(config.button("config.enchanttweaker.reset_all")));
        script.step("check reset all", 1, () -> {
            script.check("reset all asks first",
                client.currentScreen.getTitle().getString().equals(ConfigScreenDriver.text("reset_all.title")),
                "screen " + ConfigScreenDriver.describe(client.currentScreen));
            script.shot("reset-all");
            input.click(config.button("config.enchanttweaker.bulk.confirm"));
        });
        script.step("check everything reset", 4,
            () -> script.check("reset all puts every default back",
                client.currentScreen == config.opened() && !config.model().isDirty(),
                "changes " + config.model().changes()));
    }

    private void slider() {
        config.turnOn("sturdy_anvils");
        config.reveal(SLIDER);
        script.step("press on the slider", 1, () -> {
            sliderValues.clear();
            input.move(config.editorX(SLIDER) + 2, config.rowTop(SLIDER) + 10);
            input.press();
        });
        for (int i = 1; i <= 10; i++) {
            double part = i / 10.0;
            script.step("drag the slider", 4, () -> {
                sliderValues.add(config.value(SLIDER));
                int width = config.widget(SLIDER, 0).getWidth();
                input.move(config.editorX(SLIDER) + 2 + (width - 4) * part, config.rowTop(SLIDER) + 10);
            });
        }
        script.step("release the slider", 4, () -> {
            sliderValues.add(config.value(SLIDER));
            input.release();
        });
        script.step("check slider", 1, () -> {
            List<Double> values = sliderValues.stream().map(Double::parseDouble).toList();
            boolean rising = IntStream.range(1, values.size()).allMatch(i -> values.get(i) >= values.get(i - 1));
            boolean spread = values.stream().distinct().count() >= 8 && values.getLast() == 1;
            boolean kept = Double.parseDouble(config.value(SLIDER)) == values.getLast();
            script.check("dragging the slider follows the mouse to the end", rising && spread && kept,
                "values " + sliderValues + " after release " + config.value(SLIDER));
            script.shot("slider");
        });
    }

    private void textBox(Layout layout) {
        Layout other = layout.other();
        config.turnOn("not_too_expensive");
        config.reveal(TEXT);
        script.step("click the text box", 2,
            () -> input.click(config.editorX(TEXT) + config.widget(TEXT, 0).getWidth() - 6, config.rowTop(TEXT) + 10));
        script.step("type invalid text", 2, () -> {
            input.ctrl(GLFW.GLFW_KEY_A);
            input.type("12x");
        });
        script.step("check invalid text", 1, () -> {
            boolean shown = "12x".equals(config.textField(TEXT).getText()) && config.red(TEXT);
            script.check("invalid text turns red and keeps the last valid draft",
                shown && "12".equals(config.value(TEXT)), config.fieldState(TEXT));
            script.shot("text-invalid");
            input.key(GLFW.GLFW_KEY_BACKSPACE);
        });
        script.step("check valid text", 1, () -> {
            boolean shown = "12".equals(config.textField(TEXT).getText()) && !config.red(TEXT);
            script.check("valid text sets the draft", shown && "12".equals(config.value(TEXT)),
                config.fieldState(TEXT));
            input.type("345x");
        });
        script.step("resize to " + other.name(), 20, () -> other.apply(client));
        script.step("check text after resize", 1, () -> {
            input.move(1, 1);
            script.check("typed text survives a resize to " + other.name(),
                typedTextKept() && config.wide() == other.wide(), config.fieldState(TEXT) + " " + config.window());
            script.shot("resized");
        });
        script.step("resize back to " + layout.name(), 20, () -> layout.apply(client));
        script.step("check text after resizing back", 1, () -> {
            input.move(1, 1);
            script.check("typed text survives a resize back to " + layout.name(),
                typedTextKept() && config.wide() == layout.wide(), config.fieldState(TEXT) + " " + config.window());
        });
    }

    private boolean typedTextKept() {
        boolean shown = "12345x".equals(config.textField(TEXT).getText()) && config.red(TEXT);
        return shown && "12345".equals(config.value(TEXT)) && config.textField(TEXT).isFocused();
    }

    private void escape() {
        script.step("press escape", 4, () -> {
            draft = Map.copyOf(config.model().changes());
            input.key(GLFW.GLFW_KEY_ESCAPE);
        });
        script.step("check discard question", 2, () -> {
            script.check("escape with unsaved changes asks first", client.currentScreen instanceof ConfirmScreen,
                "screen " + ConfigScreenDriver.describe(client.currentScreen));
            script.shot("discard-question");
            input.click(config.button("config.enchanttweaker.discard.cancel"));
        });
        script.step("check keep editing", 1, () -> {
            boolean back = client.currentScreen == config.opened() && config.model().changes().equals(draft);
            script.check("keep editing goes back with the draft", back, "changes " + config.model().changes());
        });
    }

    private void discard() {
        script.step("press escape to leave", 4, () -> input.key(GLFW.GLFW_KEY_ESCAPE));
        script.step("click discard", 4, () -> input.click(config.button("config.enchanttweaker.discard.confirm")));
        script.step("check discard", 1, () -> {
            String saved = ETConfig.savedValues().get(TEXT);
            boolean kept = ETConfigSchema.defaultOf(TEXT).equals(saved);
            script.check("discard closes without saving", client.currentScreen == null && kept,
                "screen " + ConfigScreenDriver.describe(client.currentScreen) + " saved " + TEXT + " " + saved);
        });
    }

    private void save() {
        script.step("click save", 4, () -> {
            draft = Map.copyOf(config.model().changes());
            input.click(config.button("config.enchanttweaker.save_done"));
        });
        script.step("check save", 1, () -> {
            boolean written = !draft.isEmpty() && draft.entrySet().stream()
                .allMatch(change -> ConfigScreenDriver.fileHas(change.getKey(), change.getValue()));
            List<String> file = draft.keySet().stream().map(key -> key + "=" + ConfigScreenDriver.fileValue(key))
                .toList();
            script.check("save closes and writes the config file", client.currentScreen == null && written,
                "draft " + draft + " file " + file);
        });
    }
}
