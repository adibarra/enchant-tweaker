package com.adibarra.clienttest.mixin;

import net.minecraft.client.MinecraftClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.adibarra.clienttest.Input;
import com.adibarra.clienttest.Script;

/** tells the script when a frame has been drawn */
@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {

    /** runs after the frame's ticks, mouse movement and drawing */
    @Inject(
        method = "render(Z)V",
        at = @At("TAIL"))
    private void clienttest$frameDrawn(CallbackInfo ci) {
        Input.frameDrawn();
        Script.frameDrawn();
    }
}
