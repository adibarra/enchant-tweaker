package com.adibarra.clienttest;

import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.stream.IntStream;

import com.mojang.blaze3d.platform.Window;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSelectionList;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.TabButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

import com.adibarra.clienttest.mixin.EditBoxAccessor;
import com.adibarra.clienttest.mixin.SelectionListInvoker;
import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.client.ETConfigScreen;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel;

/**
 * opens and reads the enchant tweaker config screen, looking at its private
 * state by reflection but changing it only through real input
 */
final class ConfigScreenDriver {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("enchant-tweaker.properties");
    private static final int RED = 0xFFFF5555;

    private final Minecraft client;
    private final Script script;
    private final Input input;
    private ETConfigScreen opened;

    /** drive config screens on the client with the given input */
    ConfigScreenDriver(Minecraft client, Script script, Input input) {
        this.client = client;
        this.script = script;
        this.input = input;
    }

    /** number of tabs, all plus one per category */
    static int tabCount() {
        return ETConfigSchema.categories().size() + 1;
    }

    /** the category a tab shows, empty for the all tab */
    static String category(int tab) {
        return tab == 0 ? "" : ETConfigSchema.categories().get(tab - 1);
    }

    /** the tab that shows a category */
    static int tabIndex(String category) {
        return ETConfigSchema.categories().indexOf(category) + 1;
    }

    /** the category a setting is in */
    static String categoryOf(String key) {
        return ETConfigSchema.option(key).category();
    }

    /** a setting's name in the current language */
    static String name(String key) {
        return ETConfigSchema.option(key).name().resolve(Language.getInstance()::getOrDefault);
    }

    /** the english text of one of the mod's screen labels */
    static String text(String key) {
        return Component.translatable("config.enchanttweaker." + key).getString();
    }

