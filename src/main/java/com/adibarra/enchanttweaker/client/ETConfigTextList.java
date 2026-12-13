package com.adibarra.enchanttweaker.client;

import java.util.List;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.AlwaysSelectedEntryListWidget;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;

/** scrollable, narrated text for long details and confirmations */
@Environment(EnvType.CLIENT)
final class ETConfigTextList extends AlwaysSelectedEntryListWidget<ETConfigTextList.Line> {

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
    ETConfigTextList(MinecraftClient client, int x, int y, int width, int height) {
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
    void setParagraphs(List<Text> paragraphs) {
        double scroll = getScrollAmount();
        int selected = Math.max(0, children().indexOf(getSelectedOrNull()));
        clearEntries();
        for (Text paragraph : paragraphs) {
            List<OrderedText> lines = client.textRenderer.wrapLines(paragraph, getRowWidth());
            if (lines.isEmpty())
                addEntry(new Line(Text.empty().asOrderedText()));
            else
                lines.forEach(line -> addEntry(new Line(line)));
        }
        if (!children().isEmpty())
            setSelected(getEntry(Math.min(selected, children().size() - 1)));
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
    protected int getScrollbarX() {
        return getRight() - 6;
    }

    /** lines are read-only, so selection only drives scrolling and narration */
    @Override
    protected void drawSelectionHighlight(DrawContext context, int y, int entryWidth, int entryHeight, int borderColor,
        int fillColor) {
    }

    /** outline the whole list while it has keyboard focus */
    @Override
    public void renderWidget(DrawContext context, int mouseX, int mouseY, float delta) {
        super.renderWidget(context, mouseX, mouseY, delta);
        if (isFocused() && client.getNavigationType().isKeyboard())
            context.drawBorder(getX(), getY(), getWidth(), getHeight(), 0xFFFFFFFF);
    }

    /** one wrapped line with plain-text narration */
    final class Line extends AlwaysSelectedEntryListWidget.Entry<Line> {
        private final OrderedText line;
        private final Text narration;

        /** create a line and derive its narration from the visible characters */
        Line(OrderedText line) {
            this.line = line;
            StringBuilder plain = new StringBuilder();
            line.accept((index, style, codePoint) -> {
                plain.appendCodePoint(codePoint);
                return true;
            });
            narration = Text.literal(plain.toString());
        }

        /** draw the line with a shadow */
        @Override
        public void render(DrawContext context, int index, int y, int x, int entryWidth, int entryHeight, int mouseX,
            int mouseY, boolean hovered, float delta) {
            context.drawTextWithShadow(client.textRenderer, line, x, y + 1, 0xFFFFFF);
        }

        /** plain text of the line */
        @Override
        public Text getNarration() {
            return narration;
        }

        /** select the line on left click */
        @Override
        public boolean mouseClicked(double mouseX, double mouseY, int button) {
            if (button != 0)
                return false;
            setSelected(this);
            return true;
        }
    }
}
