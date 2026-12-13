package com.adibarra.enchanttweaker.mixin.server.grindstone;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;

/** allows plain books in grindstone input slots */
@Mixin(
    targets = {"net.minecraft.screen.GrindstoneScreenHandler$2", "net.minecraft.screen.GrindstoneScreenHandler$3"})
public abstract class GrindstoneInputSlotMixin extends Slot {
    protected GrindstoneInputSlotMixin(Inventory inventory, int index, int x, int y) {
        super(inventory, index, x, y);
    }

    @Override
    public int getMaxItemCount(ItemStack stack) {
        if (ETConfig.enabled("grindstone_disenchant") && stack.isOf(Items.BOOK))
            return 1;
        return super.getMaxItemCount(stack);
    }

    @ModifyReturnValue(
        method = "canInsert(Lnet/minecraft/item/ItemStack;)Z",
        at = @At("RETURN"))
    private boolean enchanttweaker$grindstoneDisenchant$canInsert(boolean orig, ItemStack stack) {
        return orig || ETConfig.enabled("grindstone_disenchant") && stack.isOf(Items.BOOK);
    }
}
