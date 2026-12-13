package com.adibarra.enchanttweaker.client;

import static com.adibarra.enchanttweaker.client.ETConfigText.categoryName;
import static com.adibarra.enchanttweaker.client.ETConfigText.optionName;
import static com.adibarra.enchanttweaker.client.ETConfigText.sourceName;
import static com.adibarra.enchanttweaker.client.ETConfigText.uiText;
import static com.adibarra.enchanttweaker.client.ETConfigText.valueText;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.screen.ConfirmScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ElementListWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel.Filter;

/** main config screen with search, filters, categories and bulk actions */
@Environment(EnvType.CLIENT)
public final class ETConfigScreen extends Screen {
    final ETConfigScreenModel model;
    private final Screen parent;
    private final Map<Filter, ButtonWidget> filters = new EnumMap<>(Filter.class);
    private final Text emptyLabel = uiText("search.empty");
    private RowList settings;
    private RowList categories;
    private TextFieldWidget search;
    private ButtonWidget resetCategory;
    private ButtonWidget resetAll;
    private ButtonWidget undo;
    private ButtonWidget save;
    private boolean saveFailed;
    private boolean refreshPending;
    private long revision;
    private String connectionLabel;
    private String countLabel;
    private String statusLabel;
    private Text statusText;
    private int statusColor;

    /**
     * focus and scroll positions that survive rebuilding the widgets, child -1
     * meaning nothing focused
     */
    private record View(int child, String row, int slot, double settingsScroll, double categoryScroll) {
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
            MinecraftClient.getInstance().world != null);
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
        int contentWidth = boundedContentWidth(width);
        int left = (width - contentWidth) / 2;
        int buttonWidth = (contentWidth - 12) / 4;
        int step = buttonWidth + 4;

        search = addDrawableChild(
            new TextFieldWidget(textRenderer, left, 38, contentWidth, 20, uiText("search.narration")));
        search.setMaxLength(100);
        search.setPlaceholder(uiText("search.placeholder"));
        search.setText(model.searchQuery());
        search.setChangedListener(query -> {
            model.setSearchQuery(query);
            refreshRows(true);
        });

        for (Filter filter : Filter.values()) {
            filters.put(filter, addDrawableChild(ButtonWidget.builder(Text.empty(), pressed -> {
                model.setFilter(filter);
                refreshRows(true);
            }).dimensions(left + filter.ordinal() * step, 62, buttonWidth, 20)
                .tooltip(Tooltip.of(uiText("filter.hint." + filter.name().toLowerCase(Locale.ROOT)))).build()));
        }

        int categoryWidth = Math.min(160, Math.max(88, contentWidth / 4));
        int listHeight = Math.max(24, height - 180);
        categories = addDrawableChild(new RowList(left, 98, categoryWidth, listHeight, 24));
        settings = addDrawableChild(
            new RowList(left + categoryWidth + 6, 98, contentWidth - categoryWidth - 6, listHeight, 46));
        categories.setRows(
            Stream.concat(Stream.of(""), ETConfigSchema.categories().stream()).<Row>map(CategoryRow::new).toList());

