package com.adibarra.enchanttweaker.mixin.server.tweak;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.adibarra.enchanttweaker.ETConfig;
import com.adibarra.utils.ADUtils;

/**
 * @description allow tridents to be enchanted with fire aspect, knockback, and
 *              looting
 * @environment server
 */
@Mixin(
    value = Enchantment.class)
public abstract class TridentWeaponsMixin {

    @Inject(
        method = {"canEnchant(Lnet/minecraft/world/item/ItemStack;)Z",
                "isPrimaryItem(Lnet/minecraft/world/item/ItemStack;)Z"},
        at = @At("HEAD"),
        cancellable = true)
    private void enchanttweaker$tridentWeapons$allowFireAspectKnockbackLooting(ItemStack stack,
        CallbackInfoReturnable<Boolean> cir) {
        if (!ETConfig.enabled("trident_weapons"))
            return;
        boolean isTrident = stack.getItem() instanceof TridentItem;
        if (!isTrident)
            return;

        Enchantment enchantment = (Enchantment) (Object) this;
        if (ADUtils.isWeaponDamage(enchantment) || ADUtils.is(enchantment, Enchantments.FIRE_ASPECT)
            || ADUtils.is(enchantment, Enchantments.KNOCKBACK) || ADUtils.is(enchantment, Enchantments.LOOTING)) {
            cir.setReturnValue(true);
        }
    }
}
