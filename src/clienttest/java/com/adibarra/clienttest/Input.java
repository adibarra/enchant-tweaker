package com.adibarra.clienttest;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import com.adibarra.clienttest.mixin.KeyboardHandlerInvoker;
import com.adibarra.clienttest.mixin.MouseHandlerInvoker;

/**
 * real mouse and keyboard input sent through the game's own GLFW callbacks,
 * with positions in scaled screen coordinates
 */
public final class Input {
    public static final Set<Integer> HELD = ConcurrentHashMap.newKeySet();
    static final Set<String> INVISIBLE = ConcurrentHashMap.newKeySet();
    static volatile String tooltip = "";
    static volatile List<String> shown = List.of();
    private static List<String> frame = new ArrayList<>();

    private final Minecraft client;

    /** send input to the client's window */
    Input(Minecraft client) {
        this.client = client;
    }

    /** remember the last tooltip as plain text, one line per row */
    public static void captureTooltip(List<FormattedCharSequence> lines) {
        tooltip = lines.stream().map(line -> plain(line) + "\n").collect(Collectors.joining());
    }

    /** remember text drawn in the current frame */
    public static void captureText(FormattedCharSequence text) {
        frame.add(plain(text));
    }

    /** make the finished frame's text the shown text */
    public static void frameDrawn() {
        shown = frame;
        frame = new ArrayList<>();
    }

    /** remember text one of the mod's own screens failed to show */
    public static void captureInvisible(FormattedCharSequence text) {
        Screen screen = Minecraft.getInstance().screen;
        if (screen != null && screen.getClass().getName().startsWith("com.adibarra."))
            INVISIBLE.add(plain(text));
    }

    private static String plain(FormattedCharSequence line) {
        StringBuilder text = new StringBuilder();
        line.accept((index, style, codePoint) -> {
            text.appendCodePoint(codePoint);
            return true;
        });
        return text.toString();
    }

    private long window() {
        return client.getWindow().handle();
    }

    private MouseHandlerInvoker mouse() {
        return (MouseHandlerInvoker) client.mouseHandler;
    }

    /** move the cursor */
    void move(double x, double y) {
        double pixels = client.getWindow().getScreenWidth() / (double) client.getWindow().getGuiScaledWidth();
        mouse().clienttest$cursor(window(), x * pixels, y * pixels);
    }

    /** press the left mouse button */
    void press() {
        mouse().clienttest$button(window(), new MouseButtonInfo(GLFW.GLFW_MOUSE_BUTTON_LEFT, 0), GLFW.GLFW_PRESS);
    }

    /** release the left mouse button */
    void release() {
        mouse().clienttest$button(window(), new MouseButtonInfo(GLFW.GLFW_MOUSE_BUTTON_LEFT, 0), GLFW.GLFW_RELEASE);
    }

    /** left click a point */
    void click(double x, double y) {
        move(x, y);
        press();
        release();
    }

    /** left click the middle of a widget */
    void click(AbstractWidget widget) {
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
        send(key, GLFW.GLFW_PRESS, modifiers);
        send(key, GLFW.GLFW_RELEASE, modifiers);
    }

    private void send(int key, int action, int modifiers) {
        ((KeyboardHandlerInvoker) client.keyboardHandler).clienttest$key(window(), action,
            new KeyEvent(key, 0, modifiers));
    }

    /** press a key while holding control */
    void ctrl(int key) {
        HELD.add(GLFW.GLFW_KEY_LEFT_CONTROL);
        send(GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_PRESS, GLFW.GLFW_MOD_CONTROL);
        key(key, GLFW.GLFW_MOD_CONTROL);
        send(GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_RELEASE, 0);
        HELD.remove(GLFW.GLFW_KEY_LEFT_CONTROL);
    }

    /** type text one character at a time */
    void type(String text) {
        KeyboardHandlerInvoker keyboard = (KeyboardHandlerInvoker) client.keyboardHandler;
        text.codePoints().forEach(codePoint -> keyboard.clienttest$typeChar(window(), new CharacterEvent(codePoint)));
    }
}
