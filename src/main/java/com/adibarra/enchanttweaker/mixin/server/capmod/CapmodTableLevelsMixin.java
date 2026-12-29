package com.adibarra.enchanttweaker.mixin.server.capmod;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.inventory.EnchantmentMenu;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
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
    value = EnchantmentMenu.class)
public abstract class CapmodTableLevelsMixin {

    /**
     * scales every rolled entry, which covers both the table hint and the applied
     * enchantments
     */
    @ModifyReturnValue(
        method = "getEnchantmentList(Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/item/ItemStack;II)Ljava/util/List;",
        at = @At("RETURN"))
    private List<EnchantmentInstance> enchanttweaker$capmod$raiseTableLevels(List<EnchantmentInstance> entries) {
        if (ETConfig.enabled("capmod_enabled") && ETConfig.enabled("capmod_table_levels"))
            entries.replaceAll(entry -> enchanttweaker$scale(entry));
        return entries;
    }

    /**
     * scales a rolled level by the raised cap over the vanilla maximum, rounded and
     * never past the cap. entries without a raised cap stay as they are
     */
    @Unique
    private static EnchantmentInstance enchanttweaker$scale(EnchantmentInstance entry) {
        int vanilla = ((VanillaMaxLevelAccess) (Object) entry.enchantment().value())
            .enchanttweaker$getVanillaMaxLevel();
        int cap = ETConfig.getCapmodLevel(ADUtils.id(entry.enchantment().value()), vanilla);
        if (cap <= vanilla)
            return entry;
        int level = Math.round((float) entry.level() * cap / vanilla);
        return new EnchantmentInstance(entry.enchantment(), Math.min(cap, level));
    }
}
