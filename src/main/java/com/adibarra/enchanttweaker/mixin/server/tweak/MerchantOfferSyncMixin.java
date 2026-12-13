package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.screen.MerchantScreenHandler;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.village.TradeOfferList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * @description keep villager level and refresh state so offers can be resent
 *              after config changes
 * @environment server
 */
@Mixin(ServerPlayerEntity.class)
public abstract class MerchantOfferSyncMixin {
    @Inject(
        method = "sendTradeOffers",
        at = @At("HEAD"))
    private void enchanttweaker$rememberMerchantMetadata(int syncId, TradeOfferList offers, int level, int experience,
        boolean leveled, boolean canRefresh, CallbackInfo ci) {
        ServerPlayerEntity player = (ServerPlayerEntity) (Object) this;
        if (player.currentScreenHandler instanceof MerchantScreenHandler handler && handler.syncId == syncId) {
            // vanilla only keeps these in the packet, so resends would lose them
            handler.setLevelProgress(level);
            handler.setLeveled(leveled);
            handler.setCanRefreshTrades(canRefresh);
        }
    }
}
