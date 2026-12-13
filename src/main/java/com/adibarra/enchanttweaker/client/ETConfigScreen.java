package com.adibarra.enchanttweaker.client;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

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
import com.adibarra.enchanttweaker.ETConfigSchema.Option;
import com.adibarra.enchanttweaker.config.ETConfigPreview;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel.Filter;

/** main config screen with search, filters, categories and bulk actions */
@Environment(EnvType.CLIENT)
public final class ETConfigScreen extends Screen {

    private static final String TRANSLATION_PREFIX = "config.enchanttweaker.";
    static final int MAX_VALUE_LENGTH = 4096;

    private final Screen parent;
    private final ETConfigScreenModel model;
    private final Map<Filter, ButtonWidget> filters = new EnumMap<>(Filter.class);
    private final Text emptyLabel = uiText("search.empty", "No matching settings");
    private TextFieldWidget search;
    private SettingsList settings;
    private CategoryList categories;
    private ButtonWidget presets;
    private ButtonWidget resetCategory;
    private ButtonWidget resetAll;
    private ButtonWidget undo;
    private ButtonWidget save;
    private boolean saveFailed;
    private boolean refreshPending;
    private long revision;
    private ETConfig.ConnectionState connection;
    private int focusIndex;
    private String focusRow = "";
    private int focusSlot;
    private double settingsScroll;
    private double categoryScroll;
    private String connectionLabel;
    private String countLabel;
    private String statusLabel;
    private Text statusText;
    private int statusColor;

    /**
     * create the screen from the current saved and effective config
     *
     * @param parent
     *            the screen to return to when closed
     */
    public ETConfigScreen(Screen parent) {
        this(parent, new ETConfigScreenModel(ETConfig.savedValues(), ETConfig.effectiveValues(), false));
    }

    /**
     * create the screen around an existing model
     *
     * @param parent
     *            the screen to return to when closed
     * @param model
     *            the draft model to edit
     */
    ETConfigScreen(Screen parent, ETConfigScreenModel model) {
        super(uiText("title", "Enchant Tweaker Configuration"));
        this.parent = parent;
        this.model = model;
    }

    /**
     * pulls the latest saved and effective values into the model and returns their
     * revision
     */
    static long reload(ETConfigScreenModel model, MinecraftClient client) {
        long revision = ETConfig.revision();
        model.refresh(ETConfig.savedValues(), ETConfig.effectiveValues(), client.world != null);
        return revision;
    }

    /**
     * whether the model needs a reload
     *
     * @param revision
     *            the revision returned by the last reload
     * @param model
     *            the model to check
     * @param client
     *            the minecraft client
     * @return true when the config revision or the in-world state changed
     */
    static boolean isStale(long revision, ETConfigScreenModel model, MinecraftClient client) {
        return revision != ETConfig.revision() || model.inWorld() != (client.world != null);
    }

    /** reload the model and remember the revision and connection state */
    private void reload() {
        revision = reload(model, client);
        connection = ETConfig.connectionState();
    }

