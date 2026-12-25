package com.adibarra.enchanttweaker.mixin.server.registry;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.entry.RegistryEntry;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.adibarra.enchanttweaker.EnchantmentEntryAccess;

/**
 * remembers the registry entry of each enchantment, because enchantments are
 * loaded per world and have no fixed instances to compare with
 */
@Mixin(
    value = Enchantment.class)
public abstract class EnchantmentEntryMixin implements EnchantmentEntryAccess {
    @Unique
    private @Nullable RegistryEntry<Enchantment> enchanttweaker$entry;

    @Override
    @Unique
    public @Nullable RegistryEntry<Enchantment> enchanttweaker$getEntry() {
        return enchanttweaker$entry;
    }

    @Override
    @Unique
    public void enchanttweaker$setEntry(RegistryEntry<Enchantment> entry) {
        enchanttweaker$entry = entry;
    }
}
