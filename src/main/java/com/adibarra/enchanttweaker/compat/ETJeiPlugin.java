package com.adibarra.enchanttweaker.compat;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.fabric.events.JeiLifecycleEvents;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Identifier;

/**
 * keeps the jei index in step with enchant tweaker settings by restarting jei
 * the same way a recipe sync does
 */
@Environment(EnvType.CLIENT)
public class ETJeiPlugin implements IModPlugin {
    private static volatile boolean running;
    private static final ETViewerSync SYNC = new ETViewerSync(() -> running,
        () -> JeiLifecycleEvents.AFTER_RECIPE_SYNC.invoker().run());

    @Override
    public Identifier getPluginUid() {
        return new Identifier("enchanttweaker", "jei");
    }

    /** runs before jei collects its ingredients */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        SYNC.indexing();
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        running = true;
    }

    @Override
    public void onRuntimeUnavailable() {
        running = false;
    }
}
