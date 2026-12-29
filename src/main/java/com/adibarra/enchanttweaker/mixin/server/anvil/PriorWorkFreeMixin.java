package com.adibarra.enchanttweaker.mixin.server.anvil;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.AnvilMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description enchanting/repairing cost does not increase with prior work
 * @environment server
 */
@Mixin(
    value = AnvilMenu.class)
public abstract class PriorWorkFreeMixin {

    @ModifyExpressionValue(
        method = "createResult()V",
        at = @At(
            ordinal = 0,
            value = "CONSTANT",
            args = "longValue=0"))
    private long enchanttweaker$priorWorkFree$removeRepairCostPenalty(long cost) {
        if (!ETConfig.enabled("prior_work_free"))
            return cost;
        AnvilMenu self = (AnvilMenu) (Object) this;
        return -(long) self.getSlot(AnvilMenu.INPUT_SLOT).getItem().getOrDefault(DataComponents.REPAIR_COST, 0)
            - self.getSlot(AnvilMenu.ADDITIONAL_SLOT).getItem().getOrDefault(DataComponents.REPAIR_COST, 0);
    }
}
