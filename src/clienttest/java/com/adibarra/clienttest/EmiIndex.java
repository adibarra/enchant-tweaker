package com.adibarra.clienttest;

import java.util.Collection;
import java.util.List;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.runtime.EmiReloadManager;
import net.minecraft.item.ItemStack;

/** the item stacks emi lists, loaded only when emi is installed */
final class EmiIndex {

    private EmiIndex() {
    }

    /** the indexed stacks, empty while emi is reloading */
    static Collection<ItemStack> stacks() {
        if (!EmiReloadManager.isLoaded())
            return List.of();
        return EmiApi.getIndexStacks().stream().map(EmiStack::getItemStack).toList();
    }
}
