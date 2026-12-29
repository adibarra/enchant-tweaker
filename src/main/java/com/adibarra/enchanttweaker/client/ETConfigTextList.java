package com.adibarra.enchanttweaker.client;

import java.util.List;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ObjectSelectionList;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

/** scrollable, narrated text for long details and confirmations */
@Environment(EnvType.CLIENT)
final class ETConfigTextList extends ObjectSelectionList<ETConfigTextList.Line> {

    /**
     * create an empty text list
     *
     * @param client
     *            the minecraft client
     * @param x
     *            the left edge
     * @param y
     *            the top edge
     * @param width
     *            the list width
     * @param height
     *            the list height
     */
    ETConfigTextList(Minecraft client, int x, int y, int width, int height) {
        super(client, width, height, y, 12);
        setX(x);
    }

    /**
     * replace the content, wrapping each paragraph to the row width. scroll and
     * selection are kept where possible
     *
     * @param paragraphs
     *            the paragraphs to show, an empty text adds a blank line
     */
    void setParagraphs(List<Component> paragraphs) {
        double scroll = scrollAmount();
        int selected = Math.max(0, children().indexOf(getSelected()));
        clearEntries();
        for (Component paragraph : paragraphs) {
            List<FormattedCharSequence> lines = minecraft.font.split(paragraph, getRowWidth());
            if (lines.isEmpty())
                addEntry(new Line(Component.empty().getVisualOrderText()));
            else
                lines.forEach(line -> addEntry(new Line(line)));
        }
        if (!children().isEmpty())
            setSelected(children().get(Math.min(selected, children().size() - 1)));
        setScrollAmount(scroll);
    }

    /** list width minus room for the scrollbar, at least 20 */
    @Override
    public int getRowWidth() {
        return Math.max(20, getWidth() - 16);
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

    /** lines are read-only, so selection only drives scrolling and narration */
    @Override
    protected void extractSelection(GuiGraphicsExtractor context, Line entry, int color) {
    }

    /** outline the whole list while it has keyboard focus */
    @Override
    public void extractWidgetRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        super.extractWidgetRenderState(context, mouseX, mouseY, delta);
        if (isFocused() && minecraft.getLastInputType().isKeyboard())
            context.outline(getX(), getY(), getWidth(), getHeight(), 0xFFFFFFFF);
    }

    /** one wrapped line with plain-text narration */
    final class Line extends ObjectSelectionList.Entry<Line> {
        private final FormattedCharSequence line;
        private final Component narration;

        /** create a line and derive its narration from the visible characters */
        Line(FormattedCharSequence line) {
            this.line = line;
            StringBuilder plain = new StringBuilder();
            line.accept((index, style, codePoint) -> {
                plain.appendCodePoint(codePoint);
                return true;
            });
            narration = Component.literal(plain.toString());
        }

        /** draw the line with a shadow */
        @Override
        public void extractContent(GuiGraphicsExtractor context, int mouseX, int mouseY, boolean hovered, float delta) {
            context.text(minecraft.font, line, getX(), getContentY() + 1, 0xFFFFFFFF);
        }

        /** plain text of the line */
        @Override
        public Component getNarration() {
            return narration;
        }

        /** select the line on left click */
        @Override
        public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
            if (click.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT)
                return false;
            setSelected(this);
            return true;
        }
    }
}
