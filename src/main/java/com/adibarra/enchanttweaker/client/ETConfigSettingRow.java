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
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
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
final class ETConfigSettingRow extends ContainerObjectSelectionList.Entry<ETConfigSettingRow> {
    private static final int RESET_WIDTH = 20;
    private static final Identifier RESET = Identifier.fromNamespaceAndPath("enchanttweaker", "reset");
    private static final Identifier RESET_DISABLED = Identifier.fromNamespaceAndPath("enchanttweaker",
        "reset_disabled");

    final String key;
    final String parent;
    final boolean child;
    final List<AbstractWidget> widgets;
    boolean linked;
    boolean last;
    private final ETConfigScreen screen;
    private final ETConfigScreenModel model;
    private final Font textRenderer = Minecraft.getInstance().font;
    private final boolean available;
    private final AbstractWidget editor;
    private final Button reset;
    private Component label;
    private List<Component> details;
    private List<FormattedCharSequence> tooltip;

    ETConfigSettingRow(ETConfigScreen screen, String key) {
        this.screen = screen;
        this.key = key;
        model = screen.model;
        parent = ETConfigSchema.option(key).parentKey();
        child = parent != null && !parent.equals("mod_enabled");
        available = model.canEdit(key) && screen.parentsOn(key);
        editor = editor();
        editor.active = available;
        MutableComponent resetHint = uiText("reset_key.hint", optionName(key),
            valueText(key, ETConfigSchema.defaultOf(key)));
        reset = new Button(0, 0, RESET_WIDTH, 20, Component.empty(), pressed -> {
            model.resetKey(key);
            screen.requestRefresh();
        }, supplier -> resetHint) {
            @Override
            protected void extractContents(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
                extractDefaultSprite(context);
                context.blitSprite(RenderPipelines.GUI_TEXTURED, active ? RESET : RESET_DISABLED, getX() + 4,
                    getY() + 3, 12, 14);
            }
        };
        reset.setTooltip(Tooltip.create(resetHint));
        widgets = List.of(editor, reset);
        updateState();
    }

    /** build the editor and reset button */

