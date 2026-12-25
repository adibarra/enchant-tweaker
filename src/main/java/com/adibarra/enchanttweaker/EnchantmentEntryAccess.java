package com.adibarra.enchanttweaker;

import net.minecraft.enchantment.Enchantment;
import net.minecraft.registry.entry.RegistryEntry;
import org.jetbrains.annotations.Nullable;

/** lets an enchantment report the registry entry it was loaded under */
public interface EnchantmentEntryAccess {
    /** the entry this enchantment is bound to, or null before its registry loads */
    @Nullable
    RegistryEntry<Enchantment> enchanttweaker$getEntry();

    /** remember the entry this enchantment is bound to */
    void enchanttweaker$setEntry(RegistryEntry<Enchantment> entry);
}