    /** build all widgets, keeping scroll, focus and search across rebuilds */
    @Override
    protected void init() {
        rememberView();
        reload();
        int contentWidth = boundedContentWidth(width);
        int left = (width - contentWidth) / 2;

        if (search == null) {
            search = new TextFieldWidget(textRenderer, left, 38, contentWidth, 20,
                uiText("search.narration", "Search names, keys, descriptions, and categories"));
            search.setMaxLength(100);
            search.setPlaceholder(uiText("search.placeholder", "Search selected category..."));
            search.setText(model.searchQuery());
            search.setChangedListener(query -> {
                model.setSearchQuery(query);
                refreshRows(true);
            });
        } else {
            search.setDimensionsAndPosition(contentWidth, 20, left, 38);
        }
        addDrawableChild(search);

        int filterWidth = (contentWidth - 12) / 4;
        for (Filter filter : Filter.values()) {
            filters.put(filter, addDrawableChild(ButtonWidget.builder(Text.empty(), pressed -> {
                model.setFilter(filter);
                refreshRows(true);
            }).dimensions(left + filter.ordinal() * (filterWidth + 4), 62, filterWidth, 20)
                .tooltip(Tooltip.of(filterDescription(filter))).build()));
        }

        int categoryWidth = Math.min(160, Math.max(88, contentWidth / 4));
        int listHeight = Math.max(24, height - 180);
        categories = addDrawableChild(new CategoryList(left, 98, categoryWidth, listHeight));
        settings = addDrawableChild(
            new SettingsList(left + categoryWidth + 6, 98, contentWidth - categoryWidth - 6, listHeight));
        categories.setScrollAmount(categoryScroll);
        settings.setScrollAmount(settingsScroll);

        int step = (contentWidth - 12) / 4 + 4;
        presets = action(uiText("presets", "Presets..."), left, height - 58, step - 4,
            () -> client.setScreen(new ETConfigPresetScreen(this, model)));
        presets.setTooltip(Tooltip.of(uiText("presets.hint",
            "Presets only change your draft. Check the list before you confirm. Leave the world to apply gameplay presets.")));
        resetCategory = action(uiText("reset_category", "Reset Category"), left + step, height - 58, step - 4,
            () -> confirmPatch(uiText("reset_category.title", "Reset %s?", categoryName(model.currentCategory())),
                model.resetPatch(model.currentCategory())));
        resetAll = action(uiText("reset_all", "Reset All"), left + 2 * step, height - 58, step - 4,
            () -> confirmPatch(uiText("reset_all.title", "Reset all editable settings?"), model.resetPatch("")));
        undo = action(uiText("undo", "Undo Bulk"), left + 3 * step, height - 58, step - 4, () -> {
            model.undoBulkEdit();
            refreshPending = true;
        });
        undo.setTooltip(Tooltip.of(uiText("undo.hint", "Undo the last preset or reset. Your other edits stay.")));
        int bottomWidth = (contentWidth - 4) / 2;
        action(uiText("cancel", "Cancel"), left, height - 30, bottomWidth, this::requestClose);
        save = action(uiText("save_done", "Save & Done"), left + bottomWidth + 4, height - 30, bottomWidth, this::save);
        save.setTooltip(Tooltip.of(uiText("save.hint",
            "Save your pending changes. Server settings you looked at are never copied into your file.")));
        updateControls();
        restoreFocus();
    }

    /** screen width minus margins, clamped between 80 and 780 */
    static int boundedContentWidth(int screenWidth) {
        return Math.max(80, Math.min(780, screenWidth - 16));
    }

    /** add a button that takes focus before running its callback */
    private ButtonWidget action(Text label, int x, int y, int width, Runnable callback) {
        return addDrawableChild(ButtonWidget.builder(label, button -> {
            setInitialFocus(button);
            callback.run();
        }).dimensions(x, y, width, 20).build());
    }

    /** open a preview for a reset patch */
    private void confirmPatch(Text title, Map<String, String> patch) {
        client.setScreen(new ETConfigPatchScreen(this, this, model, title,
            uiText("reset.message",
                "Only the editable settings listed below are reset. Search and filters don't change what gets reset."),
            patch));
    }

