package com.adibarra.enchanttweaker.client;

import static com.adibarra.enchanttweaker.client.ETConfigText.uiText;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tab.Tab;
import net.minecraft.client.gui.tab.TabManager;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TabNavigationWidget;
import net.minecraft.text.Text;

import com.adibarra.enchanttweaker.config.ETConfigPreset;
import com.adibarra.enchanttweaker.config.ETConfigScreenModel.Change;

/** one tab per preset showing its description and the changes it would make */
@Environment(EnvType.CLIENT)
final class ETConfigPresetScreen extends Screen {
    private final ETConfigScreen root;
    private ETConfigPreset selected = ETConfigPreset.values()[0];
    private TabNavigationWidget tabs;
    private ETConfigTextList preview;
    private ButtonWidget apply;

    /** a preset tab without widgets of its own */
    private record PresetTab(ETConfigPreset preset) implements Tab {
        /** the preset name */
        @Override
        public Text getTitle() {
            return uiText("preset." + preset.id() + ".name");
        }

        /** narrators need no hint beyond the title */
        @Override
        public Text getNarratedHint() {
            return Text.empty();
        }

        /** the preview list is shared by every tab */
        @Override
        public void forEachChild(Consumer<ClickableWidget> consumer) {
        }

        /** nothing to lay out */
        @Override
        public void refreshGrid(ScreenRect tabArea) {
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
                    preview.setScrollY(0);
                }
            }
        };
        tabs = addDrawableChild(TabNavigationWidget.builder(manager, width)
            .tabs(Arrays.stream(ETConfigPreset.values()).map(PresetTab::new).toArray(Tab[]::new)).build());
        preview = addDrawableChild(new ETConfigTextList(client, left, 30, contentWidth, Math.max(24, height - 64)));
        int half = (contentWidth - 4) / 2;
        addDrawableChild(
            ButtonWidget.builder(uiText("cancel"), button -> close()).dimensions(left, height - 28, half, 20).build());
        apply = addDrawableChild(ButtonWidget.builder(uiText("bulk.confirm"), button -> {
            root.model.applyPatch(selected.patch());
            client.setScreen(root);
        }).dimensions(left + half + 4, height - 28, half, 20).build());
        tabs.selectTab(selected.ordinal(), false);
        tabs.init();
        updatePreview();
    }

    /** show the description and the change list for the selected preset */
    private void updatePreview() {
        List<Change> changes = root.model.previewPatch(selected.patch());
        List<Text> paragraphs = new ArrayList<>();
        paragraphs.add(uiText("preset." + selected.id() + ".description"));
        paragraphs.add(Text.empty());
        paragraphs.addAll(ETConfigPatchScreen.changeLines(changes));
        preview.setParagraphs(paragraphs);
        apply.active = !changes.isEmpty();
    }

    /** ctrl+tab and ctrl+number switch presets */
    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return tabs.trySwitchTabsWithKey(keyCode) || super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** refresh the preview when the config changes */
    @Override
    public void tick() {
        if (root.sync())
            updatePreview();
    }

    /** return to the config screen */
    @Override
    public void close() {
        client.setScreen(root);
    }
}
