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

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.EntryListWidget;
import net.minecraft.client.gui.widget.TabButtonWidget;
import net.minecraft.client.gui.widget.TabNavigationWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.Window;
import net.minecraft.text.Text;
import net.minecraft.text.TranslatableTextContent;
import net.minecraft.util.Language;

import com.adibarra.clienttest.mixin.EntryListWidgetInvoker;
import com.adibarra.clienttest.mixin.TextFieldWidgetAccessor;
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

    private final MinecraftClient client;
    private final Script script;
    private final Input input;
    private ETConfigScreen opened;

    /** drive config screens on the client with the given input */
    ConfigScreenDriver(MinecraftClient client, Script script, Input input) {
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
        return ETConfigSchema.option(key).name().resolve(Language.getInstance()::get);
    }

    /** the english text of one of the mod's screen labels */
    static String text(String key) {
        return Text.translatable("config.enchanttweaker." + key).getString();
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
        return (ETConfigScreen) client.currentScreen;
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
    EntryListWidget<?> list() {
        return (EntryListWidget<?>) read(screen(), "settings");
    }

    /** the tab buttons, all first and then one per category */
    List<TabButtonWidget> tabs() {
        TabNavigationWidget navigation = (TabNavigationWidget) read(screen(), "tabs");
        return navigation.children().stream().map(TabButtonWidget.class::cast).toList();
    }

    /** whether exactly one tab is selected and the list shows its settings */
    boolean onTab(int tab) {
        String category = category(tab);
        List<TabButtonWidget> tabs = tabs();
        List<String> keys = rowKeys();
        boolean current = IntStream.range(0, tabs.size()).allMatch(i -> tabs.get(i).isCurrentTab() == (i == tab));
        boolean listed = !keys.isEmpty() && keys.stream().allMatch(key -> inCategory(key, category));
        return current && listed && model().currentCategory().equals(category);
    }

    private static boolean inCategory(String key, String category) {
        return category.isEmpty() || ETConfigSchema.categoryOf(key).equals(category);
    }

    /** the selected category, selected tabs and number of rows */
    String tabState() {
        List<TabButtonWidget> tabs = tabs();
        List<Integer> selected = IntStream.range(0, tabs.size()).filter(i -> tabs.get(i).isCurrentTab()).boxed()
            .toList();
        return "category '" + model().currentCategory() + "' selected tabs " + selected + " rows " + rowKeys().size();
    }

    /** the tabs whose label ends with the unsaved changes dot */
    List<Integer> dottedTabs() {
        List<TabButtonWidget> tabs = tabs();
        return IntStream.range(0, tabs.size()).filter(i -> tabs.get(i).getMessage().getString().endsWith("•")).boxed()
            .toList();
    }

    /** the setting keys of the listed rows, top to bottom */
    List<String> rowKeys() {
        return list().children().stream().map(row -> (String) read(row, "key")).toList();
    }

    /** a row's editor in slot 0 or its reset button in slot 1 */
    @SuppressWarnings("unchecked")
    ClickableWidget widget(String key, int slot) {
        Object row = list().children().get(rowKeys().indexOf(key));
        return ((List<ClickableWidget>) read(row, "widgets")).get(slot);
    }

    /** a row's top edge, worked out the same way the list draws it */
    int rowTop(String key) {
        return ((EntryListWidgetInvoker) list()).clienttest$rowTop(rowKeys().indexOf(key));
    }

    /** a row's editor left edge, worked out the same way the row draws it */
    int editorX(String key) {
        EntryListWidget<?> list = list();
        return list.getRowLeft() + list.getRowWidth() - 24 - widget(key, 0).getWidth();
    }

    /** a row's text field */
    TextFieldWidget textField(String key) {
        return (TextFieldWidget) widget(key, 0);
    }

    /** whether a row's text field shows its text in red */
    boolean red(String key) {
        return ((TextFieldWidgetAccessor) textField(key)).clienttest$editableColor() == RED;
    }

    /** a row's text field contents, colour, focus and draft value */
    String fieldState(String key) {
        TextFieldWidget field = textField(key);
        return "text '" + field.getText() + "' red " + red(key) + " focused " + field.isFocused() + " draft "
            + value(key);
    }

    /** the button on the open screen labelled by a translation key */
    ButtonWidget button(String translationKey) {
        for (Element element : client.currentScreen.children()) {
            if (element instanceof ButtonWidget button && translationKey.equals(translationKey(button)))
                return button;
        }
        throw new IllegalStateException("no " + translationKey + " button on " + describe(client.currentScreen));
    }

    private static String translationKey(ButtonWidget button) {
        return button.getMessage().getContent() instanceof TranslatableTextContent text ? text.getKey() : "";
    }

    /** the window and scaled screen size */
    String window() {
        Window window = client.getWindow();
        return "window " + window.getWidth() + "x" + window.getHeight() + " scaled " + window.getScaledWidth() + "x"
            + window.getScaledHeight();
    }

    /** widgets that leave the screen or overlap another widget */
    List<String> layoutProblems() {
        Screen screen = screen();
        List<ClickableWidget> widgets = screen.children().stream().filter(ClickableWidget.class::isInstance)
            .map(ClickableWidget.class::cast).filter(widget -> widget.visible).toList();
        List<String> problems = new ArrayList<>();
        for (int i = 0; i < widgets.size(); i++) {
            ClickableWidget a = widgets.get(i);
            if (a.getX() < 0 || a.getY() < 0 || a.getRight() > screen.width || a.getBottom() > screen.height)
                problems.add(describe(a) + " is off screen");
            for (ClickableWidget b : widgets.subList(i + 1, widgets.size())) {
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
        if (element instanceof ClickableWidget widget)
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
        EntryListWidget<?> list = list();
        input.click(list.getRowLeft() + list.getRowWidth() - 10, rowTop(key) + 10);
    }

    /** rest the mouse on a row's name */
    void hoverName(String key) {
        input.move(list().getRowLeft() + 20, rowTop(key) + 10);
    }

    private boolean shown(String key) {
        if (!rowKeys().contains(key))
            throw new IllegalStateException(key + " is not listed");
        EntryListWidget<?> list = list();
        int top = rowTop(key);
        return top >= list.getY() && top + 20 <= list.getBottom();
    }

    private void scrollToward(String key) {
        EntryListWidget<?> list = list();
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