    /** refresh button labels and states, header labels and the status line */
    private void updateControls() {
        ETConfigScreenModel.Counts counts = model.counts();
        filters.forEach((filter, button) -> {
            int count = switch (filter) {
                case ALL -> counts.total();
                case NON_DEFAULT -> counts.nonDefault();
                case ENABLED -> counts.enabled();
                case PENDING -> counts.pending();
            };
            MutableText label = uiText("filter.count", "%s (%s)", filterName(filter), count);
            if (model.filter() == filter)
                label.formatted(Formatting.YELLOW);
            button.setMessage(label);
        });
        presets.active = !model.inWorld();
        resetCategory.active = !model.currentCategory().isEmpty()
            && !model.previewPatch(model.resetPatch(model.currentCategory())).isEmpty();
        resetAll.active = !model.previewPatch(model.resetPatch("")).isEmpty();
        undo.active = model.canUndo();
        save.active = model.canSave();
        save.setMessage(saveFailed ? uiText("save_retry", "Retry Save") : uiText("save_done", "Save & Done"));
        categories.updateLabels();
        connectionLabel = clipped(connectionText());
        countLabel = clipped(uiText("counts", "Showing %s of %s settings. %s are read-only", counts.shown(),
            counts.total(), counts.readOnly()));
        if (saveFailed) {
            statusText = uiText("save_failed", "Saving failed, but your draft is still here. Press Retry Save.");
            statusColor = 0xFF5555;
        } else if (!model.canSave()) {
            statusText = uiText("save_locked", "Your gameplay changes are kept. Leave the world to save them.");
            statusColor = 0xFFAA00;
        } else if (model.isRestartRequired("mod_enabled", ETConfig.startupEnabled())) {
            statusText = uiText("restart", "Changing the master switch needs a restart.");
            statusColor = 0xFFAAFF;
        } else if (model.inWorld()) {
            statusText = uiText("read_only", "You can change cosmetic settings here. Gameplay settings are read-only.");
            statusColor = 0xFFFF55;
        } else {
            statusText = uiText("pending", "%s pending edits. Nothing is saved until you press Save & Done.",
                counts.pending());
            statusColor = 0xA0A0A0;
        }
        statusLabel = clipped(statusText);
    }

    /** rebuild the setting rows, either from the top or keeping scroll and focus */
    private void refreshRows(boolean resetScroll) {
        rememberView();
        settings.rebuild();
        settings.setScrollAmount(resetScroll ? 0 : settingsScroll);
        updateControls();
        if (!resetScroll)
            restoreFocus();
    }

    /** store scroll positions and the focused child, row and widget slot */
    private void rememberView() {
        if (settings == null)
            return;
        settingsScroll = settings.getScrollAmount();
        categoryScroll = categories.getScrollAmount();
        int index = children().indexOf(getFocused());
        if (index < 0)
            return;
        focusIndex = index;
        if (getFocused() == settings && settings.getFocused() != null) {
            SettingRow row = settings.getFocused();
            focusRow = row.key;
            focusSlot = Math.max(0, row.widgets.indexOf(row.getFocused()));
        } else if (getFocused() == categories && categories.getFocused() != null) {
            focusRow = categories.getFocused().category;
        }
    }

    /** focus the remembered row or widget, falling back to the search field */
    private void restoreFocus() {
        Element target = children().get(focusIndex);
        if (target == settings) {
            for (SettingRow row : settings.children()) {
                ButtonWidget widget = row.widgets.get(focusSlot);
                if (row.key.equals(focusRow) && widget.active) {
                    setFocused(settings);
                    settings.setFocused(row);
                    row.setFocused(widget);
                    return;
                }
            }
        } else if (target == categories) {
            for (CategoryRow row : categories.children()) {
                if (row.category.equals(focusRow)) {
                    setFocused(categories);
                    categories.setFocused(row);
                    row.setFocused(row.button);
                    return;
                }
            }
        } else if (!(target instanceof ButtonWidget button) || button.active) {
            setInitialFocus(target);
            return;
        }
        setInitialFocus(search);
    }

    /** remember the view before another screen opens */
    @Override
    public void removed() {
        rememberView();
        super.removed();
    }

    /** remember the view before widgets are rebuilt */
    @Override
    public void resize(MinecraftClient client, int width, int height) {
        rememberView();
        super.resize(client, width, height);
    }

    /**
     * reload on config, world or connection changes and apply queued row refreshes
     */
    @Override
    public void tick() {
        super.tick();
        if (isStale(revision, model, client) || connection != ETConfig.connectionState()) {
            reload();
            refreshPending = true;
        }
        if (refreshPending) {
            refreshPending = false;
            refreshRows(false);
        }
    }

    /** toggle editable booleans in place, otherwise open the value screen */
    private void editValue(SettingRow row, ButtonWidget button) {
        if (model.canEdit(row.key) && ETConfigSchema.typeOf(row.key) == ETConfigSchema.ValueType.BOOLEAN) {
            model.toggle(row.key);
            refreshPending = true;
        } else {
            inspect(row, button);
        }
    }

