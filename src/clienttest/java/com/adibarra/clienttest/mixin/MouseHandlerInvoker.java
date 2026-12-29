package com.adibarra.clienttest.mixin;

import net.minecraft.client.MouseHandler;
import net.minecraft.client.input.MouseButtonInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** reaches the mouse callbacks that GLFW normally calls */
@Mixin(MouseHandler.class)
public interface MouseHandlerInvoker {

    /** move the cursor to a position in window pixels */
    @Invoker("onMove")
    void clienttest$cursor(long window, double x, double y);

    /** press or release a mouse button */
    @Invoker("onButton")
    void clienttest$button(long window, MouseButtonInfo input, int action);

    /** turn the mouse wheel */
    @Invoker("onScroll")
    void clienttest$scroll(long window, double horizontal, double vertical);
}
