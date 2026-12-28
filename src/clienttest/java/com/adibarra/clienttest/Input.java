package com.adibarra.clienttest;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.OrderedText;
import org.lwjgl.glfw.GLFW;

import com.adibarra.clienttest.mixin.KeyboardInvoker;
import com.adibarra.clienttest.mixin.MouseInvoker;

/**
 * real mouse and keyboard input sent through the game's own GLFW callbacks,
 * with positions in scaled screen coordinates
 */
public final class Input {
    public static final Set<Integer> HELD = ConcurrentHashMap.newKeySet();
    static final Set<String> INVISIBLE = ConcurrentHashMap.newKeySet();
    static volatile String tooltip = "";

    private final MinecraftClient client;

    /** send input to the client's window */
    Input(MinecraftClient client) {
        this.client = client;
    }

    /** remember the last tooltip as plain text, one line per row */
    public static void captureTooltip(List<OrderedText> lines) {
        tooltip = lines.stream().map(line -> plain(line) + "\n").collect(Collectors.joining());
    }

    /** remember text one of the mod's own screens failed to show */
    public static void captureInvisible(OrderedText text) {
        Screen screen = MinecraftClient.getInstance().currentScreen;
        if (screen != null && screen.getClass().getName().startsWith("com.adibarra."))
            INVISIBLE.add(plain(text));
    }

    private static String plain(OrderedText line) {
        StringBuilder text = new StringBuilder();
        line.accept((index, style, codePoint) -> {
            text.appendCodePoint(codePoint);
            return true;
        });
        return text.toString();
    }

    private long window() {
        return client.getWindow().getHandle();
    }

    private MouseInvoker mouse() {
        return (MouseInvoker) client.mouse;
    }

    /**
     * move the cursor, counting the window as focused because the game only sends
     * drags to a focused window
     */
    void move(double x, double y) {
        double pixels = client.getWindow().getWidth() / (double) client.getWindow().getScaledWidth();
        client.onWindowFocusChanged(true);
        mouse().clienttest$cursor(window(), x * pixels, y * pixels);
    }

    /** press the left mouse button */
    void press() {
        mouse().clienttest$button(window(), GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_PRESS, 0);
    }

    /** release the left mouse button */
    void release() {
        mouse().clienttest$button(window(), GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_RELEASE, 0);
    }

    /** left click a point */
    void click(double x, double y) {
        move(x, y);
        press();
        release();
    }

    /** left click the middle of a widget */
    void click(ClickableWidget widget) {
        click(widget.getX() + widget.getWidth() / 2.0, widget.getY() + widget.getHeight() / 2.0);
    }

    /** turn the mouse wheel over a point, positive scrolls up */
    void scroll(double x, double y, double amount) {
        move(x, y);
        mouse().clienttest$scroll(window(), 0, amount);
    }

    /** press and release a key */
    void key(int key) {
        key(key, 0);
    }

    private void key(int key, int modifiers) {
        client.keyboard.onKey(window(), key, 0, GLFW.GLFW_PRESS, modifiers);
        client.keyboard.onKey(window(), key, 0, GLFW.GLFW_RELEASE, modifiers);
    }

    /** press a key while holding control */
    void ctrl(int key) {
        HELD.add(GLFW.GLFW_KEY_LEFT_CONTROL);
        client.keyboard.onKey(window(), GLFW.GLFW_KEY_LEFT_CONTROL, 0, GLFW.GLFW_PRESS, GLFW.GLFW_MOD_CONTROL);
        key(key, GLFW.GLFW_MOD_CONTROL);
        client.keyboard.onKey(window(), GLFW.GLFW_KEY_LEFT_CONTROL, 0, GLFW.GLFW_RELEASE, 0);
        HELD.remove(GLFW.GLFW_KEY_LEFT_CONTROL);
    }

    /** type text one character at a time */
    void type(String text) {
        KeyboardInvoker keyboard = (KeyboardInvoker) client.keyboard;
        text.codePoints().forEach(codePoint -> keyboard.clienttest$typeChar(window(), codePoint, 0));
    }
}
