package com.adibarra.enchanttweaker.mixin.server.grindstone;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;

/** allows plain books in grindstone input slots */
@Mixin(
    targets = {"net.minecraft.world.inventory.GrindstoneMenu$2", "net.minecraft.world.inventory.GrindstoneMenu$3"})
public abstract class GrindstoneInputSlotMixin extends Slot {
    protected GrindstoneInputSlotMixin(Container inventory, int index, int x, int y) {
        super(inventory, index, x, y);
    }

    @Override
    public int getMaxStackSize(ItemStack stack) {
        if (ETConfig.enabled("grindstone_disenchant") && stack.is(Items.BOOK))
            return 1;
        return super.getMaxStackSize(stack);
    }

    @ModifyReturnValue(
        method = "mayPlace(Lnet/minecraft/world/item/ItemStack;)Z",
        at = @At("RETURN"))
    private boolean enchanttweaker$grindstoneDisenchant$canInsert(boolean orig, ItemStack stack) {
        return orig || ETConfig.enabled("grindstone_disenchant") && stack.is(Items.BOOK);
    }
}
