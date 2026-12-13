package com.adibarra.enchanttweaker.client;

import static com.adibarra.enchanttweaker.client.ETConfigText.categoryName;
import static com.adibarra.enchanttweaker.client.ETConfigText.uiText;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tab.Tab;
import net.minecraft.client.gui.tab.TabManager;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.CyclingButtonWidget;
import net.minecraft.client.gui.widget.ElementListWidget;
import net.minecraft.client.gui.widget.TabButtonWidget;
import net.minecraft.client.gui.widget.TabNavigationWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.screen.ScreenTexts;
import net.minecraft.server.MinecraftServer;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel.Filter;

/**
 * main config screen with category tabs, search, a filter, the settings list, a
 * description panel when there is room and bulk actions
 */
@Environment(EnvType.CLIENT)
public final class ETConfigScreen extends Screen {
    private static final int ROW_HEIGHT = 24;
    private static final int TOP = 52;

    final ETConfigScreenModel model;
    private final Screen parent;
    private final Text emptyLabel = uiText("search.empty");
    private final List<Text> panelHint = List.of(uiText("details.empty").formatted(Formatting.GRAY));
    private TabNavigationWidget tabs;
    private SettingsList settings;
    private ETConfigTextList panel;
    private TextFieldWidget search;
    private CyclingButtonWidget<Filter> filter;
    private ButtonWidget resetCategory;
    private ButtonWidget resetAll;
    private ButtonWidget undo;
    private ButtonWidget save;
    private CyclingButtonWidget<Boolean> scope;
    private boolean saveFailed;
    private boolean scopeFailed;
    private boolean refreshPending;
    private int editorWidth;
    private long revision;
    private List<String> words = List.of();
    private String panelKey = "";
    private List<Text> panelDetails;
    private String statusLabel;
    private Text statusText;
    private int statusColor;

    /**
     * focus and scroll positions that survive rebuilding the widgets, child -1
     * meaning nothing focused
     */
    private record View(int child, String row, int slot, double scroll) {
    }

    /** a category tab without widgets of its own, empty meaning all categories */
    private record CategoryTab(String category) implements Tab {
        /** short tab label */
        @Override
        public Text getTitle() {
            return uiText((category.isEmpty() ? "category.all" : "category." + category) + ".tab");
        }

        /** the settings list is shared by every tab */
        @Override
        public void forEachChild(Consumer<ClickableWidget> consumer) {
        }

        /** nothing to lay out */
        @Override
        public void refreshGrid(ScreenRect tabArea) {
        }
    }

    /**
     * create the screen from the current saved and effective config
     *
     * @param parent
     *            the screen to return to when closed
     */
    public ETConfigScreen(Screen parent) {
        super(uiText("title"));
        this.parent = parent;
        revision = ETConfig.revision();
        model = new ETConfigScreenModel(ETConfig.savedValues(), ETConfig.effectiveValues(),
            ETConfig.connectionState() != ETConfig.ConnectionState.LOCAL);
    }

    /**
     * reload the model when the config or connection changed since the last reload
     *
     * @return true when the model was reloaded
     */
    boolean sync() {
        if (revision == ETConfig.revision())
            return false;
        revision = ETConfig.revision();
        model.refresh(ETConfig.savedValues(), ETConfig.effectiveValues());
        return true;
    }

