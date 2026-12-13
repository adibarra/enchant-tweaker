package com.adibarra.enchanttweaker.client;

import static com.adibarra.enchanttweaker.client.ETConfigText.categoryName;
import static com.adibarra.enchanttweaker.client.ETConfigText.optionName;
import static com.adibarra.enchanttweaker.client.ETConfigText.uiText;
import static com.adibarra.enchanttweaker.client.ETConfigText.valueText;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import com.adibarra.enchanttweaker.ETConfigSchema;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel.Change;

/** previews a reset patch and applies it to the draft on confirmation */
@Environment(EnvType.CLIENT)
final class ETConfigPatchScreen extends Screen {

    private final ETConfigScreen root;
    private final Map<String, String> patch;
    private ETConfigTextList preview;
    private ButtonWidget confirm;
    private Text countLabel;

    /**
     * create a patch preview
     *
     * @param root
     *            the config screen whose draft is patched and which is shown after
     *            closing
     * @param title
     *            the screen title
     * @param patch
     *            the editable keys and valid values to apply
     */
    ETConfigPatchScreen(ETConfigScreen root, Text title, Map<String, String> patch) {
        super(title);
        this.root = root;
        this.patch = patch;
    }

    /**
     * build the preview list and buttons, keeping the list scroll across resizes
     */
    @Override
    protected void init() {
        int contentWidth = ETConfigScreen.boundedContentWidth(width);
        int left = (width - contentWidth) / 2;
        if (preview == null)
            preview = new ETConfigTextList(client, left, 36, contentWidth, Math.max(24, height - 72));
        else
            preview.setDimensionsAndPosition(contentWidth, Math.max(24, height - 72), left, 36);
        addDrawableChild(preview);
        int buttonWidth = (contentWidth - 4) / 2;
        addDrawableChild(ButtonWidget.builder(uiText("cancel"), button -> close())
            .dimensions(left, height - 28, buttonWidth, 20).build());
        confirm = addDrawableChild(ButtonWidget.builder(uiText("bulk.confirm"), button -> {
            root.model.applyPatch(patch);
            client.setScreen(root);
        }).dimensions(left + buttonWidth + 4, height - 28, buttonWidth, 20).build());
        updatePreview();
    }

    /**
     * rebuild the change list, confirm state and change count from the current
     * draft
     */
    private void updatePreview() {
        List<Change> changes = root.model.previewPatch(patch);
        preview.setParagraphs(changeLines(changes));
        confirm.active = !changes.isEmpty();
        countLabel = changes.size() == 1 ? uiText("bulk.count.one") : uiText("bulk.count", changes.size());
    }

    /**
     * one line per change with the old value in grey and the new one in green
     *
     * @param changes
     *            the changes to list
     * @return the lines, or a single note when there is nothing to change
     */
    static List<Text> changeLines(List<Change> changes) {
        if (changes.isEmpty())
            return List.of(uiText("bulk.empty").formatted(Formatting.GRAY));
        return changes.stream()
            .<Text>map(change -> uiText("bulk.change", optionName(change.key()),
                valueText(change.key(), change.before()).copy().formatted(Formatting.GRAY),
                valueText(change.key(), change.after()).copy().formatted(Formatting.GREEN)))
            .toList();
    }

    /** start on the preview list so it can be scrolled and read */
    @Override
    protected void setInitialFocus() {
        setInitialFocus(preview);
    }

    /** refresh the preview when the config changes */
    @Override
    public void tick() {
        if (root.sync())
            updatePreview();
    }

    /** return to the previous screen without applying */
    @Override
    public void close() {
        client.setScreen(root);
    }

    /** draw the title and change count over the widgets */
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 8, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, countLabel, width / 2, 22, 0xA0A0A0);
    }
}
