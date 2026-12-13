package com.adibarra.enchanttweaker.client;

import static com.adibarra.enchanttweaker.client.ETConfigText.categoryName;
import static com.adibarra.enchanttweaker.client.ETConfigText.optionName;
import static com.adibarra.enchanttweaker.client.ETConfigText.sourceName;
import static com.adibarra.enchanttweaker.client.ETConfigText.uiText;
import static com.adibarra.enchanttweaker.client.ETConfigText.valueText;

import java.util.ArrayList;
import java.util.List;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.ETConfigSchema.Option;
import com.adibarra.enchanttweaker.config.ETConfigPreview;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel;

/** edits or inspects a single option */
@Environment(EnvType.CLIENT)
final class ETConfigValueScreen extends Screen {
    private static final int MAX_VALUE_LENGTH = 4096;

    private final ETConfigScreen root;
    private final ETConfigScreenModel model;
    private final String key;
    private final boolean editable;
    private TextFieldWidget input;
    private ETConfigTextList details;
    private ButtonWidget apply;
    private String caption;

    /**
     * create an editor for one option
     *
     * @param root
     *            the config screen whose draft is edited
     * @param key
     *            the option key
     */
    ETConfigValueScreen(ETConfigScreen root, String key) {
        super(uiText("edit.title", optionName(key)));
        this.root = root;
        this.model = root.model;
        this.key = key;
        this.editable = model.canEdit(key);
    }

    /**
     * build the widgets, keeping the typed input and details scroll across resizes
     */
    @Override
    protected void init() {
        int contentWidth = ETConfigScreen.boundedContentWidth(width);
        int left = (width - contentWidth) / 2;
        if (input == null) {
            input = new TextFieldWidget(textRenderer, left, 40, contentWidth, 20,
                uiText("edit.narration", optionName(key)));
            input.setMaxLength(MAX_VALUE_LENGTH);
            input.setText(model.displayedValue(key));
            input.setEditable(editable);
            input.setChangedListener(value -> updateDetails());
            details = new ETConfigTextList(client, left, 82, contentWidth, Math.max(24, height - 118));
        } else {
            input.setDimensionsAndPosition(contentWidth, 20, left, 40);
            details.setDimensionsAndPosition(contentWidth, Math.max(24, height - 118), left, 82);
        }
        addDrawableChild(input);
        addDrawableChild(details);

        int buttonWidth = (contentWidth - 8) / 3;
        addDrawableChild(ButtonWidget.builder(uiText("cancel"), button -> close())
            .dimensions(left, height - 28, buttonWidth, 20).build());
        addDrawableChild(ButtonWidget.builder(uiText("default"), button -> input.setText(ETConfigSchema.defaultOf(key)))
            .dimensions(left + buttonWidth + 4, height - 28, buttonWidth, 20).build()).active = editable;
        apply = addDrawableChild(ButtonWidget.builder(uiText("edit.accept"), button -> apply())
            .dimensions(left + 2 * (buttonWidth + 4), height - 28, buttonWidth, 20)
            .tooltip(Tooltip.of(uiText("edit.pending"))).build());
        caption = textRenderer.trimToWidth(uiText(editable ? "edit.pending" : "edit.remote").getString(), contentWidth);
        updateDetails();
    }

    /** refresh the apply button, input color and details for the current input */
    private void updateDetails() {
        String text = input.getText();
        boolean valid = ETConfigSchema.normalizeValue(key, text) != null;
        apply.active = editable && valid;
        input.setEditableColor(valid ? TextFieldWidget.DEFAULT_EDITABLE_COLOR : 0xFF5555);
        List<Text> lines = new ArrayList<>();
        if (editable && !valid) {
            lines.add(uiText("edit.invalid", ETConfigSchema.expected(key)).formatted(Formatting.RED));
        } else {
            ETConfigPreview.Hint preview = ETConfigPreview.effect(key,
                editable ? (other -> other.equals(key) ? text : model.value(other)) : model::effectiveValue);
            if (preview != null) {
                lines.add(uiText(editable ? "preview.input" : "preview.effective").formatted(Formatting.AQUA));
                lines.add(uiText("preview." + preview.id(), preview.arguments().toArray()));
            }
        }
        if (!lines.isEmpty())
            lines.add(Text.empty());
        addOptionDetails(lines);
        details.setParagraphs(lines);
    }