    /** build all widgets from the model */
    @Override
    protected void init() {
        sync();
        boolean wide = width - 16 >= 460;
        int contentWidth = wide ? Math.min(760, width - 16) : boundedContentWidth(width);
        int left = (width - contentWidth) / 2;
        int listWidth = wide ? contentWidth * 3 / 5 : contentWidth;
        int listHeight = Math.max(ROW_HEIGHT, height - TOP - 72);
        int buttonWidth = (contentWidth - 12) / 4;
        int step = buttonWidth + 4;

        List<CategoryTab> categoryTabs = Stream.concat(Stream.of(""), ETConfigSchema.categories().stream())
            .map(CategoryTab::new).toList();
        TabManager tabManager = new TabManager(widget -> {
        }, widget -> {
        }) {
            @Override
            public void setCurrentTab(Tab tab, boolean clickSound) {
                super.setCurrentTab(tab, clickSound);
                String category = ((CategoryTab) tab).category();
                if (!category.equals(model.currentCategory())) {
                    model.selectCategory(category);
                    refreshRows(true);
                }
            }
        };
        tabs = addDrawableChild(
            TabNavigationWidget.builder(tabManager, width).tabs(categoryTabs.toArray(Tab[]::new)).build());

        int searchWidth = contentWidth * 3 / 5 - 4;
        search = addDrawableChild(
            new TextFieldWidget(textRenderer, left, 28, searchWidth, 20, uiText("search.narration")));
        search.setMaxLength(100);
        search.setText(model.searchQuery());
        search.setChangedListener(query -> {
            model.setSearchQuery(query);
            refreshRows(true);
        });
        filter = addDrawableChild(CyclingButtonWidget
            .<Filter>builder(value -> uiText("filter.count", uiText("filter." + id(value)),
                model.count(model.currentCategory(), value)))
            .values(Filter.values()).initially(model.filter()).omitKeyText()
            .tooltip(value -> Tooltip.of(uiText("filter.hint." + id(value)))).build(left + searchWidth + 4, 28,
                contentWidth - searchWidth - 4, 20, uiText("filter"), (button, value) -> {
                    model.setFilter(value);
                    refreshRows(true);
                }));

        settings = addDrawableChild(new SettingsList(left, TOP, listWidth, listHeight));
        editorWidth = Math.clamp(settings.getRowWidth() * 2 / 5, 60, 160);
        panel = null;
        panelKey = "";
        panelDetails = null;
        if (wide)
            panel = addDrawableChild(
                new ETConfigTextList(client, left + listWidth + 4, TOP, contentWidth - listWidth - 4, listHeight));

        int y = height - 54;
        ButtonWidget presets = button("presets", left, y, buttonWidth,
            () -> client.setScreen(new ETConfigPresetScreen(this)));
        presets.setTooltip(Tooltip.of(uiText("presets.hint")));
        presets.active = !model.remote();
        resetCategory = button("reset_category", left + step, y, buttonWidth,
            () -> confirmReset(uiText("reset_category.title", categoryName(model.currentCategory())),
                model.currentCategory()));
        resetAll = button("reset_all", left + 2 * step, y, buttonWidth,
            () -> confirmReset(uiText("reset_all.title"), ""));
        undo = button("undo", left + 3 * step, y, buttonWidth, () -> {
            model.undo();
            refreshPending = true;
        });
        undo.setTooltip(Tooltip.of(uiText("undo.hint")));
        boolean scoped = !model.remote() && client.getServer() != null;
        int bottomWidth = scoped ? (contentWidth - 8) / 3 : (contentWidth - 4) / 2;
        int x = left;
        scope = null;
        if (scoped) {
            scope = addDrawableChild(
                CyclingButtonWidget.<Boolean>builder(world -> uiText(world ? "scope.world" : "scope.global"))
                    .values(false, true).initially(ETConfig.worldSettings()).omitKeyText()
                    .build(left, height - 28, bottomWidth, 20, uiText("scope"), (button, world) -> switchScope(world)));
            x += bottomWidth + 4;
        }
        button("cancel", x, height - 28, bottomWidth, this::close);
        save = button("save_done", x + bottomWidth + 4, height - 28, bottomWidth, this::save);
        save.setTooltip(Tooltip.of(uiText("save.hint")));
        refreshRows(true);
        tabs.selectTab(categoryTabs.indexOf(new CategoryTab(model.currentCategory())), false);
        tabs.init();
    }

