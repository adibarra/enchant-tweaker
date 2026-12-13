package com.adibarra.enchanttweaker.mixin.server.grindstone;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.inventory.Inventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GrindstoneScreenHandler;
import net.minecraft.screen.slot.Slot;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.adibarra.enchanttweaker.GrindstoneDisenchantAccess;

/**
 * @description handle grindstone output for disenchanting into books
 * @environment server
 */
@Mixin(
    targets = "net.minecraft.screen.GrindstoneScreenHandler$4")
public abstract class GrindstoneOutputSlotMixin extends Slot {

    @Shadow
    @Final
    GrindstoneScreenHandler field_16780;

    protected GrindstoneOutputSlotMixin(Inventory inventory, int index, int x, int y) {
        super(inventory, index, x, y);
    }

    @Override
    public boolean canTakeItems(PlayerEntity player) {
        return ((GrindstoneDisenchantAccess) field_16780).enchanttweaker$canTakeResult() && super.canTakeItems(player);
    }

    @Inject(
        method = "onTakeItem(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/item/ItemStack;)V",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$grindstoneDisenchant$onTakeItem(PlayerEntity player, ItemStack stack, CallbackInfo ci) {
        if (((GrindstoneDisenchantAccess) field_16780).enchanttweaker$finishDisenchant(player))
            ci.cancel();
    }
}
