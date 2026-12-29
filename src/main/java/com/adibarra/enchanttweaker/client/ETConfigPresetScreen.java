package com.adibarra.enchanttweaker.client;

import static com.adibarra.enchanttweaker.client.ETConfigText.uiText;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.tabs.Tab;
import net.minecraft.client.gui.components.tabs.TabManager;
import net.minecraft.client.gui.components.tabs.TabNavigationBar;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

import com.adibarra.enchanttweaker.config.ETConfigPreset;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel.Change;

/** one tab per preset showing its description and the changes it would make */
@Environment(EnvType.CLIENT)
final class ETConfigPresetScreen extends Screen {
    private final ETConfigScreen root;
    private ETConfigPreset selected = ETConfigPreset.values()[0];
    private TabNavigationBar tabs;
    private ETConfigTextList preview;
    private Button apply;

    /** a preset tab without widgets of its own */
    private record PresetTab(ETConfigPreset preset) implements Tab {
        /** the preset name */
        @Override
        public Component getTabTitle() {
            return uiText("preset." + preset.id() + ".name");
        }

        /** narrators need no hint beyond the title */
        @Override
        public Component getTabExtraNarration() {
            return Component.empty();
        }

        /** the preview list is shared by every tab */
        @Override
        public void visitChildren(Consumer<AbstractWidget> consumer) {
        }

        /** nothing to lay out */
        @Override
        public void doLayout(ScreenRectangle tabArea) {
        }
    }

    /**
     * create the preset screen
     *
     * @param root
     *            the config screen whose draft the presets patch
     */
    ETConfigPresetScreen(ETConfigScreen root) {
        super(uiText("presets.title"));
        this.root = root;
    }

    /** build the preset tabs, the preview and the buttons */
    @Override
    protected void init() {
        int contentWidth = ETConfigScreen.boundedContentWidth(width);
        int left = (width - contentWidth) / 2;
        TabManager manager = new TabManager(widget -> {
        }, widget -> {
        }) {
            @Override
            public void setCurrentTab(Tab tab, boolean clickSound) {
                super.setCurrentTab(tab, clickSound);
                ETConfigPreset preset = ((PresetTab) tab).preset();
                if (preset != selected) {
                    selected = preset;
                    updatePreview();
                    preview.setScrollAmount(0);
                }
            }
        };
        tabs = addRenderableWidget(TabNavigationBar.builder(manager, width)
            .addTabs(Arrays.stream(ETConfigPreset.values()).map(PresetTab::new).toArray(Tab[]::new)).build());
        preview = addRenderableWidget(
            new ETConfigTextList(minecraft, left, 30, contentWidth, Math.max(24, height - 64)));
        int half = (contentWidth - 4) / 2;
        addRenderableWidget(
            Button.builder(uiText("cancel"), button -> onClose()).bounds(left, height - 28, half, 20).build());
        apply = addRenderableWidget(Button.builder(uiText("bulk.confirm"), button -> {
            root.model.applyPatch(selected.patch());
            minecraft.setScreen(root);
        }).bounds(left + half + 4, height - 28, half, 20).build());
        tabs.selectTab(selected.ordinal(), false);
        tabs.arrangeElements();
        updatePreview();
    }

    /** show the description and the change list for the selected preset */
    private void updatePreview() {
        List<Change> changes = root.model.previewPatch(selected.patch());
        List<Component> paragraphs = new ArrayList<>();
        paragraphs.add(uiText("preset." + selected.id() + ".description"));
        paragraphs.add(Component.empty());
        paragraphs.addAll(ETConfigPatchScreen.changeLines(changes));
        preview.setParagraphs(paragraphs);
        apply.active = !changes.isEmpty();
    }

    /** ctrl+tab and ctrl+number switch presets */
    @Override
    public boolean keyPressed(KeyEvent input) {
        return tabs.keyPressed(input) || super.keyPressed(input);
    }

    /** refresh the preview when the config changes */
    @Override
    public void tick() {
        if (root.sync())
            updatePreview();
    }

    /** return to the config screen */
    @Override
    public void onClose() {
        minecraft.setScreen(root);
    }
}
