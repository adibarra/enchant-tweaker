package com.adibarra.enchanttweaker.client;

import static com.adibarra.enchanttweaker.client.ETConfigText.optionName;

import java.util.List;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;

/** scrollable list of setting rows with a scrollbar along the right edge */
@Environment(EnvType.CLIENT)
final class ETConfigSettingsList extends ContainerObjectSelectionList<ETConfigSettingRow> {
    static final int ROW_HEIGHT = 24;

    /** create an empty list */
    ETConfigSettingsList(Minecraft client, int x, int y, int width, int height) {
        super(client, width, height, y, ROW_HEIGHT);
        setX(x);
    }

    /** replace all rows, dropping focus from the old ones */
    void setRows(List<ETConfigSettingRow> rows) {
        setFocused((GuiEventListener) null);
        replaceEntries(rows);
    }

    /** row under the mouse, or null */
    ETConfigSettingRow hovered() {
        return getHovered();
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
    protected int scrollBarX() {
        return getRight() - 6;
    }

    /** name the row when the mouse is over its label, where no widget names it */
    @Override
    protected void narrateListElementPosition(NarrationElementOutput builder, ETConfigSettingRow row) {
        super.narrateListElementPosition(builder, row);
        if (row.widgets.stream().noneMatch(widget -> widget.isFocused() || widget.isHovered()))
            builder.add(NarratedElementType.TITLE, optionName(row.key));
    }
}
