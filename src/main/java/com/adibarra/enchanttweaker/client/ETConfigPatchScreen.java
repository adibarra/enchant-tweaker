package com.adibarra.enchanttweaker.client;

import static com.adibarra.enchanttweaker.client.ETConfigText.optionName;
import static com.adibarra.enchanttweaker.client.ETConfigText.uiText;
import static com.adibarra.enchanttweaker.client.ETConfigText.valueText;

import java.util.List;
import java.util.Map;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import com.adibarra.enchanttweaker.config.ETConfigScreenModel.Change;

/** previews a reset patch and applies it to the draft on confirmation */
@Environment(EnvType.CLIENT)
final class ETConfigPatchScreen extends Screen {

    private final ETConfigScreen root;
    private final Map<String, String> patch;
    private ETConfigTextList preview;
    private Button confirm;
    private Component countLabel;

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
    ETConfigPatchScreen(ETConfigScreen root, Component title, Map<String, String> patch) {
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
            preview = new ETConfigTextList(minecraft, left, 36, contentWidth, Math.max(24, height - 72));
        else
            preview.setRectangle(contentWidth, Math.max(24, height - 72), left, 36);
        addRenderableWidget(preview);
        int buttonWidth = (contentWidth - 4) / 2;
        addRenderableWidget(
            Button.builder(uiText("cancel"), button -> onClose()).bounds(left, height - 28, buttonWidth, 20).build());
        confirm = addRenderableWidget(Button.builder(uiText("bulk.confirm"), button -> {
            root.model.applyPatch(patch);
            minecraft.setScreen(root);
        }).bounds(left + buttonWidth + 4, height - 28, buttonWidth, 20).build());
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
    static List<Component> changeLines(List<Change> changes) {
        if (changes.isEmpty())
            return List.of(uiText("bulk.empty").withStyle(ChatFormatting.GRAY));
        return changes.stream()
            .<Component>map(change -> uiText("bulk.change", optionName(change.key()),
                valueText(change.key(), change.before()).copy().withStyle(ChatFormatting.GRAY),
                valueText(change.key(), change.after()).copy().withStyle(ChatFormatting.GREEN)))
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
    public void onClose() {
        minecraft.setScreen(root);
    }

    /** draw the title and change count over the widgets */
    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractRenderState(context, mouseX, mouseY, delta);
        context.centeredText(font, title, width / 2, 8, 0xFFFFFFFF);
        context.centeredText(font, countLabel, width / 2, 22, 0xFFA0A0A0);
    }
}