    /** describe the option with its values, source and dependencies */
    private void addOptionDetails(List<Text> lines) {
        Option option = ETConfigSchema.option(key);
        Text startup = valueText("mod_enabled", Boolean.toString(ETConfig.startupEnabled()));
        lines.add(optionName(key).formatted(Formatting.YELLOW));
        lines.add(categoryName(option.category()).formatted(Formatting.GRAY));
        lines.add(uiText("tooltip.key", key).formatted(Formatting.DARK_GRAY));
        lines.add(Text.literal(option.description()));
        lines.add(Text.empty());
        lines.add(uiText("state.saved", valueText(key, model.savedValue(key))));
        lines.add(uiText("state.draft", valueText(key, model.value(key))));
        lines.add(uiText("state.effective", valueText(key, model.effectiveValue(key))));
        lines.add(uiText("state.source", sourceName(key)).formatted(Formatting.AQUA));
        if (!editable)
            lines.add(uiText("state.read_only").formatted(Formatting.YELLOW));
        String reason = ETConfig.reason(key);
        if (!reason.isEmpty())
            lines.add(uiText("state.reason", reason).formatted(Formatting.YELLOW));
        if (ETConfig.compatOverrides().containsKey(key))
            lines.add(uiText("state.blocked").formatted(Formatting.RED));
        if (option.restartRequired())
            lines.add(uiText("state.restart", startup).formatted(Formatting.LIGHT_PURPLE));
        String parentKey = option.parentKey();
        if (parentKey != null && ETConfigSchema.isClientLocal(key) && parentKey.equals("mod_enabled"))
            lines.add(uiText("dependency.startup", startup).formatted(Formatting.GRAY));
        else if (parentKey != null)
            lines.add(uiText("dependency", optionName(parentKey), valueText(parentKey, model.effectiveValue(parentKey)))
                .formatted(Formatting.GRAY));
        String overriddenBy = option.overriddenBy();
        if (overriddenBy != null)
            lines.add(uiText("override", optionName(overriddenBy),
                valueText(overriddenBy, model.effectiveValue(overriddenBy))).formatted(Formatting.GRAY));
        lines.add(uiText("tooltip.expected", ETConfigSchema.expected(key)));
        lines.add(uiText("tooltip.default", valueText(key, option.defaultValue())));
        if (option.unit() != null)
            lines.add(uiText("tooltip.unit", option.unit()));
    }

    /** store the input as a draft and return to the config screen */
    private void apply() {
        model.setValue(key, input.getText());
        client.setScreen(root);
    }

    /** reload on config changes, moving untouched input to the reloaded value */
    @Override
    public void tick() {
        String before = model.displayedValue(key);
        if (!root.sync())
            return;
        String after = model.displayedValue(key);
        if (input.getText().equals(before) && !after.equals(before))
            input.setText(after);
        else
            updateDetails();
    }

    /** start in the input, or in the details when the option is read-only */
    @Override
    protected void setInitialFocus() {
        setInitialFocus(editable ? input : details);
    }

    /** keep focus on the same widget across resizes */
    @Override
    protected void clearAndInit() {
        int focused = children().indexOf(getFocused());
        super.clearAndInit();
        if (focused >= 0)
            setInitialFocus(children().get(focused));
    }

    /** apply on enter while the input is focused and valid */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) && input.isFocused()
            && apply.active) {
            apply();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** return to the config screen without applying */
    @Override
    public void close() {
        client.setScreen(root);
    }

    /** draw the title and caption over the widgets */
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, caption, width / 2, 68, 0xA0A0A0);
    }
}