        int y = height - 58;
        ButtonWidget presets = button("presets", left, y, buttonWidth,
            () -> client.setScreen(new ETConfigPresetScreen(this)));
        presets.setTooltip(Tooltip.of(uiText("presets.hint")));
        presets.active = !model.inWorld();
        resetCategory = button("reset_category", left + step, y, buttonWidth,
            () -> confirmReset(uiText("reset_category.title", categoryName(model.currentCategory())),
                model.currentCategory()));
        resetAll = button("reset_all", left + 2 * step, y, buttonWidth,
            () -> confirmReset(uiText("reset_all.title"), ""));
        undo = button("undo", left + 3 * step, y, buttonWidth, () -> {
            model.undoBulkEdit();
            refreshPending = true;
        });
        undo.setTooltip(Tooltip.of(uiText("undo.hint")));
        int bottomWidth = (contentWidth - 4) / 2;
        button("cancel", left, height - 30, bottomWidth, this::close);
        save = button("save_done", left + bottomWidth + 4, height - 30, bottomWidth, this::save);
        save.setTooltip(Tooltip.of(uiText("save.hint")));
        refreshRows(true);
    }

    /** screen width minus margins, clamped between 80 and 780 */
    static int boundedContentWidth(int screenWidth) {
        return Math.max(80, Math.min(780, screenWidth - 16));
    }

    /** add a button labelled by a translation key */
    private ButtonWidget button(String key, int x, int y, int width, Runnable action) {
        return addDrawableChild(
            ButtonWidget.builder(uiText(key), pressed -> action.run()).dimensions(x, y, width, 20).build());
    }

    /** open a preview of resetting a category, or every category when empty */
    private void confirmReset(Text title, String category) {
        client
            .setScreen(new ETConfigPatchScreen(this, this, title, uiText("reset.message"), model.resetPatch(category)));
    }

    /** refresh button labels and states, header labels and the status line */
    private void updateControls() {
        filters.forEach((filter, button) -> button.setMessage(highlight(
            uiText("filter.count", uiText("filter." + filter.name().toLowerCase(Locale.ROOT)), model.count("", filter)),
            model.filter() == filter)));
        for (Row row : categories.children()) {
            row.buttons.getFirst()
                .setMessage(highlight(uiText("category.count", categoryName(row.id), model.count(row.id, Filter.ALL)),
                    row.id.equals(model.currentCategory())));
        }
        resetCategory.active = !model.currentCategory().isEmpty()
            && !model.previewPatch(model.resetPatch(model.currentCategory())).isEmpty();
        resetAll.active = !model.previewPatch(model.resetPatch("")).isEmpty();
        undo.active = model.canUndo();
        save.setMessage(uiText(saveFailed ? "save_retry" : "save_done"));
        connectionLabel = clipped(connectionText());
        countLabel = clipped(
            uiText("counts", model.visibleKeys().size(), model.count("", Filter.ALL), model.readOnlyCount()));
        if (saveFailed) {
            statusText = uiText("save_failed");
            statusColor = 0xFF5555;
        } else if (model.isRestartRequired("mod_enabled", ETConfig.startupEnabled())) {
            statusText = uiText("restart");
            statusColor = 0xFFAAFF;
        } else if (model.inWorld()) {
            statusText = uiText("read_only");
            statusColor = 0xFFFF55;
        } else {
            statusText = uiText("pending", model.count("", Filter.PENDING));
            statusColor = 0xA0A0A0;
        }
        statusLabel = clipped(statusText);
    }

    /** yellow text marks the selected filter or category */
    private static Text highlight(MutableText text, boolean selected) {
        return selected ? text.formatted(Formatting.YELLOW) : text;
    }

    /** rebuild the setting rows, either from the top or keeping scroll and focus */
    private void refreshRows(boolean fromTop) {
        View view = view();
        settings.setRows(model.visibleKeys().stream().<Row>map(SettingRow::new).toList());
        updateControls();
        if (fromTop)
            settings.setScrollAmount(0);
        else
            restore(view);
    }

    /** capture the current focus and scroll positions */
    private View view() {
        Element focused = getFocused();
        Row row = focused instanceof RowList list ? list.getFocused() : null;
        return new View(children().indexOf(focused), row == null ? "" : row.id,
            row == null ? 0 : Math.max(0, row.buttons.indexOf(row.getFocused())), settings.getScrollAmount(),
            categories.getScrollAmount());
    }

    /**
     * scroll back and focus the remembered widget, using the row's first button or
     * the search field when the remembered one is gone or disabled
     */
    private void restore(View view) {
        settings.setScrollAmount(view.settingsScroll());
        categories.setScrollAmount(view.categoryScroll());
        if (view.child() < 0)
            return;
        Element target = children().get(view.child());
        if (target instanceof RowList list) {
            for (Row row : list.children()) {
                if (row.id.equals(view.row())) {
                    ButtonWidget button = row.buttons.get(view.slot());
                    setFocused(list);
                    list.setFocused(row);
                    row.setFocused(button.active ? button : row.buttons.getFirst());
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
        if (model.save(updates -> ETConfig.apply(updates, null))) {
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

    /** draw header labels, the empty list message and the status line */
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 8, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, connectionLabel, width / 2, 23, 0xA0C8E0);
        context.drawCenteredTextWithShadow(textRenderer, countLabel, width / 2, 86, 0xA0A0A0);
        if (settings.children().isEmpty()) {
            context.drawCenteredTextWithShadow(textRenderer, emptyLabel, settings.getX() + settings.getWidth() / 2,
                settings.getY() + 10, 0xFFFFFF);
        }
        context.drawCenteredTextWithShadow(textRenderer, statusLabel, width / 2, height - 74, statusColor);
    }

    /** plain text trimmed to the content width */
    private String clipped(Text text) {
        return textRenderer.trimToWidth(text.getString(), boundedContentWidth(width));
    }

    /** title followed by the connection and status text */
    @Override
    public Text getNarratedTitle() {
        return title.copy().append(". ").append(connectionText()).append(". ").append(statusText);
    }

    /** connection source and startup master switch state */
    private static Text connectionText() {
        Text source = uiText(switch (ETConfig.connectionState()) {
            case LOCAL -> "connection.local";
            case WAITING -> "connection.waiting";
            case SYNCED -> "connection.synced";
            case UNSUPPORTED -> "connection.unsupported";
        });
        return uiText("connection.master", source,
            valueText("mod_enabled", Boolean.toString(ETConfig.startupEnabled())));
    }

    /** scrollable list of rows with a scrollbar along the right edge */
    private final class RowList extends ElementListWidget<Row> {
        /** create an empty list */
        RowList(int x, int y, int width, int height, int rowHeight) {
            super(ETConfigScreen.this.client, width, height, y, rowHeight);
            setX(x);
        }

        /** replace all rows, dropping focus from the old ones */
        void setRows(List<Row> rows) {
            setFocused((Element) null);
            replaceEntries(rows);
        }

        /** list width minus room for the scrollbar, at least 30 */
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

    /** list row whose buttons take part in focus and narration */
    private abstract static class Row extends ElementListWidget.Entry<Row> {
        final String id;
        final List<ButtonWidget> buttons = new ArrayList<>();

        /** create a row with no buttons yet */
        Row(String id) {
            this.id = id;
        }

        /** the row buttons */
        @Override
        public List<? extends Element> children() {
            return buttons;
        }

        /** the row buttons */
        @Override
        public List<? extends Selectable> selectableChildren() {
            return buttons;
        }
    }

    /** one category button that selects the category */
    private final class CategoryRow extends Row {
        /**
         * create the button that selects this category and scrolls the settings to the
         * top
         */
        CategoryRow(String category) {
            super(category);
            buttons.add(ButtonWidget.builder(categoryName(category), pressed -> {
                model.selectCategory(category);
                refreshRows(true);
            }).size(categories.getRowWidth(), 20).tooltip(Tooltip.of(categoryName(category)))
                .narrationSupplier(
                    supplier -> uiText("category.narration", categoryName(category), model.count(category, Filter.ALL)))
                .build());
        }

        /** position and draw the button */
        @Override
        public void render(DrawContext context, int index, int y, int x, int rowWidth, int rowHeight, int mouseX,
            int mouseY, boolean hovered, float delta) {
            buttons.getFirst().setPosition(x, y);
            buttons.getFirst().render(context, mouseX, mouseY, delta);
        }
    }

    /**
     * one setting with value, reset and details buttons plus category and state
     * labels
     */
    private final class SettingRow extends Row {
        private final String categoryLabel;
        private final String stateLabel;
        private final int stateColor;

        /** build the buttons and the trimmed category and state labels */
        SettingRow(String key) {
            super(key);
            int rowWidth = settings.getRowWidth();
            Text label = uiText("option_value", optionName(key), valueText(key, model.displayedValue(key)));
            Text category = categoryName(ETConfigSchema.categoryOf(key));
            buttons.add(ButtonWidget.builder(label, pressed -> {
                if (model.toggle(key))
                    refreshPending = true;
                else
                    client.setScreen(new ETConfigValueScreen(ETConfigScreen.this, key));
            }).size(Math.max(10, rowWidth - 70), 20)
                .tooltip(Tooltip.of(
                    optionName(key).append("\n").append(uiText("state.saved", valueText(key, model.savedValue(key))))
                        .append("\n").append(uiText("state.effective", valueText(key, model.effectiveValue(key))))
                        .append("\n").append(uiText("details.hint"))))
                .narrationSupplier(supplier -> uiText("option.narration", label, category, sourceName(key),
                    uiText(model.canEdit(key) ? "option.edit" : "option.inspect")))
                .build());
            MutableText resetHint = uiText("reset_key.hint", optionName(key),
                valueText(key, ETConfigSchema.defaultOf(key)));
            ButtonWidget reset = ButtonWidget.builder(uiText("reset_key"), pressed -> {
                model.resetKey(key);
                refreshPending = true;
            }).size(42, 20).tooltip(Tooltip.of(resetHint)).narrationSupplier(supplier -> resetHint).build();
            reset.active = model.canEdit(key) && model.isNonDefault(key);
            buttons.add(reset);
            buttons.add(ButtonWidget
                .builder(uiText("details.short"),
                    pressed -> client.setScreen(new ETConfigValueScreen(ETConfigScreen.this, key)))
                .size(20, 20).tooltip(Tooltip.of(uiText("details")))
                .narrationSupplier(supplier -> uiText("details.narration", optionName(key))).build());
            categoryLabel = textRenderer.trimToWidth(category.getString(), rowWidth);
            Text state = uiText(model.isPending(key)
                ? "state.pending"
                : model.canEdit(key) ? "state.saved.short" : "state.read_only.short");
            if (!Objects.equals(model.displayedValue(key), model.effectiveValue(key)))
                state = uiText("state.different", state, valueText(key, model.effectiveValue(key)));
            if (ETConfig.compatOverrides().containsKey(key))
                state = uiText("state.blocked.short");
            else if (model.isRestartRequired(key, ETConfig.startupEnabled()))
                state = uiText("state.restart.short", state);
            stateLabel = textRenderer.trimToWidth(state.getString(), rowWidth);
            stateColor = model.isPending(key) ? 0xFFFF55 : 0xA0A0A0;
        }

        /** position and draw the buttons and labels */
        @Override
        public void render(DrawContext context, int index, int y, int x, int rowWidth, int rowHeight, int mouseX,
            int mouseY, boolean hovered, float delta) {
            buttons.get(0).setPosition(x, y);
            buttons.get(1).setPosition(x + rowWidth - 66, y);
            buttons.get(2).setPosition(x + rowWidth - 20, y);
            for (ButtonWidget button : buttons)
                button.render(context, mouseX, mouseY, delta);
            context.drawTextWithShadow(textRenderer, categoryLabel, x, y + 23, 0x8AB8D8);
            context.drawTextWithShadow(textRenderer, stateLabel, x, y + 34, stateColor);
        }
    }
}
