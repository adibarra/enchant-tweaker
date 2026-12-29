package com.adibarra.enchanttweaker.mixin.server.tweak;

import java.util.List;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.Enchantments;
import net.minecraft.enchantment.effect.EnchantmentEffectEntry;
import net.minecraft.enchantment.effect.EnchantmentEntityEffect;
import net.minecraft.enchantment.effect.entity.ApplyExhaustionEnchantmentEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.enchanttweaker.EnchantmentEffects;
import com.adibarra.utils.ADUtils;

/**
 * @description let lunge work without using hunger
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class FreeLungeMixin {

    @ModifyExpressionValue(
        method = "onPiercingAttack(Lnet/minecraft/server/world/ServerWorld;ILnet/minecraft/enchantment/EnchantmentEffectContext;Lnet/minecraft/entity/Entity;)V",
        at = @At(
            value = "INVOKE",
            target = "Lnet/minecraft/enchantment/Enchantment;getEffect(Lnet/minecraft/component/ComponentType;)Ljava/util/List;"))
    private List<EnchantmentEffectEntry<EnchantmentEntityEffect>> enchanttweaker$freeLunge$noHunger(
        List<EnchantmentEffectEntry<EnchantmentEntityEffect>> effects) {
        return enchanttweaker$isFreeLunge()
            ? EnchantmentEffects.without(effects, ApplyExhaustionEnchantmentEffect.class)
            : effects;
    }

    @Unique
    private boolean enchanttweaker$isFreeLunge() {
        return ETConfig.enabled("free_lunge") && ADUtils.is((Enchantment) (Object) this, Enchantments.LUNGE);
    }
}