    /**
     * switch between the settings for all worlds and this world's own file, asking
     * first because going back to all worlds deletes this world's file
     */
    private void switchScope(boolean world) {
        MinecraftServer server = client.getServer();
        if (world) {
            scopeFailed = !ETConfig.createWorldSettings(server);
            clearAndInit();
            return;
        }
        client.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed)
                scopeFailed = !ETConfig.removeWorldSettings(server);
            client.setScreen(this);
        }, uiText("scope.remove.title"), uiText("scope.remove.message"), uiText("scope.remove.confirm"),
            ScreenTexts.CANCEL));
    }

    /** screen width minus margins, clamped between 80 and 520 */
    static int boundedContentWidth(int screenWidth) {
        return Math.max(80, Math.min(520, screenWidth - 16));
    }

    /** lowercase filter id used in translation keys */
    private static String id(Filter filter) {
        return filter.name().toLowerCase(Locale.ROOT);
    }

    /** add a button labelled by a translation key */
    private ButtonWidget button(String key, int x, int y, int width, Runnable action) {
        return addDrawableChild(
            ButtonWidget.builder(uiText(key), pressed -> action.run()).dimensions(x, y, width, 20).build());
    }

    /** open a preview of resetting a category, or every category when empty */
    private void confirmReset(Text title, String category) {
        client.setScreen(new ETConfigPatchScreen(this, title, model.resetPatch(category)));
    }

    /** width of the value editor in each row */
    int editorWidth() {
        return editorWidth;
    }

    /** whether the description panel replaces row tooltips */
    boolean hasPanel() {
        return panel != null;
    }

    /** lowercase search words, empty when there is no search */
    List<String> searchWords() {
        return words;
    }

    /** rebuild the rows on the next tick, keeping scroll and focus */
    void requestRefresh() {
        refreshPending = true;
    }

    /** refresh the filter, bulk buttons and status line after an in-place edit */
    void controlsChanged() {
        updateControls();
    }

    /** whether saving a key's draft only takes effect after a restart */
    boolean restartRequired(String key) {
        return !ETConfig.worldSettings() && model.isRestartRequired(key, ETConfig.startupEnabled());
    }

    /**
     * whether every parent feature switch above a key is on in the displayed values
     */
    boolean parentsOn(String key) {
        String parent = ETConfigSchema.option(key).parentKey();
        return parent == null || parent.equals("mod_enabled")
            || Boolean.parseBoolean(model.displayedValue(parent)) && parentsOn(parent);
    }

    /** refresh button labels and states and the status line */
    private void updateControls() {
        String category = model.currentCategory();
        filter.setValue(model.filter());
        for (Element child : tabs.children()) {
            if (child instanceof TabButtonWidget button && button.getTab() instanceof CategoryTab tab) {
                MutableText label = tab.getTitle().copy();
                if (model.count(tab.category(), Filter.PENDING) > 0)
                    label.append(Text.literal(" •").formatted(Formatting.YELLOW));
                button.setMessage(label);
            }
        }
        resetCategory.active = !category.isEmpty() && !model.previewPatch(model.resetPatch(category)).isEmpty();
        resetAll.active = !model.previewPatch(model.resetPatch("")).isEmpty();
        undo.active = model.canUndo();
        save.setMessage(uiText(saveFailed ? "save_retry" : "save_done"));
        if (scope != null) {
            scope.active = !model.isDirty();
            scope.setTooltip(Tooltip.of(uiText(scope.active ? "scope.hint" : "scope.locked")));
        }
        int pending = model.count("", Filter.PENDING);
        if (saveFailed) {
            statusText = uiText("save_failed");
            statusColor = 0xFF5555;
        } else if (scopeFailed) {
            statusText = uiText("scope.switch_failed");
            statusColor = 0xFF5555;
        } else if (restartRequired("mod_enabled")) {
            statusText = uiText("restart");
            statusColor = 0xFFAAFF;
        } else if (model.remote()) {
            statusText = uiText(switch (ETConfig.connectionState()) {
                case WAITING -> "connection.waiting";
                case UNSUPPORTED -> "connection.unsupported";
                case LOCAL, SYNCED -> "read_only";
            });
            statusColor = 0xFFFF55;
        } else if (ETConfig.worldFailed()) {
            statusText = uiText("scope.failed");
            statusColor = 0xFF5555;
        } else if (pending > 0) {
            statusText = pending == 1 ? uiText("pending.one") : uiText("pending", pending);
            statusColor = 0xFFFF55;
        } else {
            statusText = uiText(ETConfig.worldSettings() ? "scope.world.status" : "scope.global.status");
            statusColor = 0xAAAAAA;
        }
        statusLabel = textRenderer.trimToWidth(statusText.getString(), width - 16);
    }

    /**
     * rebuild the setting rows, either from the top or keeping scroll and focus.
     * sub-settings stay hidden under a visible feature switch that is off
     */
    private void refreshRows(boolean fromTop) {
        View view = view();
        String query = model.searchQuery().trim().toLowerCase(Locale.ROOT);
        words = query.isEmpty() ? List.of() : Arrays.asList(query.split("\\s+"));
        List<String> keys = model.visibleKeys();
        Set<String> listed = Set.copyOf(keys);
        List<ETConfigSettingRow> rows = keys.stream().filter(key -> {
            String parent = ETConfigSchema.option(key).parentKey();
            return parent == null || !listed.contains(parent) || parentsOn(key);
        }).map(key -> new ETConfigSettingRow(this, key)).toList();
        for (int i = 1; i < rows.size(); i++) {
            ETConfigSettingRow row = rows.get(i);
            ETConfigSettingRow previous = rows.get(i - 1);
            row.linked = row.child
                && (previous.key.equals(row.parent) || previous.linked && previous.parent.equals(row.parent));
            previous.last = previous.linked && !(row.linked && row.parent.equals(previous.parent));
        }
        if (!rows.isEmpty())
            rows.getLast().last = true;
        settings.setRows(rows);
        updateControls();
        if (fromTop)
            settings.setScrollAmount(0);
        else
            restore(view);
    }

    /** capture the current focus and scroll positions */
    private View view() {
        Element focused = getFocused();
        ETConfigSettingRow row = focused == settings ? settings.getFocused() : null;
        return new View(children().indexOf(focused), row == null ? "" : row.key,
            row == null ? 0 : Math.max(0, row.widgets.indexOf(row.getFocused())), settings.getScrollAmount());
    }

    /**
     * scroll back and focus the remembered widget, using the row's first widget or
     * the search field when the remembered one is gone or disabled
     */
    private void restore(View view) {
        settings.setScrollAmount(view.scroll());
        if (view.child() < 0)
            return;
        Element target = children().get(view.child());
        if (target == settings) {
            for (ETConfigSettingRow row : settings.children()) {
                if (row.key.equals(view.row())) {
                    ClickableWidget widget = row.widgets.get(view.slot());
                    setFocused(settings);
                    settings.setFocused(row);
                    row.setFocused(widget.active ? widget : row.widgets.getFirst());
                    return;
                }
            }
            target = search;
        } else if (target instanceof ButtonWidget button && !button.active) {
            target = search;
        }
        setInitialFocus(target);
    }

    /** keep focus and scroll when returning from a child screen or resizing */
    @Override
    protected void clearAndInit() {
        View view = view();
        super.clearAndInit();
        restore(view);
    }

    /** start in the search field */
    @Override
    protected void setInitialFocus() {
        setInitialFocus(search);
    }

    /**
     * ctrl+tab and ctrl+number switch categories, ctrl+f searches, ctrl+s saves and
     * ctrl+z undoes the last edit
     */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (hasControlDown() && !hasShiftDown() && !hasAltDown()) {
            switch (keyCode) {
                case GLFW.GLFW_KEY_F -> {
                    setFocused(search);
                    return true;
                }
                case GLFW.GLFW_KEY_S -> {
                    save();
                    return true;
                }
                case GLFW.GLFW_KEY_Z -> {
                    if (model.undo())
                        refreshPending = true;
                    return true;
                }
                default -> {
                }
            }
        }
        return tabs.trySwitchTabsWithKey(keyCode) || super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** reload on config or connection changes and apply queued row refreshes */
    @Override
    public void tick() {
        if (sync() || refreshPending) {
            refreshPending = false;
            refreshRows(false);
        }
    }

    /** save and close, or keep the draft and show a retry state on failure */
    private void save() {
        if (model.save(updates -> ETConfig.apply(updates, client.getServer()))) {
            client.setScreen(parent);
            return;
        }
        saveFailed = true;
        updateControls();
        narrateScreenIfNarrationEnabled(true);
    }

    /** close directly when clean, otherwise ask before discarding the draft */
    @Override
    public void close() {
        if (!model.isDirty()) {
            client.setScreen(parent);
            return;
        }
        client.setScreen(new ConfirmScreen(discard -> client.setScreen(discard ? parent : this),
            uiText("discard.title"), uiText("discard.message"), uiText("discard.confirm"), uiText("discard.cancel")));
    }

    /**
     * draw the search hint, empty list message and status line, then update the
     * panel
     */
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        if (search.getText().isEmpty()) {
            context.drawTextWithShadow(textRenderer,
                textRenderer.trimToWidth(uiText("search.placeholder").getString(), search.getInnerWidth() - 6),
                search.getX() + (search.isFocused() ? 6 + textRenderer.getWidth("_") : 4), search.getY() + 6, 0x707070);
        }
        if (settings.children().isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer, emptyLabel, settings.getX() + settings.getWidth() / 2,
                settings.getY() + 10, 0xFFFFFF);
        }
        context.drawCenteredTextWithShadow(textRenderer, statusLabel, width / 2, height - 66, statusColor);
        if (panel != null)
            updatePanel();
    }

    /**
     * show the hovered row in the panel, else the focused row, else the last one
     * shown, and a hint when there is none
     */
    private void updatePanel() {
        ETConfigSettingRow row = settings.hovered();
        if (row == null)
            row = settings.getFocused();
        if (row == null)
            row = settings.children().stream().filter(candidate -> candidate.key.equals(panelKey)).findFirst()
                .orElse(null);
        List<Text> details = row == null ? panelHint : row.details();
        if (details == panelDetails)
            return;
        String key = row == null ? "" : row.key;
        boolean moved = !key.equals(panelKey);
        panelKey = key;
        panelDetails = details;
        panel.setParagraphs(details);
        if (moved)
            panel.setScrollAmount(0);
    }

    /** title followed by the status text */
    @Override
    public Text getNarratedTitle() {
        return statusText.getString().isEmpty() ? title : title.copy().append(". ").append(statusText);
    }

    /** scrollable list of setting rows with a scrollbar along the right edge */
    private final class SettingsList extends ElementListWidget<ETConfigSettingRow> {
        /** create an empty list */
        SettingsList(int x, int y, int width, int height) {
            super(ETConfigScreen.this.client, width, height, y, ROW_HEIGHT);
            setX(x);
        }

        /** replace all rows, dropping focus from the old ones */
        void setRows(List<ETConfigSettingRow> rows) {
            setFocused((Element) null);
            replaceEntries(rows);
        }

        /** row under the mouse, or null */
        ETConfigSettingRow hovered() {
            return getHoveredEntry();
        }

        /** list width minus room for the scrollbar */
        @Override
        public int getRowWidth() {
            return Math.max(30, getWidth() - 16);
        }

        /** small inset from the left edge */
        @Override
        public int getRowLeft() {
            return getX() + 4;
        }

        /** scrollbar along the right edge */
        @Override
        protected int getScrollbarX() {
            return getRight() - 6;
        }
    }
}
