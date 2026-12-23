package com.adibarra.enchanttweaker.mixin.client.anvil;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.screen.ingame.AnvilScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.AnvilCost;

/**
 * @description anvils no longer say "Too Expensive!"
 * @environment client
 */
@Environment(EnvType.CLIENT)
@Mixin(
    value = AnvilScreen.class)
public abstract class NotTooExpensiveMixin {

    @ModifyExpressionValue(
        method = "drawForeground(Lnet/minecraft/client/gui/DrawContext;II)V",
        at = @At(
            ordinal = 0,
            value = "CONSTANT",
            args = "intValue=40"))
    private int enchanttweaker$notTooExpensive$modifyTooExpensive(int orig) {
        return AnvilCost.tooExpensiveThreshold(orig);
    }
}
