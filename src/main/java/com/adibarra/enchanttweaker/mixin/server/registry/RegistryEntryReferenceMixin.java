package com.adibarra.enchanttweaker.mixin.server.registry;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.entry.RegistryEntry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.adibarra.enchanttweaker.EnchantmentEntryAccess;

/** tells enchantments which registry entry they are bound to */
@Mixin(
    value = RegistryEntry.Reference.class)
public abstract class RegistryEntryReferenceMixin {

    @SuppressWarnings("unchecked")
    @Inject(
        method = "setValue(Ljava/lang/Object;)V",
        at = @At("TAIL"))
    private void enchanttweaker$registry$bindEnchantment(Object value, CallbackInfo ci) {
        if (value instanceof Enchantment enchantment)
            ((EnchantmentEntryAccess) (Object) enchantment)
                .enchanttweaker$setEntry((RegistryEntry<Enchantment>) (Object) this);
    }
}
