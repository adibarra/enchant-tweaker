package com.adibarra.enchanttweaker;

import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jetbrains.annotations.Nullable;

/** lets an enchantment report the registry entry it was loaded under */
public interface EnchantmentHolderAccess {
    /** the entry this enchantment is bound to, or null before its registry loads */
    @Nullable
    Holder<Enchantment> enchanttweaker$getEntry();

    /** remember the entry this enchantment is bound to */
    void enchanttweaker$setEntry(Holder<Enchantment> entry);
}
