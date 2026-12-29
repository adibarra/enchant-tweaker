package com.adibarra.clienttest.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.adibarra.clienttest.Input;
import com.adibarra.clienttest.Script;

/**
 * counts the window as focused because the game only sends drags to one, and
 * tells the script when a frame has been drawn
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {

    @ModifyReturnValue(
        method = "isWindowActive()Z",
        at = @At("RETURN"))
    private boolean clienttest$active(boolean active) {
        return true;
    }

    /** runs after the frame's ticks, mouse movement and drawing */
    @Inject(
        method = "runTick(Z)V",
        at = @At("TAIL"))
    private void clienttest$frameDrawn(CallbackInfo ci) {
        Input.frameDrawn();
        Script.frameDrawn();
    }
}