    /** a value in the saved config file, or null when the key is missing */
    static String fileValue(String key) {
        Properties properties = new Properties();
        try (Reader reader = Files.newBufferedReader(FILE)) {
            properties.load(reader);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return properties.getProperty(key);
    }

    /** whether the saved config file holds a value equal to the expected one */
    static boolean fileHas(String key, String expected) {
        String value = fileValue(key);
        return value != null
            && ETConfigSchema.normalizeValue(key, value).equals(ETConfigSchema.normalizeValue(key, expected));
    }

    /** queue opening a fresh config screen over the game */
    void open() {
        script.step("open config screen", 10, () -> {
            opened = new ETConfigScreen(null);
            client.setScreen(opened);
        });
    }

    /** the config screen opened last */
    ETConfigScreen opened() {
        return opened;
    }

    /** the open config screen */
    ETConfigScreen screen() {
        return (ETConfigScreen) client.screen;
    }

    /** the draft behind the open config screen */
    ETConfigScreenModel model() {
        return (ETConfigScreenModel) read(screen(), "model");
    }

    /** a setting's draft value */
    String value(String key) {
        return model().value(key);
    }

    /** whether the open screen shows the side panel */
    boolean wide() {
        return read(screen(), "panel") != null;
    }

    /** the setting shown in the side panel */
    String panelKey() {
        return (String) read(screen(), "panelKey");
    }

    /** the settings list */
    AbstractSelectionList<?> list() {
        return (AbstractSelectionList<?>) read(screen(), "settings");
    }

    /** the tab buttons, all first and then one per category */
    List<TabButton> tabs() {
        TabNavigationBar navigation = (TabNavigationBar) read(screen(), "tabs");
        return navigation.children().stream().map(TabButton.class::cast).toList();
    }

    /** whether exactly one tab is selected and the list shows its settings */
    boolean onTab(int tab) {
        String category = category(tab);
        List<TabButton> tabs = tabs();
        List<String> keys = rowKeys();
        boolean current = IntStream.range(0, tabs.size()).allMatch(i -> tabs.get(i).isSelected() == (i == tab));
        boolean listed = !keys.isEmpty() && keys.stream().allMatch(key -> inCategory(key, category));
        return current && listed && model().currentCategory().equals(category);
    }

    private static boolean inCategory(String key, String category) {
        return category.isEmpty() || ETConfigSchema.categoryOf(key).equals(category);
    }

    /** the selected category, selected tabs and number of rows */
    String tabState() {
        List<TabButton> tabs = tabs();
        List<Integer> selected = IntStream.range(0, tabs.size()).filter(i -> tabs.get(i).isSelected()).boxed().toList();
        return "category '" + model().currentCategory() + "' selected tabs " + selected + " rows " + rowKeys().size();
    }

    /** the tabs whose label ends with the unsaved changes dot */
    List<Integer> dottedTabs() {
        List<TabButton> tabs = tabs();
        return IntStream.range(0, tabs.size()).filter(i -> tabs.get(i).getMessage().getString().endsWith("•")).boxed()
            .toList();
    }

    /** the setting keys of the listed rows, top to bottom */
    List<String> rowKeys() {
        return list().children().stream().map(row -> (String) read(row, "key")).toList();
    }

    /** a row's editor in slot 0 or its reset button in slot 1 */
    @SuppressWarnings("unchecked")
    AbstractWidget widget(String key, int slot) {
        Object row = list().children().get(rowKeys().indexOf(key));
        return ((List<AbstractWidget>) read(row, "widgets")).get(slot);
    }

    /** a row's top edge, worked out the same way the list draws it */
    int rowTop(String key) {
        return ((SelectionListInvoker) list()).clienttest$rowTop(rowKeys().indexOf(key));
    }

    /** a row's editor left edge, worked out the same way the row draws it */
    int editorX(String key) {
        AbstractSelectionList<?> list = list();
        return list.getRowLeft() + list.getRowWidth() - 24 - widget(key, 0).getWidth();
    }

    /** a row's text field */
    EditBox textField(String key) {
        return (EditBox) widget(key, 0);
    }

    /** whether a row's text field shows its text in red */
    boolean red(String key) {
        return ((EditBoxAccessor) textField(key)).clienttest$editableColor() == RED;
    }

    /** a row's text field contents, colour, focus and draft value */
    String fieldState(String key) {
        EditBox field = textField(key);
        return "text '" + field.getValue() + "' red " + red(key) + " focused " + field.isFocused() + " draft "
            + value(key);
    }

    /** the button on the open screen labelled by a translation key */
    Button button(String translationKey) {
        for (GuiEventListener element : client.screen.children()) {
            if (element instanceof Button button && translationKey.equals(translationKey(button)))
                return button;
        }
        throw new IllegalStateException("no " + translationKey + " button on " + describe(client.screen));
    }

    private static String translationKey(Button button) {
        return button.getMessage().getContents() instanceof TranslatableContents text ? text.getKey() : "";
    }

    /** the window and scaled screen size */
    String window() {
        Window window = client.getWindow();
        return "window " + window.getScreenWidth() + "x" + window.getScreenHeight() + " scaled "
            + window.getGuiScaledWidth() + "x" + window.getGuiScaledHeight();
    }

    /** widgets that leave the screen or overlap another widget */
    List<String> layoutProblems() {
        Screen screen = screen();
        List<AbstractWidget> widgets = screen.children().stream().filter(AbstractWidget.class::isInstance)
            .map(AbstractWidget.class::cast).filter(widget -> widget.visible).toList();
        List<String> problems = new ArrayList<>();
        for (int i = 0; i < widgets.size(); i++) {
            AbstractWidget a = widgets.get(i);
            if (a.getX() < 0 || a.getY() < 0 || a.getRight() > screen.width || a.getBottom() > screen.height)
                problems.add(describe(a) + " is off screen");
            for (AbstractWidget b : widgets.subList(i + 1, widgets.size())) {
                if (a.getX() < b.getRight() && b.getX() < a.getRight() && a.getY() < b.getBottom()
                    && b.getY() < a.getBottom())
                    problems.add(describe(a) + " overlaps " + describe(b));
            }
        }
        return problems;
    }

    /** a short name for a screen or widget in result lines */
    static String describe(Object element) {
        if (element == null)
            return "nothing";
        String name = element.getClass().getSimpleName();
        if (element instanceof AbstractWidget widget)
            return name + " '" + widget.getMessage().getString() + "' at " + widget.getX() + "," + widget.getY();
        return name;
    }

    /** queue a click on a tab button */
    void clickTab(int tab) {
        script.step("click tab " + tab, 3, () -> input.click(tabs().get(tab)));
    }

    /** queue scrolling a row into view */
    void reveal(String key) {
        script.until("show " + key, 3, () -> {
            if (shown(key))
                return true;
            scrollToward(key);
            return false;
        });
    }

    /** queue turning a switch on by clicking it, scrolling to it first */
    void turnOn(String key) {
        script.until("turn on " + key, 4, () -> {
            if (Boolean.parseBoolean(value(key)))
                return true;
            if (shown(key))
                clickEditor(key);
            else
                scrollToward(key);
            return false;
        });
    }

    /** click the middle of a row's editor */
    void clickEditor(String key) {
        input.click(editorX(key) + widget(key, 0).getWidth() / 2.0, rowTop(key) + 10);
    }

    /** click a row's reset button */
    void clickReset(String key) {
        AbstractSelectionList<?> list = list();
        input.click(list.getRowLeft() + list.getRowWidth() - 10, rowTop(key) + 10);
    }

    /** rest the mouse on a row's name */
    void hoverName(String key) {
        input.move(list().getRowLeft() + 20, rowTop(key) + 10);
    }

    private boolean shown(String key) {
        if (!rowKeys().contains(key))
            throw new IllegalStateException(key + " is not listed");
        AbstractSelectionList<?> list = list();
        int top = rowTop(key);
        return top >= list.getY() && top + 20 <= list.getBottom();
    }

    private void scrollToward(String key) {
        AbstractSelectionList<?> list = list();
        double amount = rowTop(key) < list.getY() ? 1 : -1;
        input.scroll(list.getX() + list.getWidth() / 2.0, list.getY() + list.getHeight() / 2.0, amount);
    }

    static Object read(Object target, String name) {
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (field.getName().equals(name))
                    return get(field, target);
            }
        }
        throw new IllegalArgumentException("no field " + name + " on " + target.getClass().getSimpleName());
    }

    private static Object get(Field field, Object target) {
        try {
            field.setAccessible(true);
            return field.get(target);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }
}
