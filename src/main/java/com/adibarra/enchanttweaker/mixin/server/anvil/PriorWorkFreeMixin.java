package com.adibarra.enchanttweaker.mixin.server.anvil;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.screen.AnvilScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description enchanting/repairing cost does not increase with prior work
 * @environment server
 */
@Mixin(
    value = AnvilScreenHandler.class)
public abstract class PriorWorkFreeMixin {

    @ModifyExpressionValue(
        method = "updateResult()V",
        at = @At(
            ordinal = 0,
            value = "CONSTANT",
            args = "longValue=0"))
    private long enchanttweaker$priorWorkFree$removeRepairCostPenalty(long cost) {
        if (!ETConfig.enabled("prior_work_free"))
            return cost;
        AnvilScreenHandler self = (AnvilScreenHandler) (Object) this;
        return -(long) self.getSlot(AnvilScreenHandler.INPUT_1_ID).getStack()
            .getOrDefault(DataComponentTypes.REPAIR_COST, 0)
            - self.getSlot(AnvilScreenHandler.INPUT_2_ID).getStack().getOrDefault(DataComponentTypes.REPAIR_COST, 0);
    }
}
