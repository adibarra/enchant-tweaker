package com.adibarra.enchanttweaker.mixin.server.tweak;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * @description change how often vanilla enchantments are picked by enchanting
 *              tables and enchanted loot
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class EnchantWeightsMixin {

    @ModifyReturnValue(
        method = "getWeight()I",
        at = @At("RETURN"))
    private int enchanttweaker$enchantWeights$modifyWeight(int orig) {
        if (!ETConfig.enabled("enchant_weights_enabled"))
            return orig;
        Identifier id = Registries.ENCHANTMENT.getId((Enchantment) (Object) this);
        if (id == null || !Identifier.DEFAULT_NAMESPACE.equals(id.getNamespace()))
            return orig;
        int weight = ETConfig.getOrDefault("weight_" + id.getPath(), -1);
        return weight < 0 ? orig : weight;
    }
}
