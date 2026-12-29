package com.adibarra.enchanttweaker.mixin.server.registry;

import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.adibarra.enchanttweaker.EnchantmentHolderAccess;

/** tells enchantments which registry entry they are bound to */
@Mixin(
    value = Holder.Reference.class)
public abstract class HolderReferenceMixin {

    @SuppressWarnings("unchecked")
    @Inject(
        method = "bindValue(Ljava/lang/Object;)V",
        at = @At("TAIL"))
    private void enchanttweaker$registry$bindEnchantment(Object value, CallbackInfo ci) {
        if (value instanceof Enchantment enchantment)
            ((EnchantmentHolderAccess) (Object) enchantment)
                .enchanttweaker$setEntry((Holder<Enchantment>) (Object) this);
    }
}
