package com.adibarra.enchanttweaker.mixin.server.capmod;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.enchantment.EnchantmentLevelEntry;
import net.minecraft.screen.EnchantmentScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.VanillaMaxLevelAccess;
import com.adibarra.utils.ADUtils;

/**
 * @description scale enchanting table levels up to raised level caps, so the
 *              top vanilla roll reaches the new cap
 * @environment server
 */
@Mixin(
    value = EnchantmentScreenHandler.class)
public abstract class CapmodTableLevelsMixin {

    /**
     * scales every rolled entry, which covers both the table hint and the applied
     * enchantments
     */
    @ModifyReturnValue(
        method = "generateEnchantments(Lnet/minecraft/registry/DynamicRegistryManager;Lnet/minecraft/item/ItemStack;II)Ljava/util/List;",
        at = @At("RETURN"))
    private List<EnchantmentLevelEntry> enchanttweaker$capmod$raiseTableLevels(List<EnchantmentLevelEntry> entries) {
        if (ETConfig.enabled("capmod_enabled") && ETConfig.enabled("capmod_table_levels"))
            entries.replaceAll(entry -> enchanttweaker$scale(entry));
        return entries;
    }

    /**
     * scales a rolled level by the raised cap over the vanilla maximum, rounded and
     * never past the cap. entries without a raised cap stay as they are
     */
    @Unique
    private static EnchantmentLevelEntry enchanttweaker$scale(EnchantmentLevelEntry entry) {
        int vanilla = ((VanillaMaxLevelAccess) (Object) entry.enchantment().value())
            .enchanttweaker$getVanillaMaxLevel();
        int cap = ETConfig.getCapmodLevel(ADUtils.id(entry.enchantment().value()), vanilla);
        if (cap <= vanilla)
            return entry;
        int level = Math.round((float) entry.level() * cap / vanilla);
        return new EnchantmentLevelEntry(entry.enchantment(), Math.min(cap, level));
    }
}
