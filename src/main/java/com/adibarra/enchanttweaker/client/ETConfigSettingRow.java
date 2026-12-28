package com.adibarra.enchanttweaker.client;

import static com.adibarra.enchanttweaker.client.ETConfigText.highlighted;
import static com.adibarra.enchanttweaker.client.ETConfigText.optionName;
import static com.adibarra.enchanttweaker.client.ETConfigText.translated;
import static com.adibarra.enchanttweaker.client.ETConfigText.uiText;
import static com.adibarra.enchanttweaker.client.ETConfigText.valueText;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.Selectable;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.ElementListWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import net.minecraft.util.Language;
import org.lwjgl.glfw.GLFW;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.ETConfigSchema.Option;
import com.adibarra.enchanttweaker.ETConfigSchema.ValueType;
import com.adibarra.enchanttweaker.config.ETConfigPreview;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel;

/**
 * one setting with its name, an editor that fits the value type and a reset
 * button, disabled while a parent feature switch is off
 */
@Environment(EnvType.CLIENT)
final class ETConfigSettingRow extends ElementListWidget.Entry<ETConfigSettingRow> {
    private static final int RESET_WIDTH = 20;
    private static final Identifier RESET = Identifier.of("enchanttweaker", "reset");
    private static final Identifier RESET_DISABLED = Identifier.of("enchanttweaker", "reset_disabled");

    final String key;
    final String parent;
    final boolean child;
    final List<ClickableWidget> widgets;
    boolean linked;
    boolean last;
    private final ETConfigScreen screen;
    private final ETConfigScreenModel model;
    private final TextRenderer textRenderer = MinecraftClient.getInstance().textRenderer;
    private final boolean available;
    private final ClickableWidget editor;
    private final ButtonWidget reset;
    private Text label;
    private List<Text> details;
    private List<OrderedText> tooltip;

