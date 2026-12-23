package com.adibarra.clienttest.mixin;

import net.minecraft.client.Keyboard;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** reaches the keyboard callbacks that GLFW normally calls */
@Mixin(Keyboard.class)
public interface KeyboardInvoker {

    /** type one character */
    @Invoker("onChar")
    void clienttest$typeChar(long window, CharInput input);

    /** press or release a key */
    @Invoker("onKey")
    void clienttest$key(long window, int action, KeyInput input);
}
