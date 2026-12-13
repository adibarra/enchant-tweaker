package com.adibarra.enchanttweaker.mixin.server.anvil;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.AnvilScreenHandler;
import net.minecraft.screen.ForgingScreenHandler;
import net.minecraft.screen.ScreenHandlerContext;
import net.minecraft.screen.ScreenHandlerType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * rejects stale previews before transfer, after transfer vanilla charges the
 * preview cost
 */
@Mixin(
    value = AnvilScreenHandler.class)
public abstract class AnvilOperationMixin extends ForgingScreenHandler {

    @Unique
    private long enchanttweaker$resultRevision = -1;

    @Unique
    private boolean enchanttweaker$resultReady;

    protected AnvilOperationMixin(ScreenHandlerType<?> type, int syncId, PlayerInventory inventory,
        ScreenHandlerContext context) {
        super(type, syncId, inventory, context);
    }

    @Inject(
        method = "updateResult()V",
        at = @At("RETURN"))
    private void enchanttweaker$anvil$recordResult(CallbackInfo ci) {
        enchanttweaker$resultRevision = ETConfig.gameplayRevision();
        enchanttweaker$resultReady = !output.getStack(0).isEmpty();
    }

    @Inject(
        method = "canTakeOutput(Lnet/minecraft/entity/player/PlayerEntity;Z)Z",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$anvil$guardTake(PlayerEntity player, boolean present,
        CallbackInfoReturnable<Boolean> cir) {
        if (enchanttweaker$resultRevision != ETConfig.gameplayRevision()) {
            updateResult();
            cir.setReturnValue(false);
        } else if (!enchanttweaker$resultReady) {
            cir.setReturnValue(false);
        }
    }

    @Override
    public ItemStack quickMove(PlayerEntity player, int slot) {
        if (slot == AnvilScreenHandler.OUTPUT_ID && !canTakeOutput(player, true))
            return ItemStack.EMPTY;
        return super.quickMove(player, slot);
    }
}
