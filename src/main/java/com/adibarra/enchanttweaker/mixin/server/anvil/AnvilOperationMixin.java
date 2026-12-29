package com.adibarra.enchanttweaker.mixin.server.anvil;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.ItemCombinerMenuSlotDefinition;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * rejects an anvil preview built under older gameplay settings and rebuilds it
 * instead, an accepted take charges the preview cost through vanilla
 */
@Mixin(
    value = AnvilMenu.class)
public abstract class AnvilOperationMixin extends ItemCombinerMenu {

    @Unique
    private long enchanttweaker$previewRevision = -1;

    protected AnvilOperationMixin(MenuType<?> type, int syncId, Inventory inventory, ContainerLevelAccess context,
        ItemCombinerMenuSlotDefinition slots) {
        super(type, syncId, inventory, context, slots);
    }

    @Inject(
        method = "createResult()V",
        at = @At("HEAD"))
    private void enchanttweaker$anvil$recordRevision(CallbackInfo ci) {
        enchanttweaker$previewRevision = ETConfig.gameplayRevision();
    }

    @ModifyReturnValue(
        method = "mayPickup(Lnet/minecraft/world/entity/player/Player;Z)Z",
        at = @At("RETURN"))
    private boolean enchanttweaker$anvil$rejectStale(boolean orig) {
        if (enchanttweaker$previewRevision == ETConfig.gameplayRevision())
            return orig;
        createResult();
        return false;
    }

    /** direct quickMove calls skip vanilla's output slot check */
    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        if (slot == AnvilMenu.RESULT_SLOT && !mayPickup(player, true))
            return ItemStack.EMPTY;
        return super.quickMoveStack(player, slot);
    }
}
