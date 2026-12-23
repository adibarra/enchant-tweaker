package com.adibarra.clienttest.mixin;

import java.util.List;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.tooltip.TooltipPositioner;
import net.minecraft.text.OrderedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.adibarra.clienttest.Input;

/** records the screen tooltip, which every tooltip path ends up setting */
@Mixin(Screen.class)
public abstract class ScreenMixin {

    /** remember the lines of the tooltip about to be drawn */
    @Inject(
        method = "setTooltip(Ljava/util/List;Lnet/minecraft/client/gui/tooltip/TooltipPositioner;Z)V",
        at = @At("HEAD"))
    private void clienttest$tooltip(List<OrderedText> lines, TooltipPositioner at, boolean focused, CallbackInfo ci) {
        Input.captureTooltip(lines);
    }
}
