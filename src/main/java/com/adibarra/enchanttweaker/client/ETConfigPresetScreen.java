package com.adibarra.enchanttweaker.client;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import com.adibarra.enchanttweaker.config.ETConfigPreset;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel;

/** lists the optional presets, each opening a patch preview */
@Environment(EnvType.CLIENT)
final class ETConfigPresetScreen extends Screen {

    private final ETConfigScreen parent;
    private final ETConfigScreenModel model;
    private final Text caption = ETConfigScreen.uiText("presets.choose",
        "Choose a patch to preview. Nothing changes yet.");
    private ETConfigPreset selected;

    /**
     * create the preset list
     *
     * @param parent
     *            the config screen to return to
     * @param model
     *            the draft model the presets patch
     */
    ETConfigPresetScreen(ETConfigScreen parent, ETConfigScreenModel model) {
        super(ETConfigScreen.uiText("presets.title", "Choose an Optional Preset"));
        this.parent = parent;
        this.model = model;
    }
    /**
     * add one button per preset, disabled when its patch cannot apply, plus cancel
     */

    @Override
    protected void init() {
        int contentWidth = Math.min(460, ETConfigScreen.boundedContentWidth(width));
        int left = (width - contentWidth) / 2;
        int y = 58;
        for (ETConfigPreset preset : ETConfigPreset.values()) {
            Text name = ETConfigScreen.uiText("preset." + preset.id() + ".name", preset.displayName());
            Text description = ETConfigScreen.uiText("preset." + preset.id() + ".description", preset.description());
            ButtonWidget button = addDrawableChild(ButtonWidget.builder(name, pressed -> {
                selected = preset;
                client.setScreen(new ETConfigPatchScreen(parent, this, model, name, description, preset.patch()));
            }).dimensions(left, y, contentWidth, 20).tooltip(Tooltip.of(description))
                .narrationSupplier(supplier -> name.copy().append(". ").append(description)).build());
            button.active = model.canApplyPatch(preset.patch());
            if (selected == preset)
                setInitialFocus(button);
            y += 28;
        }
        addDrawableChild(ButtonWidget.builder(ETConfigScreen.uiText("cancel", "Cancel"), button -> close())
            .dimensions(left, height - 28, contentWidth, 20).build());
    }
    /** return to the config screen */

    @Override
    public void close() {
        client.setScreen(parent);
    }
    /** draw the title and caption over the widgets */

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 16, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, caption, width / 2, 36, 0xA0A0A0);
    }
}
