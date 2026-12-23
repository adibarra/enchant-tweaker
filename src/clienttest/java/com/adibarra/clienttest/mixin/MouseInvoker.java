package com.adibarra.clienttest.mixin;

import net.minecraft.client.Mouse;
import net.minecraft.client.input.MouseInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** reaches the mouse callbacks that GLFW normally calls */
@Mixin(Mouse.class)
public interface MouseInvoker {

    /** move the cursor to a position in window pixels */
    @Invoker("onCursorPos")
    void clienttest$cursor(long window, double x, double y);

    /** press or release a mouse button */
    @Invoker("onMouseButton")
    void clienttest$button(long window, MouseInput input, int action);

    /** turn the mouse wheel */
    @Invoker("onMouseScroll")
    void clienttest$scroll(long window, double horizontal, double vertical);
}
