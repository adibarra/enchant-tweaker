package com.adibarra.clienttest;

import java.util.Collection;
import java.util.List;

import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.plugins.PluginManager;
import net.minecraft.world.item.ItemStack;

/** the item stacks roughly enough items lists, loaded only if installed */
final class ReiIndex {

    private ReiIndex() {
    }

    /** the listed item stacks, empty while a plugin is reloading */
    static Collection<ItemStack> stacks() {
        if (PluginManager.areAnyReloading())
            return List.of();
        return EntryRegistry.getInstance().getEntryStacks().<Object>map(EntryStack::getValue)
            .filter(ItemStack.class::isInstance).map(ItemStack.class::cast).toList();
    }
}
