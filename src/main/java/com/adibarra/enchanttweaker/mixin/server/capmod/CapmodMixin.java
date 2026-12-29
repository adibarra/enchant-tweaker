package com.adibarra.enchanttweaker.mixin.server.capmod;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.VanillaMaxLevelAccess;
import com.adibarra.utils.ADUtils;

/**
 * @description modify enchantment level cap
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class CapmodMixin implements VanillaMaxLevelAccess {
    @Shadow
    @Final
    private Enchantment.EnchantmentDefinition definition;

    @Override
    @Unique
    public int enchanttweaker$getVanillaMaxLevel() {
        return definition.maxLevel();
    }

    @ModifyReturnValue(
        method = "getMaxLevel()I",
        at = @At("RETURN"))
    private int enchanttweaker$capmod$modifyMaxLevel(int orig) {
        if (!ETConfig.enabled("capmod_enabled"))
            return orig;
        return ETConfig.getCapmodLevel(ADUtils.id((Enchantment) (Object) this), orig);
    }
}
