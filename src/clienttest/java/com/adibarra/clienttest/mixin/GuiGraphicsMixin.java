package com.adibarra.clienttest.mixin;

import java.util.List;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.adibarra.clienttest.Input;

/**
 * records what the screen draws: its tooltip, its text and any text without
 * opacity
 */
@Mixin(GuiGraphicsExtractor.class)
public abstract class GuiGraphicsMixin {

    /** remember the lines of the tooltip about to be drawn */
    @Inject(
        method = "setTooltipForNextFrame(Lnet/minecraft/client/gui/Font;Ljava/util/List;Lnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;IIZ)V",
        at = @At("HEAD"))
    private void clienttest$tooltip(Font renderer, List<FormattedCharSequence> lines, ClientTooltipPositioner at, int x,
        int y, boolean focused, CallbackInfo ci) {
        Input.captureTooltip(lines);
    }

    /** remember text, apart from what the game skips for having no opacity */
    @Inject(
        method = "text(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)V",
        at = @At("HEAD"))
    private void clienttest$text(Font renderer, FormattedCharSequence text, int x, int y, int color, boolean shadow,
        CallbackInfo ci) {
        if (color >>> 24 == 0)
            Input.captureInvisible(text);
        else
            Input.captureText(text);
    }
}
