package com.adibarra.clienttest;

import net.minecraft.client.Minecraft;

/** a window size and gui scale, wide when the config screen has a side panel */
record Layout(String name, int width, int height, int guiScale, boolean wide) {
    static final Layout WIDE = new Layout("wide", 1920, 1080, 0, true);
    static final Layout NARROW = new Layout("narrow", 854, 480, 2, false);

    /** resize the window and set the gui scale */
    void apply(Minecraft client) {
        client.getWindow().setWindowed(width, height);
        client.options.guiScale().set(guiScale);
        client.resizeGui();
    }

    /** the other layout */
    Layout other() {
        return wide ? NARROW : WIDE;
    }
}
