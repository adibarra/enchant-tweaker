package com.adibarra.enchanttweaker.mixin.server.grindstone;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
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
    targets = "net.minecraft.world.inventory.GrindstoneMenu$4")
public abstract class GrindstoneOutputSlotMixin extends Slot {

    @Shadow
    @Final
    GrindstoneMenu this$0;

    protected GrindstoneOutputSlotMixin(Container inventory, int index, int x, int y) {
        super(inventory, index, x, y);
    }

    @Override
    public boolean mayPickup(Player player) {
        GrindstoneDisenchantAccess grindstone = (GrindstoneDisenchantAccess) this$0;
        return grindstone.enchanttweaker$canTakeResult()
            && player.experienceLevel >= grindstone.enchanttweaker$levelCost(player) && super.mayPickup(player);
    }

    @Inject(
        method = "onTake(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/item/ItemStack;)V",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$grindstoneDisenchant$onTakeItem(Player player, ItemStack stack, CallbackInfo ci) {
        GrindstoneDisenchantAccess grindstone = (GrindstoneDisenchantAccess) this$0;
        int cost = grindstone.enchanttweaker$levelCost(player);
        if (cost > 0)
            player.giveExperienceLevels(-cost);
        if (grindstone.enchanttweaker$finishDisenchant(player))
            ci.cancel();
    }

    @ModifyReturnValue(
        method = "getExperienceAmount(Lnet/minecraft/world/level/Level;)I",
        at = @At("RETURN"))
    private int enchanttweaker$grindstoneRemoveCurses$getExperience(int orig) {
        return ((GrindstoneDisenchantAccess) this$0).enchanttweaker$cursesRemoved() > 0 ? 0 : orig;
    }
}
