package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.MerchantOffers;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @description keep villager level and refresh state so offers can be resent
 *              after config changes
 * @environment server
 */
@Mixin(ServerPlayer.class)
public abstract class MerchantOfferSyncMixin {
    @Inject(
        method = "sendMerchantOffers",
        at = @At("HEAD"))
    private void enchanttweaker$rememberMerchantMetadata(int syncId, MerchantOffers offers, int level, int experience,
        boolean leveled, boolean canRefresh, CallbackInfo ci) {
        ServerPlayer player = (ServerPlayer) (Object) this;
        if (player.containerMenu instanceof MerchantMenu handler && handler.containerId == syncId) {
            handler.setMerchantLevel(level);
            handler.setShowProgressBar(leveled);
            handler.setCanRestock(canRefresh);
        }
    }
}
