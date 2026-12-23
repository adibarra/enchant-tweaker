package com.adibarra.enchanttweaker.mixin.server.capmod;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.Registries;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.VanillaMaxLevelAccess;

/**
 * @description modify enchantment level cap
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class CapmodMixin implements VanillaMaxLevelAccess {
    @Shadow
    @Final
    private Enchantment.Properties properties;

    @Override
    @Unique
    public int enchanttweaker$getVanillaMaxLevel() {
        return properties.maxLevel();
    }

    @ModifyReturnValue(
        method = "getMaxLevel()I",
        at = @At("RETURN"))
    private int enchanttweaker$capmod$modifyMaxLevel(int orig) {
        if (!ETConfig.enabled("capmod_enabled"))
            return orig;
        return ETConfig.getCapmodLevel(Registries.ENCHANTMENT.getId((Enchantment) (Object) this), orig);
    }
}
