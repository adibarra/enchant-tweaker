package com.adibarra.clienttest.mixin;

import java.util.List;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.tooltip.TooltipPositioner;
import net.minecraft.text.OrderedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.adibarra.clienttest.Input;

/**
 * records what the screen draws: its tooltip, its text and any text without
 * opacity
 */
@Mixin(DrawContext.class)
public abstract class DrawContextMixin {

    /** remember the lines of the tooltip about to be drawn */
    @Inject(
        method = "drawTooltip(Lnet/minecraft/client/font/TextRenderer;Ljava/util/List;Lnet/minecraft/client/gui/tooltip/TooltipPositioner;IIZ)V",
        at = @At("HEAD"))
    private void clienttest$tooltip(TextRenderer renderer, List<OrderedText> lines, TooltipPositioner at, int x, int y,
        boolean focused, CallbackInfo ci) {
        Input.captureTooltip(lines);
    }

    /** remember text, apart from what the game skips for having no opacity */
    @Inject(
        method = "drawText(Lnet/minecraft/client/font/TextRenderer;Lnet/minecraft/text/OrderedText;IIIZ)V",
        at = @At("HEAD"))
    private void clienttest$text(TextRenderer renderer, OrderedText text, int x, int y, int color, boolean shadow,
        CallbackInfo ci) {
        if (color >>> 24 == 0)
            Input.captureInvisible(text);
        else
            Input.captureText(text);
    }
}
