package com.adibarra.enchanttweaker.compat;

import java.util.List;
import java.util.function.BooleanSupplier;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * refreshes the creative tabs and a recipe viewer when the effective gameplay
 * settings change after the viewer indexed the current world
 */
@Environment(EnvType.CLIENT)
public final class ETViewerSync {
    private final BooleanSupplier idle;
    private final Runnable refresh;
    private volatile long revision = -1;

    /**
     * watches the settings for one viewer from join to disconnect
     *
     * @param idle
     *            whether the viewer can refresh right now
     * @param refresh
     *            rebuilds the viewer's item list
     */
    public ETViewerSync(BooleanSupplier idle, Runnable refresh) {
        this.idle = idle;
        this.refresh = refresh;
        ClientPlayConnectionEvents.INIT.register((handler, client) -> revision = -1);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    /** records the settings the viewer is about to read */
    public void indexing() {
        revision = ETConfig.gameplayRevision();
    }

    private void tick(Minecraft client) {
        long current = ETConfig.gameplayRevision();
        if (client.level == null || revision == -1 || revision == current || !idle.getAsBoolean())
            return;
        revision = current;
        refreshCreativeTabs(client);
        refresh.run();
    }

    /** rebuilds the tabs and their search index, which the game does together */
    private static void refreshCreativeTabs(Minecraft client) {
        ClientPacketListener handler = client.player.connection;
        RegistryAccess registries = client.level.registryAccess();
        if (!CreativeModeTabs.tryRebuildTabContents(handler.enabledFeatures(),
            client.player.canUseGameMasterBlocks() && client.options.operatorItemsTab().get(), registries))
            return;
        List<ItemStack> stacks = List.copyOf(CreativeModeTabs.searchTab().getDisplayItems());
        handler.searchTrees().updateCreativeTooltips(registries, stacks);
        handler.searchTrees().updateCreativeTags(stacks);
    }
}