    ETConfigSettingRow(ETConfigScreen screen, String key) {
        this.screen = screen;
        this.key = key;
        model = screen.model;
        parent = ETConfigSchema.option(key).parentKey();
        child = parent != null && !parent.equals("mod_enabled");
        available = model.canEdit(key) && screen.parentsOn(key);
        editor = editor();
        editor.active = available;
        MutableText resetHint = uiText("reset_key.hint", optionName(key),
            valueText(key, ETConfigSchema.defaultOf(key)));
        reset = new ButtonWidget(0, 0, RESET_WIDTH, 20, Text.empty(), pressed -> {
            model.resetKey(key);
            screen.requestRefresh();
        }, supplier -> resetHint) {
            @Override
            protected void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
                super.renderWidget(context, mouseX, mouseY, delta);
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, active ? RESET : RESET_DISABLED, getX() + 4,
                    getY() + 3, 12, 14);
            }
        };
        reset.setTooltip(Tooltip.of(resetHint));
        widgets = List.of(editor, reset);
        updateState();
    }

    /** build the editor and reset button */

    /**
     * a coloured toggle for booleans, a picker for ID lists, a slider for short
     * number ranges and a validated text field for everything else, including
     * enchantment pairs
     */
    private ClickableWidget editor() {
        Option option = ETConfigSchema.option(key);
        String value = model.displayedValue(key);
        int width = screen.editorWidth();
        if (option.type() == ValueType.BOOLEAN) {
            MutableText text = valueText(key, value).copy();
            if (available)
                text.formatted(Boolean.parseBoolean(value) ? Formatting.GREEN : Formatting.RED);
            return ButtonWidget.builder(text, button -> {
                model.toggle(key);
                screen.requestRefresh();
            }).size(width, 20).narrationSupplier(supplier -> optionName(key).append(": ").append(supplier.get()))
                .build();
        }
        if (option.type() == ValueType.LIST) {
            Text text = value.isBlank()
                ? uiText("list.none").formatted(Formatting.GRAY)
                : ETConfigListScreen.summary(key, value);
            return ButtonWidget
                .builder(text, button -> MinecraftClient.getInstance().setScreen(new ETConfigListScreen(screen, key)))
                .size(width, 20).narrationSupplier(supplier -> optionName(key).append(": ").append(supplier.get()))
                .build();
        }
        if (option.type() != ValueType.PAIRS
            && option.maximum() - option.minimum() <= (option.type() == ValueType.INTEGER ? 1000 : 1))
            return new OptionSlider(option, value, width);
        TextFieldWidget field = new TextFieldWidget(textRenderer, 0, 0, width, 20, optionName(key));
        field.setMaxLength(4096);
        String typed = model.typedText(key);
        field.setText(typed);
        field.setEditable(available);
        if (typed.equals(value)) {
            field.setCursorToStart(false);
        } else {
            field.setEditableColor(0xFFFF5555);
            field.setCursorToEnd(false);
        }
        field.setChangedListener(text -> {
            boolean valid = ETConfigSchema.normalizeValue(key, text) != null;
            field.setEditableColor(valid ? TextFieldWidget.DEFAULT_EDITABLE_COLOR : 0xFFFF5555);
            model.setTyped(key, valid ? null : text);
            if (valid && model.setValue(key, text))
                changed();
        });
        return field;
    }

    /** refresh this row and the screen controls after an in-place edit */
    private void changed() {
        updateState();
        screen.controlsChanged();
    }

    /**
     * mark pending or held back settings, highlight search matches and rebuild the
     * details
     */
    private void updateState() {
        List<String> words = screen.searchWords();
        boolean held = ETConfig.compatOverrides().containsKey(key) || screen.restartRequired(key);
        MutableText name = highlighted(translated(ETConfigSchema.option(key).name()), words);
        if (model.isPending(key))
            label = Text.literal("* ").append(name).formatted(Formatting.YELLOW);
        else if (held)
            label = Text.literal("! ").append(name).formatted(Formatting.LIGHT_PURPLE);
        else
            label = name.formatted(available || !model.canEdit(key) ? Formatting.WHITE : Formatting.GRAY);
        reset.active = available && model.isNonDefault(key);
        details = details(words);
        MutableText joined = Text.empty();
        for (int i = 0; i < details.size(); i++)
            joined.append(i == 0 ? Text.empty() : Text.literal("\n")).append(details.get(i));
        tooltip = textRenderer.wrapLines(joined, 240);
    }

    /**
     * name, description, current effect, warnings, dependency, default and format
     */
    private List<Text> details(List<String> words) {
        Option option = ETConfigSchema.option(key);
        List<Text> lines = new ArrayList<>();
        lines.add(optionName(key).formatted(Formatting.YELLOW));
        lines.add(highlighted(translated(option.description()), words));
        ETConfigPreview.Hint preview = ETConfigPreview.effect(key, model::displayedValue);
        if (preview != null) {
            lines.add(Text.empty());
            lines.add(uiText("preview." + preview.id(), preview.arguments().toArray()).formatted(Formatting.AQUA));
        }
        if (ETConfig.compatOverrides().containsKey(key)) {
            lines.add(Text.empty());
            lines.add(uiText("state.blocked").formatted(Formatting.RED));
        } else if (screen.restartRequired(key)) {
            lines.add(Text.empty());
            lines.add(uiText("state.restart").formatted(Formatting.LIGHT_PURPLE));
        } else if (key.equals("mod_enabled") && ETConfig.worldSettings() && !ETConfig.startupEnabled()) {
            lines.add(Text.empty());
            lines.add(uiText("state.startup_off").formatted(Formatting.LIGHT_PURPLE));
        }
        lines.add(Text.empty());
        if (child)
            lines.add(uiText("dependency", optionName(parent)).formatted(Formatting.GRAY));
        lines.add(uiText("tooltip.default", valueText(key, option.defaultValue())).formatted(Formatting.GRAY));
        if (editor instanceof TextFieldWidget)
            lines.add(uiText("tooltip.expected", ETConfigSchema.expected(key)).formatted(Formatting.GRAY));
        return lines;
    }

    /** paragraphs for the description panel */
    List<Text> details() {
        return details;
    }

    /**
     * draw the name with its group connector, position the widgets and show the
     * tooltip
     */
    @Override
    public void render(DrawContext context, int index, int y, int x, int rowWidth, int rowHeight, int mouseX,
        int mouseY, boolean hovered, float delta) {
        int indent = linked ? 12 : 0;
        int labelWidth = rowWidth - editor.getWidth() - RESET_WIDTH - 8;
        if (linked) {
            context.fill(x + 3, y - 4, x + 4, last ? y + 10 : y + 20, 0xFF808080);
            context.fill(x + 4, y + 9, x + 9, y + 10, 0xFF808080);
        }
        context.drawTextWithShadow(textRenderer, Language.getInstance().reorder(fit(label, labelWidth - indent)),
            x + indent, y + 6, 0xFFFFFFFF);
        if (hovered && mouseX < x + labelWidth && !screen.hasPanel())
            context.drawTooltip(tooltip, mouseX, mouseY);
        editor.setPosition(x + rowWidth - RESET_WIDTH - 4 - editor.getWidth(), y);
        reset.setPosition(x + rowWidth - RESET_WIDTH, y);
        editor.render(context, mouseX, mouseY, delta);
        reset.render(context, mouseX, mouseY, delta);
    }

    /** trims a label to a width and ends it with an ellipsis when it doesn't fit */
    private StringVisitable fit(Text text, int maxWidth) {
        if (textRenderer.getWidth(text) <= maxWidth)
            return text;
        return StringVisitable.concat(textRenderer.trimToWidth(text, maxWidth - textRenderer.getWidth("...")),
            StringVisitable.styled("...", text.getStyle()));
    }

    /** the row widgets */
    @Override
    public List<? extends Element> children() {
        return widgets;
    }

    /** the row widgets */
    @Override
    public List<? extends Selectable> selectableChildren() {
        return widgets;
    }

    /**
     * slider over a short number range, stepping by 1 for whole numbers and 0.01
     * for decimals
     */
    private final class OptionSlider extends SliderWidget {
        private final double minimum;
        private final double span;
        private final double unit;

        /** start at the current value */
        OptionSlider(Option option, String current, int width) {
            super(0, 0, width, 20, valueText(key, current), 0);
            minimum = option.minimum();
            span = option.maximum() - minimum;
            unit = option.type() == ValueType.INTEGER ? 1 : 0.01;
            value = Math.clamp((Double.parseDouble(current) - minimum) / span, 0, 1);
        }

        /** the slider position rounded to the nearest step */
        private String snapped() {
            BigDecimal number = BigDecimal.valueOf(minimum + Math.round(value * span / unit) * unit);
            return unit == 1
                ? number.setScale(0, RoundingMode.HALF_UP).toPlainString()
                : number.setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        }

        /** show the snapped value */
        @Override
        protected void updateMessage() {
            setMessage(valueText(key, snapped()));
        }

        /** store the snapped value in the draft */
        @Override
        protected void applyValue() {
            if (model.setValue(key, snapped()))
                changed();
        }

        /** arrow keys move exactly one step */
        @Override
        public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
            if (keyCode != GLFW.GLFW_KEY_LEFT && keyCode != GLFW.GLFW_KEY_RIGHT)
                return super.keyPressed(keyCode, scanCode, modifiers);
            long steps = Math.round(value * span / unit) + (keyCode == GLFW.GLFW_KEY_LEFT ? -1 : 1);
            value = Math.clamp(steps * unit / span, 0, 1);
            updateMessage();
            applyValue();
            return true;
        }

        /** option name followed by the value */
        @Override
        protected MutableText getNarrationMessage() {
            return optionName(key).append(": ").append(getMessage());
        }
    }
}
