package com.adibarra.clienttest.mixin;

import net.minecraft.client.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** reaches the typed character callback that GLFW normally calls */
@Mixin(Keyboard.class)
public interface KeyboardInvoker {

    /** type one character */
    @Invoker("onChar")
    void clienttest$typeChar(long window, int codePoint, int modifiers);
}
