package com.adibarra.enchanttweaker.client;

import static com.adibarra.enchanttweaker.client.ETConfigText.uiText;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.Tooltip;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import com.adibarra.enchanttweaker.config.ETConfigPreset;

/** lists the optional presets, each opening a patch preview */
@Environment(EnvType.CLIENT)
final class ETConfigPresetScreen extends Screen {
    private final ETConfigScreen root;
    private final Text caption = uiText("presets.choose");

    /**
     * create the preset list
     *
     * @param root
     *            the config screen whose draft the presets patch
     */
    ETConfigPresetScreen(ETConfigScreen root) {
        super(uiText("presets.title"));
        this.root = root;
    }

    /** add one button per preset plus cancel */
    @Override
    protected void init() {
        int contentWidth = Math.min(460, ETConfigScreen.boundedContentWidth(width));
        int left = (width - contentWidth) / 2;
        int y = 58;
        for (ETConfigPreset preset : ETConfigPreset.values()) {
            Text name = uiText("preset." + preset.id() + ".name");
            Text description = uiText("preset." + preset.id() + ".description");
            addDrawableChild(
                ButtonWidget
                    .builder(name,
                        pressed -> client
                            .setScreen(new ETConfigPatchScreen(root, this, name, description, preset.patch())))
                    .dimensions(left, y, contentWidth, 20).tooltip(Tooltip.of(description))
                    .narrationSupplier(supplier -> name.copy().append(". ").append(description)).build());
            y += 28;
        }
        addDrawableChild(ButtonWidget.builder(uiText("cancel"), button -> close())
            .dimensions(left, height - 28, contentWidth, 20).build());
    }

    /** keep focus on the chosen preset when returning from its preview */
    @Override
    protected void clearAndInit() {
        int focused = children().indexOf(getFocused());
        super.clearAndInit();
        if (focused >= 0)
            setInitialFocus(children().get(focused));
    }

    /** return to the config screen */
    @Override
    public void close() {
        client.setScreen(root);
    }

    /** draw the title and caption over the widgets */
    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 16, 0xFFFFFF);
        context.drawCenteredTextWithShadow(textRenderer, caption, width / 2, 36, 0xA0A0A0);
    }
}
