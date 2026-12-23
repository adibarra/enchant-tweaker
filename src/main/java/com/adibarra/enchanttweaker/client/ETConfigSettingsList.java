package com.adibarra.enchanttweaker.client;

import static com.adibarra.enchanttweaker.client.ETConfigText.optionName;

import java.util.List;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.screen.narration.NarrationPart;
import net.minecraft.client.gui.widget.ElementListWidget;

/** scrollable list of setting rows with a scrollbar along the right edge */
@Environment(EnvType.CLIENT)
final class ETConfigSettingsList extends ElementListWidget<ETConfigSettingRow> {
    static final int ROW_HEIGHT = 24;

    /** create an empty list */
    ETConfigSettingsList(MinecraftClient client, int x, int y, int width, int height) {
        super(client, width, height, y, ROW_HEIGHT);
        setX(x);
    }

    /** replace all rows, dropping focus from the old ones */
    void setRows(List<ETConfigSettingRow> rows) {
        setFocused((Element) null);
        replaceEntries(rows);
    }

    /** row under the mouse, or null */
    ETConfigSettingRow hovered() {
        return getHoveredEntry();
    }

    /** list width minus room for the scrollbar */
    @Override
    public int getRowWidth() {
        return Math.max(30, getWidth() - 16);
    }

    /** small inset from the left edge */
    @Override
    public int getRowLeft() {
        return getX() + 4;
    }

    /** scrollbar along the right edge */
    @Override
    protected int getScrollbarX() {
        return getRight() - 6;
    }

    /** name the row when the mouse is over its label, where no widget names it */
    @Override
    protected void appendNarrations(NarrationMessageBuilder builder, ETConfigSettingRow row) {
        super.appendNarrations(builder, row);
        if (row.widgets.stream().noneMatch(widget -> widget.isFocused() || widget.isHovered()))
            builder.put(NarrationPart.TITLE, optionName(row.key));
    }
}
