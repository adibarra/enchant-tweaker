package com.adibarra.enchanttweaker.compat;

import dev.emi.emi.api.EmiInitRegistry;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.runtime.EmiReloadManager;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/** keeps the emi index in step with enchant tweaker settings */
@Environment(EnvType.CLIENT)
public class ETEmiPlugin implements EmiPlugin {
    private static final ETViewerSync SYNC = new ETViewerSync(EmiReloadManager::isLoaded, EmiReloadManager::reload);

    @Override
    public void initialize(EmiInitRegistry registry) {
        SYNC.indexing();
    }

    @Override
    public void register(EmiRegistry registry) {
    }
}
