package com.adibarra.clienttest.mixin;

import net.minecraft.client.util.InputUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.clienttest.Input;

/** reports keys the harness holds down as pressed, like a real held key */
@Mixin(InputUtil.class)
public abstract class InputUtilMixin {

    /** answer for held keys before asking GLFW */
    @Inject(
        method = "isKeyPressed",
        at = @At("HEAD"),
        cancellable = true)
    private static void clienttest$heldKeys(long handle, int key, CallbackInfoReturnable<Boolean> cir) {
        if (Input.HELD.contains(key))
            cir.setReturnValue(true);
    }
}
