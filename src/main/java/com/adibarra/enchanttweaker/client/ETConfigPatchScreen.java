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

/** previews a bulk patch and applies it to the draft on confirmation */
@Environment(EnvType.CLIENT)
final class ETConfigPatchScreen extends Screen {

    private final ETConfigScreen root;
    private final Screen back;
    private final Text description;
    private final Map<String, String> patch;
    private ETConfigTextList preview;
    private ButtonWidget confirm;
    private Text countLabel;

    /**
     * create a patch preview
     *
     * @param root
     *            the config screen whose draft is patched and which is shown after
     *            confirming
     * @param back
     *            the screen shown after cancelling
     * @param title
     *            the screen title
     * @param description
     *            the first paragraph of the preview
     * @param patch
     *            the editable keys and valid values to apply
     */
    ETConfigPatchScreen(ETConfigScreen root, Screen back, Text title, Text description, Map<String, String> patch) {
        super(title);
        this.root = root;
        this.back = back;
        this.description = description;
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
            preview = new ETConfigTextList(client, left, 48, contentWidth, Math.max(24, height - 86));
        else
            preview.setDimensionsAndPosition(contentWidth, Math.max(24, height - 86), left, 48);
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
        List<Text> paragraphs = new ArrayList<>();
        paragraphs.add(description);
        paragraphs.add(uiText("bulk.pending").formatted(Formatting.YELLOW));
        paragraphs.add(Text.empty());
        if (changes.isEmpty())
            paragraphs.add(uiText("bulk.empty"));
        for (Change change : changes) {
            paragraphs.add(
                uiText("bulk.option", categoryName(ETConfigSchema.categoryOf(change.key())), optionName(change.key()))
                    .formatted(Formatting.AQUA));
            paragraphs.add(uiText("bulk.before", valueText(change.key(), change.before())));
            paragraphs.add(uiText("bulk.after", valueText(change.key(), change.after())).formatted(Formatting.GREEN));
            paragraphs.add(Text.empty());
        }
        preview.setParagraphs(paragraphs);
        confirm.active = !changes.isEmpty();
        countLabel = uiText("bulk.count", changes.size());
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
        client.setScreen(back);
    }

    /** draw the title and change count over the widgets */
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, countLabel, width / 2, 30, 0xA0A0A0);
    }
}
