package com.adibarra.enchanttweaker.compat;

import java.lang.reflect.Field;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import mezz.jei.fabric.events.JeiLifecycleEvents;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.resources.Identifier;

/**
 * keeps the jei index in step with enchant tweaker settings by restarting jei
 * the same way a recipe sync does
 */
@Environment(EnvType.CLIENT)
public class ETJeiPlugin implements IModPlugin {
    private static volatile boolean running;
    private static final ETViewerSync SYNC = new ETViewerSync(() -> running, () -> recipeSync().invoker().run());

    /** jei renamed this event during 1.21, so it is found by the shared prefix */
    @SuppressWarnings("unchecked")
    private static Event<Runnable> recipeSync() {
        for (Field field : JeiLifecycleEvents.class.getFields()) {
            if (!field.getName().startsWith("AFTER_RECIPE"))
                continue;
            try {
                return (Event<Runnable>) field.get(null);
            } catch (IllegalAccessException e) {
                throw new IllegalStateException(e);
            }
        }
        throw new IllegalStateException("jei has no recipe sync event");
    }

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath("enchanttweaker", "jei");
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
