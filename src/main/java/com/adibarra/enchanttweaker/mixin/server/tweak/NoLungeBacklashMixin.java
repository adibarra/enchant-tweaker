package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.enchantment.ConditionalEffect;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.effects.ChangeItemDamage;
import net.minecraft.world.item.enchantment.effects.EnchantmentEntityEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.EnchantmentEffects;
import com.adibarra.utils.ADUtils;

/**
 * @description stop lunge from wearing down the spear
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class NoLungeBacklashMixin {

    @ModifyExpressionValue(
        method = "doPostPiercingAttack(Lnet/minecraft/server/level/ServerLevel;ILnet/minecraft/world/item/enchantment/EnchantedItemInUse;Lnet/minecraft/world/entity/Entity;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/Enchantment;getEffects(Lnet/minecraft/core/component/DataComponentType;)Ljava/util/List;"))
    private List<ConditionalEffect<EnchantmentEntityEffect>> enchanttweaker$noLungeBacklash$noBacklash(
        List<ConditionalEffect<EnchantmentEntityEffect>> effects) {
        if (!ETConfig.enabled("no_lunge_backlash") || !ADUtils.is((Enchantment) (Object) this, Enchantments.LUNGE))
            return effects;
        return EnchantmentEffects.without(effects, ChangeItemDamage.class);
    }
}
