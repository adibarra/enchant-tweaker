package com.adibarra.enchanttweaker.client;

import static com.adibarra.enchanttweaker.client.ETConfigText.uiText;

import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.client.gui.tab.Tab;
import net.minecraft.client.gui.tab.TabManager;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.TabNavigationWidget;
import net.minecraft.text.Text;

import com.adibarra.enchanttweaker.ETConfigSchema;

/** a category tab without widgets of its own, empty meaning all categories */
@Environment(EnvType.CLIENT)
record ETConfigCategoryTab(String category) implements Tab {

    /**
     * build the tab bar with one tab per category plus all, starting on the current
     * category
     *
     * @param width
     *            the screen width
     * @param current
     *            the selected category, or empty for all
     * @param select
     *            called with the category whenever a tab is selected
     * @return the laid out tab bar
     */
    static TabNavigationWidget navigation(int width, String current, Consumer<String> select) {
        List<ETConfigCategoryTab> tabs = Stream.concat(Stream.of(""), ETConfigSchema.categories().stream())
            .map(ETConfigCategoryTab::new).toList();
        TabManager manager = new TabManager(widget -> {
        }, widget -> {
        }) {
            @Override
            public void setCurrentTab(Tab tab, boolean clickSound) {
                super.setCurrentTab(tab, clickSound);
                select.accept(((ETConfigCategoryTab) tab).category());
            }
        };
        TabNavigationWidget navigation = TabNavigationWidget.builder(manager, width).tabs(tabs.toArray(Tab[]::new))
            .build();
        navigation.selectTab(tabs.indexOf(new ETConfigCategoryTab(current)), false);
        navigation.init();
        return navigation;
    }

    /** short tab label */
    @Override
    public Text getTitle() {
        return uiText((category.isEmpty() ? "category.all" : "category." + category) + ".tab");
    }

    /** narrators need no hint beyond the title */
    @Override
    public Text getNarratedHint() {
        return Text.empty();
    }

    /** the settings list is shared by every tab */
    @Override
    public void forEachChild(Consumer<ClickableWidget> consumer) {
    }

    /** nothing to lay out */
    @Override
    public void refreshGrid(ScreenRect tabArea) {
    }
}
