package com.adibarra.enchanttweaker.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import org.lwjgl.glfw.GLFW;

import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.config.ETConfigPreview;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel;

/** edits or inspects a single option */
@Environment(EnvType.CLIENT)
final class ETConfigValueScreen extends Screen {

    private final ETConfigScreen parent;
    private final ETConfigScreenModel model;
    private final String key;
    private TextFieldWidget input;
    private ButtonWidget applyButton;
    private ButtonWidget resetButton;
    private ETConfigTextList details;
    private long revision;
    private boolean editable;
    private String pendingInput;
    private String caption;
    private int focusIndex;

    /**
     * create an editor for one option
     *
     * @param parent
     *            the config screen to return to
     * @param model
     *            the draft model to edit
     * @param key
     *            the option key
     */
    ETConfigValueScreen(ETConfigScreen parent, ETConfigScreenModel model, String key) {
        super(ETConfigScreen.uiText("edit.title", "Edit / Inspect %s", ETConfigScreen.optionName(key)));
        this.parent = parent;
        this.model = model;
        this.key = key;
        pendingInput = model.value(key);
    }
    /**
     * build the input, details and buttons, restoring focus to an enabled widget
     */

    @Override
    protected void init() {
        int contentWidth = ETConfigScreen.boundedContentWidth(width);
        int left = (width - contentWidth) / 2;
        if (input == null) {
            input = new TextFieldWidget(textRenderer, left, 40, contentWidth, 20,
                ETConfigScreen.uiText("edit.narration", "Value for %s", ETConfigScreen.optionName(key)));
            input.setMaxLength(ETConfigScreen.MAX_VALUE_LENGTH);
            input.setChangedListener(value -> {
                if (editable)
                    pendingInput = value;
                updateDetails();
            });
            details = new ETConfigTextList(client, left, 82, contentWidth, Math.max(24, height - 118));
        } else {
            input.setDimensionsAndPosition(contentWidth, 20, left, 40);
            details.setDimensionsAndPosition(contentWidth, Math.max(24, height - 118), left, 82);
        }
        addDrawableChild(input);
        addDrawableChild(details);

        int buttonWidth = (contentWidth - 8) / 3;
        addDrawableChild(ButtonWidget.builder(ETConfigScreen.uiText("cancel", "Cancel"), button -> close())
            .dimensions(left, height - 28, buttonWidth, 20).build());
        resetButton = addDrawableChild(ButtonWidget
            .builder(ETConfigScreen.uiText("default", "Default"),
                button -> input.setText(ETConfigSchema.defaultOf(key)))
            .dimensions(left + buttonWidth + 4, height - 28, buttonWidth, 20).build());
        applyButton = addDrawableChild(
            ButtonWidget.builder(ETConfigScreen.uiText("edit.accept", "Keep Edit"), button -> apply())
                .dimensions(left + 2 * (buttonWidth + 4), height - 28, buttonWidth, 20)
                .tooltip(Tooltip
                    .of(ETConfigScreen.uiText("edit.pending", "Keeps this value in your draft. Nothing is saved yet.")))
                .build());
        refreshAuthority();
        updateDetails();
        Element focused = children().get(focusIndex);
        if (focused == input && !editable || focused instanceof ButtonWidget button && !button.active)
            focused = details;
        setInitialFocus(focused);
    }

    /**
     * refresh button state, input color, caption and details for the current input
     */
    private void updateDetails() {
        boolean valid = ETConfigSchema.normalizeValue(key, input.getText()) != null;
        applyButton.active = editable && valid;
        resetButton.active = editable;
        input.setEditableColor(valid ? TextFieldWidget.DEFAULT_EDITABLE_COLOR : 0xFF5555);
        Text hint = editable
            ? ETConfigScreen.uiText("edit.pending", "Keeps this value in your draft. Nothing is saved yet.")
            : ETConfigScreen.uiText("edit.remote",
                "This shows the value in effect. Your own saved setting is unchanged.");
        caption = textRenderer.trimToWidth(hint.getString(), ETConfigScreen.boundedContentWidth(width));
        List<Text> paragraphs = new ArrayList<>();
        if (!editable) {
            paragraphs.add(ETConfigScreen
                .uiText("state.read_only",
                    "You can't edit this while in a world. Use server commands to change gameplay settings.")
                .formatted(Formatting.YELLOW));
        } else if (!valid) {
            paragraphs.add(ETConfigScreen.uiText("edit.invalid", "Enter %s", ETConfigSchema.expected(key))
                .formatted(Formatting.RED));
        } else {
            ETConfigPreview.Hint preview = ETConfigPreview.effect(key,
                other -> other.equals(key) ? input.getText() : model.value(other));
            if (preview != null) {
                paragraphs
                    .add(ETConfigScreen.uiText("preview.input", "Preview of this input, if the feature is active:")
                        .formatted(Formatting.AQUA));
                paragraphs.add(ETConfigScreen.previewText(preview));
                paragraphs.add(Text.empty());
            }
        }
        paragraphs.addAll(parent.optionDetails(key));
        details.setParagraphs(paragraphs);
    }

    /** store the input as a draft and return to the config screen when valid */
    private void apply() {
        refreshAuthority();
        if (model.setValue(key, input.getText()))
            client.setScreen(parent);
    }
    /** refresh when the config or world state changes */

    @Override
    public void tick() {
        super.tick();
        if (ETConfigScreen.isStale(revision, model, client)) {
            refreshAuthority();
            updateDetails();
        }
    }

    /**
     * reload the model and update editability. untouched input follows the reloaded
     * draft, read-only keys show the effective value
     */
    private void refreshAuthority() {
        String previousDraft = model.value(key);
        revision = ETConfigScreen.reload(model, client);
        if (Objects.equals(pendingInput, previousDraft))
            pendingInput = model.value(key);
        editable = model.canEdit(key);
        input.setEditable(editable);
        String displayedInput = editable ? pendingInput : model.effectiveValue(key);
        if (!Objects.equals(input.getText(), displayedInput))
            input.setText(displayedInput);
    }
    /** remember the focused child before widgets are rebuilt */

    @Override
    public void resize(MinecraftClient client, int width, int height) {
        int index = children().indexOf(getFocused());
        if (index >= 0)
            focusIndex = index;
        super.resize(client, width, height);
    }
    /** apply on enter while the input is focused and valid */

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if ((keyCode == GLFW.GLFW_KEY_ENTER || keyCode == GLFW.GLFW_KEY_KP_ENTER) && input.isFocused()
            && applyButton.active) {
            apply();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    /** return to the config screen without applying */

    @Override
    public void close() {
        client.setScreen(parent);
    }
    /** draw the title and caption over the widgets */

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, caption, width / 2, 68, 0xA0A0A0);
    }
}
