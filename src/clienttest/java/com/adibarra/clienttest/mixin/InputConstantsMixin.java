package com.adibarra.clienttest.mixin;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.clienttest.Input;

/** reports keys the harness holds down as pressed, like a real held key */
@Mixin(InputConstants.class)
public abstract class InputConstantsMixin {

    /** answer for held keys before asking GLFW */
    @Inject(
        method = "isKeyDown",
        at = @At("HEAD"),
        cancellable = true)
    private static void clienttest$heldKeys(Window window, int key, CallbackInfoReturnable<Boolean> cir) {
        if (Input.HELD.contains(key))
            cir.setReturnValue(true);
    }
}
