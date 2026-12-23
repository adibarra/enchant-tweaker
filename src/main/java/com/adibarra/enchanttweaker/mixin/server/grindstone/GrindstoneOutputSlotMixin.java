package com.adibarra.enchanttweaker.mixin.server.grindstone;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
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
 * @description handle grindstone output for disenchanting into books and paying
 *              its level cost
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
        GrindstoneDisenchantAccess grindstone = (GrindstoneDisenchantAccess) field_16780;
        return grindstone.enchanttweaker$canTakeResult()
            && player.experienceLevel >= grindstone.enchanttweaker$levelCost(player) && super.canTakeItems(player);
    }

    @Inject(
        method = "onTakeItem(Lnet/minecraft/entity/player/PlayerEntity;Lnet/minecraft/item/ItemStack;)V",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$grindstoneDisenchant$onTakeItem(PlayerEntity player, ItemStack stack, CallbackInfo ci) {
        GrindstoneDisenchantAccess grindstone = (GrindstoneDisenchantAccess) field_16780;
        int cost = grindstone.enchanttweaker$levelCost(player);
        if (cost > 0)
            player.addExperienceLevels(-cost);
        if (grindstone.enchanttweaker$finishDisenchant(player))
            ci.cancel();
    }

    @ModifyReturnValue(
        method = "getExperience(Lnet/minecraft/world/World;)I",
        at = @At("RETURN"))
    private int enchanttweaker$grindstoneRemoveCurses$getExperience(int orig) {
        return ((GrindstoneDisenchantAccess) field_16780).enchanttweaker$cursesRemoved() > 0 ? 0 : orig;
    }
}