    /** focus the pressed widget and open the value screen for its row */
    private void inspect(SettingRow row, ButtonWidget button) {
        setFocused(settings);
        settings.setFocused(row);
        row.setFocused(button);
        client.setScreen(new ETConfigValueScreen(this, model, row.key));
    }

    /**
     * describe an option with its values, source, dependencies and preview
     *
     * @param key
     *            the option key
     * @return the detail paragraphs in display order
     */
    List<Text> optionDetails(String key) {
        Option option = ETConfigSchema.option(key);
        Text startup = valueText("mod_enabled", Boolean.toString(ETConfig.startupEnabled()));
        List<Text> text = new ArrayList<>();
        text.add(optionName(key).formatted(Formatting.YELLOW));
        text.add(categoryName(option.category()).formatted(Formatting.GRAY));
        text.add(uiText("tooltip.key", "Key: %s", key).formatted(Formatting.DARK_GRAY));
        text.add(Text.translatableWithFallback(TRANSLATION_PREFIX + "description." + key, option.description()));
        text.add(Text.empty());
        text.add(uiText("state.saved", "Saved locally: %s", valueText(key, model.savedValue(key))));
        text.add(uiText("state.draft", "Local draft: %s", valueText(key, model.value(key))));
        text.add(uiText("state.effective", "Effective now: %s", valueText(key, model.effectiveValue(key))));
        text.add(uiText("state.source", "Source: %s", sourceName(key)).formatted(Formatting.AQUA));
        if (!model.canEdit(key))
            text.add(uiText("state.read_only",
                "You can't edit this while in a world. Use server commands to change gameplay settings.")
                .formatted(Formatting.YELLOW));
        String reason = ETConfig.reason(key);
        if (reason != null && !reason.isEmpty())
            text.add(uiText("state.reason", "Runtime status: %s", reason).formatted(Formatting.YELLOW));
        if (ETConfig.compatOverrides().containsKey(key))
            text.add(uiText("state.blocked", "Turned off for compatibility with another mod. Saving won't change that.")
                .formatted(Formatting.RED));
        if (option.restartRequired())
            text.add(uiText("state.restart", "Needs a game restart. The master switch was %s at startup.", startup)
                .formatted(Formatting.LIGHT_PURPLE));
        String parentKey = option.parentKey();
        if (parentKey != null) {
            if (ETConfigSchema.isClientLocal(key) && parentKey.equals("mod_enabled"))
                text.add(uiText("dependency.startup", "Needs the master switch on at startup (currently %s)", startup)
                    .formatted(Formatting.GRAY));
            else
                text.add(uiText("dependency", "Needs %s (currently %s)", optionName(parentKey),
                    valueText(parentKey, model.effectiveValue(parentKey))).formatted(Formatting.GRAY));
        }
        String overriddenBy = option.overriddenBy();
        if (overriddenBy != null)
            text.add(uiText("override", "Can be overridden by %s (currently %s). See the description.",
                optionName(overriddenBy), valueText(overriddenBy, model.effectiveValue(overriddenBy)))
                .formatted(Formatting.GRAY));
        text.add(uiText("tooltip.expected", "Expected: %s", ETConfigSchema.expected(key)));
        text.add(uiText("tooltip.default", "Default: %s", valueText(key, option.defaultValue())));
        if (option.unit() != null)
            text.add(uiText("tooltip.unit", "Unit: %s", option.unit()));
        ETConfigPreview.Hint preview = ETConfigPreview.effect(key,
            model.canEdit(key) ? model::value : model::effectiveValue);
        if (preview != null) {
            text.add(Text.empty());
            text.add((model.canEdit(key)
                ? uiText("preview.draft", "Preview with local draft settings (requires active feature):")
                : uiText("preview.effective", "Effect example with effective settings (requires active feature):"))
                .formatted(Formatting.AQUA));
            text.add(previewText(preview));
        }
        return text;
    }

