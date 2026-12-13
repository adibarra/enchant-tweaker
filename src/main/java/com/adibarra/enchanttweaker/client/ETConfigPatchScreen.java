package com.adibarra.enchanttweaker.client;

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
import com.adibarra.enchanttweaker.config.ETConfigScreenModel;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel.Change;

/** previews a bulk patch and applies it to the draft on confirmation */
@Environment(EnvType.CLIENT)
final class ETConfigPatchScreen extends Screen {

    private final ETConfigScreen root;
    private final Screen back;
    private final ETConfigScreenModel model;
    private final Text description;
    private final Map<String, String> patch;
    private ETConfigTextList preview;
    private ButtonWidget confirm;
    private Text countLabel;
    private long revision;

    /**
     * create a patch preview
     *
     * @param root
     *            the config screen shown after confirming
     * @param back
     *            the screen shown after cancelling
     * @param model
     *            the draft model to patch
     * @param title
     *            the screen title
     * @param description
     *            the first paragraph of the preview
     * @param patch
     *            the keys and values to apply
     */
    ETConfigPatchScreen(ETConfigScreen root, Screen back, ETConfigScreenModel model, Text title, Text description,
        Map<String, String> patch) {
        super(title);
        this.root = root;
        this.back = back;
        this.model = model;
        this.description = description;
        this.patch = patch;
    }
    /** reload the model and build the preview list and buttons */

    @Override
    protected void init() {
        revision = ETConfigScreen.reload(model, client);
        int contentWidth = ETConfigScreen.boundedContentWidth(width);
        int left = (width - contentWidth) / 2;
        if (preview == null)
            preview = new ETConfigTextList(client, left, 48, contentWidth, Math.max(24, height - 86));
        else
            preview.setDimensionsAndPosition(contentWidth, Math.max(24, height - 86), left, 48);
        addDrawableChild(preview);
        int buttonWidth = (contentWidth - 4) / 2;
        addDrawableChild(ButtonWidget.builder(ETConfigScreen.uiText("cancel", "Cancel"), button -> close())
            .dimensions(left, height - 28, buttonWidth, 20).build());
        confirm = addDrawableChild(
            ButtonWidget.builder(ETConfigScreen.uiText("bulk.confirm", "Use Pending Changes"), button -> {
                revision = ETConfigScreen.reload(model, client);
                if (model.applyPatch(patch))
                    client.setScreen(root);
                else
                    updatePreview();
            }).dimensions(left + buttonWidth + 4, height - 28, buttonWidth, 20).build());
        updatePreview();
        setInitialFocus(preview);
    }

    /**
     * rebuild the change list, confirm state and change count from the current
     * draft
     */
    private void updatePreview() {
        List<Change> changes = model.canApplyPatch(patch) ? model.previewPatch(patch) : null;
        List<Text> paragraphs = new ArrayList<>();
        paragraphs.add(description);
        paragraphs.add(ETConfigScreen.uiText("bulk.pending",
            "Confirming edits the draft only. Save & Done is still required. Unlisted settings and the master switch are left unchanged unless listed below.")
            .formatted(Formatting.YELLOW));
        paragraphs.add(Text.empty());
        if (changes == null) {
            paragraphs.add(ETConfigScreen
                .uiText("bulk.unavailable",
                    "This patch contains settings that are now read-only. Leave the world before applying it.")
                .formatted(Formatting.RED));
        } else if (changes.isEmpty()) {
            paragraphs.add(
                ETConfigScreen.uiText("bulk.empty", "No changes. This draft already matches the requested values."));
        } else {
            for (Change change : changes) {
                paragraphs.add(ETConfigScreen.uiText("bulk.option", "%s / %s",
                    ETConfigScreen.categoryName(ETConfigSchema.categoryOf(change.key())),
                    ETConfigScreen.optionName(change.key())).formatted(Formatting.AQUA));
                paragraphs.add(ETConfigScreen.uiText("bulk.before", "Before: %s",
                    ETConfigScreen.valueText(change.key(), change.before())));
                paragraphs.add(ETConfigScreen
                    .uiText("bulk.after", "After: %s", ETConfigScreen.valueText(change.key(), change.after()))
                    .formatted(Formatting.GREEN));
                paragraphs.add(Text.empty());
            }
        }
        preview.setParagraphs(paragraphs);
        int changeCount = changes == null ? 0 : changes.size();
        confirm.active = changeCount > 0;
        countLabel = ETConfigScreen.uiText("bulk.count", "%s settings will change. Review the full list below.",
            changeCount);
    }
    /** refresh the preview when the config or world state changes */

    @Override
    public void tick() {
        super.tick();
        if (ETConfigScreen.isStale(revision, model, client)) {
            revision = ETConfigScreen.reload(model, client);
            updatePreview();
        }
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
