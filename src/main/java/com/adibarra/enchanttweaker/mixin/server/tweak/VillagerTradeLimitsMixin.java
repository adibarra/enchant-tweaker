package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.Set;
import java.util.function.Predicate;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description limit villager enchantment trade uses and restock behavior
 * @environment server
 */
@Mixin(
    value = MerchantOffer.class)
public abstract class VillagerTradeLimitsMixin {

    @Shadow
    public abstract ItemStack getResult();

    @Shadow
    public abstract int getUses();

    @Inject(
        method = "isOutOfStock()Z",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$tradeLimits$isDisabled(CallbackInfoReturnable<Boolean> cir) {
        ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(this.getResult());
        if (enchanttweaker$containsAny(enchants, ADUtils::isDisabled)) {
            cir.setReturnValue(true);
            return;
        }
        if (!ETConfig.enabled("villager_trade_limits"))
            return;
        int effectiveMax = enchanttweaker$getEffectiveMaxUses(enchants);
        if (effectiveMax < 0)
            return;
        cir.setReturnValue(effectiveMax == 0 || this.getUses() >= effectiveMax);
    }

    @Inject(
        method = "resetUses()V",
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$tradeLimits$resetUses(CallbackInfo ci) {
        if (!ETConfig.enabled("villager_trade_limits"))
            return;
        ItemEnchantments enchants = EnchantmentHelper.getEnchantmentsForCrafting(this.getResult());
        if (enchants.isEmpty())
            return;
        Set<Identifier> noRestock = ADUtils.parseIds(ETConfig.getOrDefault("enchant_trade_no_restock", ""));
        if (!ETConfig.getOrDefault("enchant_trade_restock", true)
            || enchanttweaker$containsAny(enchants, enchantment -> ADUtils.containsEnchantment(noRestock, enchantment)))
            ci.cancel();
    }

    @Unique
    private static boolean enchanttweaker$containsAny(ItemEnchantments enchants, Predicate<Enchantment> match) {
        for (var entry : enchants.keySet()) {
            if (match.test(entry.value()))
                return true;
        }
        return false;
    }

    @Unique
    private static int enchanttweaker$getEffectiveMaxUses(ItemEnchantments enchants) {
        int globalMax = ETConfig.getOrDefault("enchant_trade_max_uses", -1);
        int effectiveMax = -1;
        for (var entry : enchants.keySet()) {
            Identifier id = ADUtils.id(entry.value());
            int candidate = id == null ? globalMax : enchanttweaker$getPerEnchantMax(id, globalMax);
            if (candidate >= 0)
                effectiveMax = effectiveMax < 0 ? candidate : Math.min(effectiveMax, candidate);
        }
        return effectiveMax;
    }

    @Unique
    private static int enchanttweaker$getPerEnchantMax(Identifier id, int globalMax) {
        int namespacedMax = ETConfig.getOrDefault("trade_" + id, -1);
        if (namespacedMax >= 0)
            return namespacedMax;
        if (Identifier.DEFAULT_NAMESPACE.equals(id.getNamespace())) {
            int legacyMax = ETConfig.getOrDefault("trade_" + id.getPath(), -1);
            if (legacyMax >= 0)
                return legacyMax;
        }
        return globalMax;
    }
}
