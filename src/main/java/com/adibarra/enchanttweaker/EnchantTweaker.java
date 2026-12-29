package com.adibarra.enchanttweaker;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.adibarra.enchanttweaker.network.ConfigSyncPayload;

public class EnchantTweaker implements ModInitializer {

    public static final String MOD_NAME = "EnchantTweaker";
    public static final String MOD_ID = "enchanttweaker";
    public static final String PREFIX = "[" + MOD_NAME + "] ";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_NAME);

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.clientboundPlay().register(ConfigSyncPayload.ID, ConfigSyncPayload.CODEC);

        ServerLifecycleEvents.SERVER_STARTING.register(ETConfig::enterWorld);
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> ETConfig.leaveWorld());

        ServerLifecycleEvents.END_DATA_PACK_RELOAD
            .register((server, resources, success) -> EnforcedAttributes.tagsReloaded());

        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (ServerPlayNetworking.canSend(handler.getPlayer(), ConfigSyncPayload.ID)) {
                ServerPlayNetworking.send(handler.getPlayer(), new ConfigSyncPayload(ETConfig.serverValues()));
            }
        });

        ETCommands.registerCommands();
        ETCommands.registerEventListeners();

        if (ETConfig.startupEnabled()) {
            AnvilRepairHandler.register();

            LOGGER.info(PREFIX + "Ready to go! Applied {} Mixins.", ETMixinPlugin.getNumMixins());
        }
    }
}