    /**
     * a coloured toggle for booleans, a picker for ID lists, a slider for short
     * number ranges and a validated text field for everything else, including
     * enchantment pairs
     */
    private AbstractWidget editor() {
        Option option = ETConfigSchema.option(key);
        String value = model.displayedValue(key);
        int width = screen.editorWidth();
        if (option.type() == ValueType.BOOLEAN) {
            MutableComponent text = valueText(key, value).copy();
            if (available)
                text.withStyle(Boolean.parseBoolean(value) ? ChatFormatting.GREEN : ChatFormatting.RED);
            return Button.builder(text, button -> {
                model.toggle(key);
                screen.requestRefresh();
            }).size(width, 20).createNarration(supplier -> optionName(key).append(": ").append(supplier.get())).build();
        }
        if (option.type() == ValueType.LIST) {
            Component text = value.isBlank()
                ? uiText("list.none").withStyle(ChatFormatting.GRAY)
                : ETConfigListScreen.summary(key, value);
            return Button
                .builder(text, button -> Minecraft.getInstance().setScreen(new ETConfigListScreen(screen, key)))
                .size(width, 20).createNarration(supplier -> optionName(key).append(": ").append(supplier.get()))
                .build();
        }
        if (option.type() != ValueType.PAIRS
            && option.maximum() - option.minimum() <= (option.type() == ValueType.INTEGER ? 1000 : 1))
            return new OptionSlider(option, value, width);
        EditBox field = new EditBox(textRenderer, 0, 0, width, 20, optionName(key));
        field.setMaxLength(4096);
        String typed = model.typedText(key);
        field.setValue(typed);
        field.setEditable(available);
        if (typed.equals(value)) {
            field.moveCursorToStart(false);
        } else {
            field.setTextColor(0xFFFF5555);
            field.moveCursorToEnd(false);
        }
        field.setResponder(text -> {
            boolean valid = ETConfigSchema.normalizeValue(key, text) != null;
            field.setTextColor(valid ? EditBox.DEFAULT_TEXT_COLOR : 0xFFFF5555);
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
        MutableComponent name = highlighted(translated(ETConfigSchema.option(key).name()), words);
        if (model.isPending(key))
            label = Component.literal("* ").append(name).withStyle(ChatFormatting.YELLOW);
        else if (held)
            label = Component.literal("! ").append(name).withStyle(ChatFormatting.LIGHT_PURPLE);
        else
            label = name.withStyle(available || !model.canEdit(key) ? ChatFormatting.WHITE : ChatFormatting.GRAY);
        reset.active = available && model.isNonDefault(key);
        details = details(words);
        MutableComponent joined = Component.empty();
        for (int i = 0; i < details.size(); i++)
            joined.append(i == 0 ? Component.empty() : Component.literal("\n")).append(details.get(i));
        tooltip = textRenderer.split(joined, 240);
    }

    /**
     * name, description, current effect, warnings, dependency, default and format
     */
    private List<Component> details(List<String> words) {
        Option option = ETConfigSchema.option(key);
        List<Component> lines = new ArrayList<>();
        lines.add(optionName(key).withStyle(ChatFormatting.YELLOW));
        lines.add(highlighted(translated(option.description()), words));
        ETConfigPreview.Hint preview = ETConfigPreview.effect(key, model::displayedValue);
        if (preview != null) {
            lines.add(Component.empty());
            lines.add(uiText("preview." + preview.id(), preview.arguments().toArray()).withStyle(ChatFormatting.AQUA));
        }
        if (ETConfig.compatOverrides().containsKey(key)) {
            lines.add(Component.empty());
            lines.add(uiText("state.blocked").withStyle(ChatFormatting.RED));
        } else if (screen.restartRequired(key)) {
            lines.add(Component.empty());
            lines.add(uiText("state.restart").withStyle(ChatFormatting.LIGHT_PURPLE));
        } else if (key.equals("mod_enabled") && ETConfig.worldSettings() && !ETConfig.startupEnabled()) {
            lines.add(Component.empty());
            lines.add(uiText("state.startup_off").withStyle(ChatFormatting.LIGHT_PURPLE));
        }
        lines.add(Component.empty());
        if (child)
            lines.add(uiText("dependency", optionName(parent)).withStyle(ChatFormatting.GRAY));
        lines.add(uiText("tooltip.default", valueText(key, option.defaultValue())).withStyle(ChatFormatting.GRAY));
        if (editor instanceof EditBox)
            lines.add(uiText("tooltip.expected", ETConfigSchema.expected(key)).withStyle(ChatFormatting.GRAY));
        return lines;
    }

    /** paragraphs for the description panel */
    List<Component> details() {
        return details;
    }

    /**
     * draw the name with its group connector, position the widgets and show the
     * tooltip
     */
    @Override
    public void extractContent(GuiGraphicsExtractor context, int mouseX, int mouseY, boolean hovered, float delta) {
        int x = getX();
        int y = getContentY();
        int rowWidth = getWidth();
        int indent = linked ? 12 : 0;
        int labelWidth = rowWidth - editor.getWidth() - RESET_WIDTH - 8;
        if (linked) {
            context.fill(x + 3, y - 4, x + 4, last ? y + 10 : y + 20, 0xFF808080);
            context.fill(x + 4, y + 9, x + 9, y + 10, 0xFF808080);
        }
        context.text(textRenderer, Language.getInstance().getVisualOrder(fit(label, labelWidth - indent)), x + indent,
            y + 6, 0xFFFFFFFF);
        if (hovered && mouseX < x + labelWidth && !screen.hasPanel())
            context.setTooltipForNextFrame(tooltip, mouseX, mouseY);
        editor.setPosition(x + rowWidth - RESET_WIDTH - 4 - editor.getWidth(), y);
        reset.setPosition(x + rowWidth - RESET_WIDTH, y);
        editor.extractRenderState(context, mouseX, mouseY, delta);
        reset.extractRenderState(context, mouseX, mouseY, delta);
    }

    /** trims a label to a width and ends it with an ellipsis when it doesn't fit */
    private FormattedText fit(Component text, int maxWidth) {
        if (textRenderer.width(text) <= maxWidth)
            return text;
        return FormattedText.composite(textRenderer.substrByWidth(text, maxWidth - textRenderer.width("...")),
            FormattedText.of("...", text.getStyle()));
    }

    /** the row widgets */
    @Override
    public List<? extends GuiEventListener> children() {
        return widgets;
    }

    /** the row widgets */
    @Override
    public List<? extends NarratableEntry> narratables() {
        return widgets;
    }

    /**
     * slider over a short number range, stepping by 1 for whole numbers and 0.01
     * for decimals
     */
    private final class OptionSlider extends AbstractSliderButton {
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
        public boolean keyPressed(KeyEvent input) {
            if (!input.isLeft() && !input.isRight())
                return super.keyPressed(input);
            long steps = Math.round(value * span / unit) + (input.isLeft() ? -1 : 1);
            value = Math.clamp(steps * unit / span, 0, 1);
            updateMessage();
            applyValue();
            return true;
        }

        /** option name followed by the value */
        @Override
        protected MutableComponent createNarrationMessage() {
            return optionName(key).append(": ").append(getMessage());
        }
    }
}
