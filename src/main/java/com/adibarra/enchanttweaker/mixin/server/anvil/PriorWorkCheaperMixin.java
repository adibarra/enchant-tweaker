package com.adibarra.enchanttweaker.mixin.server.anvil;

import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description enchanting/repairing cost is cheaper with prior work
 * @environment server
 */
@Mixin(
    value = AnvilMenu.class)
public abstract class PriorWorkCheaperMixin {

    @Inject(
        method = "calculateIncreasedRepairCost(I)I",
        at = @At("HEAD"),
        cancellable = true)
    private static void enchanttweaker$priorWorkCheaper$modifyRepairCost(int cost,
        CallbackInfoReturnable<Integer> cir) {
        if (!ETConfig.enabled("prior_work_cheaper"))
            return;
        double newCost = ETConfig.getOrDefault("pw_cost_multiplier", 2.0) * cost + 1;
        cir.setReturnValue(Math.clamp(Math.round(newCost), 0, Integer.MAX_VALUE));
    }
}
