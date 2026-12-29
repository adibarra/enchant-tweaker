package com.adibarra.enchanttweaker.mixin.server.registry;

import net.minecraft.core.Holder;
import net.minecraft.world.item.enchantment.Enchantment;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import com.adibarra.enchanttweaker.EnchantmentHolderAccess;

/**
 * remembers the registry entry of each enchantment, because enchantments are
 * loaded per world and have no fixed instances to compare with
 */
@Mixin(
    value = Enchantment.class)
public abstract class EnchantmentHolderMixin implements EnchantmentHolderAccess {
    @Unique
    private @Nullable Holder<Enchantment> enchanttweaker$entry;

    @Override
    @Unique
    public @Nullable Holder<Enchantment> enchanttweaker$getEntry() {
        return enchanttweaker$entry;
    }

    @Override
    @Unique
    public void enchanttweaker$setEntry(Holder<Enchantment> entry) {
        enchanttweaker$entry = entry;
    }
}
