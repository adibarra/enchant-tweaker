package com.adibarra.enchanttweaker.mixin.server.anvil;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.ForgingScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.ScreenHandlerType;
import net.minecraft.screen.slot.ForgingSlotsManager;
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
    value = AnvilScreenHandler.class)
public abstract class AnvilOperationMixin extends ForgingScreenHandler {

    @Unique
    private long enchanttweaker$previewRevision = -1;

    protected AnvilOperationMixin(ScreenHandlerType<?> type, int syncId, PlayerInventory inventory,
        ScreenHandlerContext context, ForgingSlotsManager slots) {
        super(type, syncId, inventory, context, slots);
    }

    @Inject(
        method = "updateResult()V",
        at = @At("HEAD"))
    private void enchanttweaker$anvil$recordRevision(CallbackInfo ci) {
        enchanttweaker$previewRevision = ETConfig.gameplayRevision();
    }

    @ModifyReturnValue(
        method = "canTakeOutput(Lnet/minecraft/entity/player/PlayerEntity;Z)Z",
        at = @At("RETURN"))
    private boolean enchanttweaker$anvil$rejectStale(boolean orig) {
        if (enchanttweaker$previewRevision == ETConfig.gameplayRevision())
            return orig;
        updateResult();
        return false;
    }

    /** direct quickMove calls skip vanilla's output slot check */
    @Override
    public ItemStack quickMove(PlayerEntity player, int slot) {
        if (slot == AnvilScreenHandler.OUTPUT_ID && !canTakeOutput(player, true))
            return ItemStack.EMPTY;
        return super.quickMove(player, slot);
    }
}
