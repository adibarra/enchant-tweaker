package com.adibarra.enchanttweaker.mixin.server.anvil;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.screen.AnvilScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.AnvilCost;

/**
 * @description anvils no longer say "Too Expensive!"
 * @environment server
 */
@Mixin(
    value = AnvilScreenHandler.class)
public abstract class NotTooExpensiveMixin {

    @ModifyExpressionValue(
        method = "updateResult()V",
        at = @At(
            ordinal = 2,
            value = "CONSTANT",
            args = "intValue=40"))
    private int enchanttweaker$notTooExpensive$modifyTooExpensive(int orig) {
        return AnvilCost.tooExpensiveThreshold(orig);
    }
}
