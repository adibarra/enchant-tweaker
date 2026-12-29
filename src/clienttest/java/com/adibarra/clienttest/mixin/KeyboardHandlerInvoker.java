package com.adibarra.clienttest.mixin;

import net.minecraft.client.KeyboardHandler;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** reaches the keyboard callbacks that GLFW normally calls */
@Mixin(KeyboardHandler.class)
public interface KeyboardHandlerInvoker {

    /** type one character */
    @Invoker("charTyped")
    void clienttest$typeChar(long window, CharacterEvent input);

    /** press or release a key */
    @Invoker("keyPress")
    void clienttest$key(long window, int action, KeyEvent input);
}
