package com.adibarra.enchanttweaker.compat;

import me.shedaniel.rei.RoughlyEnoughItemsCoreClient;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.common.plugins.PluginManager;
import me.shedaniel.rei.api.common.registry.ReloadStage;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

/**
 * keeps the roughly enough items index in step with enchant tweaker settings
 */
@Environment(EnvType.CLIENT)
public class ETReiPlugin implements REIClientPlugin {
    private static final ETViewerSync SYNC = new ETViewerSync(() -> !PluginManager.areAnyReloading(),
        () -> RoughlyEnoughItemsCoreClient.reloadPlugins(null, null));

    @Override
    public void preStage(PluginManager<REIClientPlugin> manager, ReloadStage stage) {
        if (stage == ReloadStage.START)
            SYNC.indexing();
    }
}
