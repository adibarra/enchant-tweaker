package com.adibarra.clienttest;

import java.util.Collection;
import java.util.List;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/** a jei plugin that keeps the jei runtime to read the item stacks it lists */
public final class JeiIndex implements IModPlugin {
    private static volatile IJeiRuntime runtime;

    /** the listed item stacks, empty while jei has no runtime */
    static Collection<ItemStack> stacks() {
        IJeiRuntime current = runtime;
        return current == null ? List.of() : current.getIngredientManager().getAllItemStacks();
    }

    /** the plugin id */
    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath("enchanttweaker-clienttest", "index");
    }

    /** keep the runtime once jei has indexed the world */
    @Override
    public void onRuntimeAvailable(IJeiRuntime available) {
        runtime = available;
    }

    /** drop the runtime when jei shuts it down */
    @Override
    public void onRuntimeUnavailable() {
        runtime = null;
    }
}