    /** where the effective value of a key comes from */
    private Text sourceName(String key) {
        if (ETConfigSchema.isClientLocal(key))
            return uiText("source.cosmetic", "Local cosmetic preference");
        return switch (ETConfig.connectionState()) {
            case LOCAL -> uiText("source.local", "Local / integrated server");
            case WAITING -> uiText("source.waiting", "Vanilla behavior while waiting for the server");
            case SYNCED -> uiText("source.server", "Connected server (not saved locally)");
            case UNSUPPORTED ->
                uiText("source.unsupported", "Vanilla behavior, because the server can't send its settings");
        };
    }

    /** translate a preview hint with its arguments */
    static Text previewText(ETConfigPreview.Hint hint) {
        return uiText("preview." + hint.id(), hint.fallback(), hint.arguments().toArray());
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
    private void requestClose() {
        if (!model.isDirty()) {
            client.setScreen(parent);
            return;
        }
        client.setScreen(new ConfirmScreen(discard -> client.setScreen(discard ? parent : this),
            uiText("discard.title", "Discard unsaved changes?"),
            uiText("discard.message", "Your Enchant Tweaker changes have not been saved."),
            uiText("discard.confirm", "Discard"), uiText("discard.cancel", "Keep Editing")));
    }

    /** close through the unsaved changes check */
    @Override
    public void close() {
        requestClose();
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
        return statusText == null
            ? title
            : title.copy().append(". ").append(connectionText()).append(". ").append(statusText);
    }

    /** connection source and startup master switch state */
    private Text connectionText() {
        Text source = switch (connection) {
            case LOCAL -> uiText("connection.local", "Local settings");
            case WAITING -> uiText("connection.waiting", "Waiting for server settings");
            case SYNCED -> uiText("connection.synced", "Server settings received");
            case UNSUPPORTED -> uiText("connection.unsupported", "Server can't send settings. Using vanilla behavior");
        };
        return uiText("connection.master", "%s | Startup mod: %s", source,
            valueText("mod_enabled", Boolean.toString(ETConfig.startupEnabled())));
    }

    /** translated option name with the schema name as fallback */
    static MutableText optionName(String key) {
        return Text.translatableWithFallback(TRANSLATION_PREFIX + "option." + key, ETConfigSchema.option(key).name());
    }

    /** translated category name, or all categories when empty */
    static MutableText categoryName(String category) {
        if (category.isEmpty())
            return uiText("category.all", "All Categories");
        return Text.translatableWithFallback(TRANSLATION_PREFIX + "category." + category, category.replace('_', ' '));
    }

    /**
     * format a raw value for display
     *
     * @param key
     *            the option key, which decides the value type
     * @param value
     *            the raw value, possibly null
     * @return on or off for booleans, an empty list label, an invalid label or the
     *         literal value
     */
    static Text valueText(String key, String value) {
        ETConfigSchema.ValueType type = ETConfigSchema.typeOf(key);
        if (type == ETConfigSchema.ValueType.BOOLEAN) {
            String normalized = ETConfigSchema.normalizeValue(key, value);
            if (normalized != null)
                return Boolean.parseBoolean(normalized) ? uiText("value.on", "On") : uiText("value.off", "Off");
            return uiText("value.invalid", "Invalid saved value: %s", value == null ? "" : value);
        }
        if (type == ETConfigSchema.ValueType.LIST && (value == null || value.isBlank()))
            return uiText("value.empty", "(empty list)");
        return value == null || value.isEmpty()
            ? uiText("value.invalid", "Invalid saved value: %s", "")
            : Text.literal(value);
    }

    /** short translated filter label */
    private static Text filterName(Filter filter) {
        return uiText("filter." + filter.name().toLowerCase(Locale.ROOT), switch (filter) {
            case ALL -> "All";
            case NON_DEFAULT -> "Changed";
            case ENABLED -> "Active";
            case PENDING -> "Pending";
        });
    }

    /** translated filter tooltip */
    private static Text filterDescription(Filter filter) {
        return uiText("filter.hint." + filter.name().toLowerCase(Locale.ROOT), switch (filter) {
            case ALL -> "All settings in the selected category and search.";
            case NON_DEFAULT -> "Displayed values different from bundled defaults; includes saved and pending changes.";
            case ENABLED ->
                "Effective now: active switches and parameters, including startup, compatibility, and override rules. Local drafts do not affect this filter.";
            case PENDING -> "Unsaved local edits only; server differences are not pending changes.";
        });
    }

    /**
     * translatable text under the config prefix
     *
     * @param key
     *            the key after "config.enchanttweaker."
     * @param fallback
     *            the english text used when no translation exists
     * @param arguments
     *            the format arguments
     * @return a mutable translatable text
     */
    static MutableText uiText(String key, String fallback, Object... arguments) {
        return Text.translatableWithFallback(TRANSLATION_PREFIX + key, fallback, arguments);
    }

    /** scrollable list of the visible setting rows */
    private final class SettingsList extends ElementListWidget<SettingRow> {
        /** create the list and fill it with the visible rows */
        SettingsList(int x, int y, int width, int height) {
            super(ETConfigScreen.this.client, width, height, y, 46);
            setX(x);
            rebuild();
        }

        /** replace all rows with the currently visible keys */
        void rebuild() {
            setFocused((Element) null);
            clearEntries();
            for (String key : model.visibleKeys())
                addEntry(new SettingRow(key, getRowWidth()));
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

    /**
     * one setting with value, reset and details buttons plus category and state
     * labels
     */
    private final class SettingRow extends ElementListWidget.Entry<SettingRow> {
        final String key;
        final ButtonWidget value;
        final ButtonWidget reset;
        final ButtonWidget details;
        final List<ButtonWidget> widgets;
        final String categoryLabel;
        final String stateLabel;

        /** build the buttons and precompute the trimmed category and state labels */
        SettingRow(String key, int rowWidth) {
            this.key = key;
            Text label = uiText("option_value", "%s: %s", optionName(key), valueText(key, model.displayedValue(key)));
            Text category = categoryName(ETConfigSchema.categoryOf(key));
            value = ButtonWidget.builder(label, button -> editValue(this, button)).size(Math.max(10, rowWidth - 70), 20)
                .tooltip(Tooltip.of(optionName(key).append("\n")
                    .append(uiText("state.saved", "Saved locally: %s", valueText(key, model.savedValue(key))))
                    .append("\n")
                    .append(uiText("state.effective", "Effective now: %s", valueText(key, model.effectiveValue(key))))
                    .append("\n").append(
                        uiText("details.hint", "Open Details for dependencies, effect examples, and runtime status."))))
                .narrationSupplier(
                    supplier -> uiText("option.narration", "%s. Category: %s. %s. %s", label, category, sourceName(key),
                        model.canEdit(key)
                            ? uiText("option.edit", "Activate to edit")
                            : uiText("option.inspect", "Read-only. Activate for details")))
                .build();
            MutableText resetHint = uiText("reset_key.hint", "Reset %s to %s", optionName(key),
                valueText(key, ETConfigSchema.defaultOf(key)));
            reset = ButtonWidget.builder(uiText("reset_key", "Reset"), button -> {
                model.resetKey(key);
                refreshPending = true;
            }).size(42, 20).tooltip(Tooltip.of(resetHint)).narrationSupplier(supplier -> resetHint).build();
            reset.active = model.canEdit(key) && model.isNonDefault(key);
            details = ButtonWidget.builder(uiText("details.short", "?"), button -> inspect(this, button)).size(20, 20)
                .tooltip(Tooltip.of(uiText("details", "Details and effect preview")))
                .narrationSupplier(supplier -> uiText("details.narration", "Details for %s", optionName(key))).build();
            widgets = List.of(value, reset, details);
            categoryLabel = textRenderer.trimToWidth(category.getString(), rowWidth);
            Text state = model.isPending(key)
                ? uiText("state.pending", "Pending local edit")
                : !model.canEdit(key)
                    ? uiText("state.read_only.short", "Read-only")
                    : uiText("state.saved.short", "Saved");
            if (!Objects.equals(model.displayedValue(key), model.effectiveValue(key)))
                state = uiText("state.different", "%s. Effective: %s", state,
                    valueText(key, model.effectiveValue(key)));
            if (ETConfig.compatOverrides().containsKey(key))
                state = uiText("state.blocked.short", "Compatibility blocked");
            else if (model.isRestartRequired(key, ETConfig.startupEnabled()))
                state = uiText("state.restart.short", "%s. Local restart required", state);
            stateLabel = textRenderer.trimToWidth(state.getString(), rowWidth);
        }

        /** position and draw the buttons and labels */
        @Override
        public void render(DrawContext context, int index, int y, int x, int rowWidth, int rowHeight, int mouseX,
            int mouseY, boolean hovered, float delta) {
            value.setPosition(x, y);
            reset.setPosition(x + rowWidth - 66, y);
            details.setPosition(x + rowWidth - 20, y);
            for (ButtonWidget widget : widgets)
                widget.render(context, mouseX, mouseY, delta);
            context.drawTextWithShadow(textRenderer, categoryLabel, x, y + 23, 0x8AB8D8);
            context.drawTextWithShadow(textRenderer, stateLabel, x, y + 34, model.isPending(key) ? 0xFFFF55 : 0xA0A0A0);
        }

        /** the row buttons */
        @Override
        public List<? extends Element> children() {
            return widgets;
        }

        /** the row buttons */
        @Override
        public List<? extends Selectable> selectableChildren() {
            return widgets;
        }
    }

    /** list of categories, starting with all categories */
    private final class CategoryList extends ElementListWidget<CategoryRow> {
        /** create a row for all categories and one per schema category */
        CategoryList(int x, int y, int width, int height) {
            super(ETConfigScreen.this.client, width, height, y, 24);
            setX(x);
            addEntry(new CategoryRow("", getRowWidth()));
            for (String category : ETConfigSchema.categories())
                addEntry(new CategoryRow(category, getRowWidth()));
        }

        /** show row counts and highlight the selected category */
        void updateLabels() {
            for (CategoryRow row : children()) {
                MutableText label = uiText("category.count", "%s (%s)", categoryName(row.category),
                    model.categoryCount(row.category));
                if (row.category.equals(model.currentCategory()))
                    label.formatted(Formatting.YELLOW);
                row.button.setMessage(label);
            }
        }

        /** list width minus room for the scrollbar */
        @Override
        public int getRowWidth() {
            return getWidth() - 12;
        }

        /** small inset from the left edge */
        @Override
        public int getRowLeft() {
            return getX() + 2;
        }

        /** scrollbar along the right edge */
        @Override
        protected int getScrollbarX() {
            return getRight() - 6;
        }
    }

    /** one category button that selects the category */
    private final class CategoryRow extends ElementListWidget.Entry<CategoryRow> {
        final String category;
        final ButtonWidget button;
        final List<ButtonWidget> widgets;

        /** create the button that selects this category and resets the scroll */
        CategoryRow(String category, int width) {
            this.category = category;
            button = ButtonWidget.builder(categoryName(category), pressed -> {
                model.selectCategory(category);
                refreshRows(true);
            }).size(width, 20).tooltip(Tooltip.of(categoryName(category)))
                .narrationSupplier(supplier -> uiText("category.narration", "Select %s, %s settings",
                    categoryName(category), model.categoryCount(category)))
                .build();
            widgets = List.of(button);
        }

        /** position and draw the button */
        @Override
        public void render(DrawContext context, int index, int y, int x, int rowWidth, int rowHeight, int mouseX,
            int mouseY, boolean hovered, float delta) {
            button.setPosition(x, y);
            button.render(context, mouseX, mouseY, delta);
        }

        /** the row button */
        @Override
        public List<? extends Element> children() {
            return widgets;
        }

        /** the row button */
        @Override
        public List<? extends Selectable> selectableChildren() {
            return widgets;
        }
    }
}
