package com.adibarra.clienttest;

import net.minecraft.client.MinecraftClient;

/** a window size and gui scale, wide when the config screen has a side panel */
record Layout(String name, int width, int height, int guiScale, boolean wide) {
    static final Layout WIDE = new Layout("wide", 1920, 1080, 0, true);
    static final Layout NARROW = new Layout("narrow", 854, 480, 2, false);

    /** resize the window and set the gui scale */
    void apply(MinecraftClient client) {
        client.getWindow().setWindowedSize(width, height);
        client.options.getGuiScale().setValue(guiScale);
        client.onResolutionChanged();
    }

    /** the other layout */
    Layout other() {
        return wide ? NARROW : WIDE;
    }
}
