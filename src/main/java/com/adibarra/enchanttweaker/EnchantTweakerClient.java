package com.adibarra.enchanttweaker;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import com.adibarra.enchanttweaker.network.ConfigSyncPayload;

@Environment(EnvType.CLIENT)
public class EnchantTweakerClient implements ClientModInitializer {

    private static final Logger LOGGER = LoggerFactory.getLogger(EnchantTweaker.MOD_NAME);
    private static volatile long connectionGeneration;

    @Override
    public void onInitializeClient() {
        ClientPlayConnectionEvents.INIT.register((handler, client) -> {
            connectionGeneration++;
            ETConfig.beginConnection(client.isIntegratedServerRunning());
        });

        ClientPlayNetworking.registerGlobalReceiver(ConfigSyncPayload.ID, (payload, context) -> {
            long generation = connectionGeneration;
            context.client().execute(() -> {
                if (generation != connectionGeneration)
                    return;
                if (payload.version() != ConfigSyncPayload.PROTOCOL_VERSION) {
                    LOGGER.warn("{}Unsupported config protocol {}. Using vanilla server behavior.",
                        EnchantTweaker.PREFIX, payload.version());
                    ETConfig.markUnsupported();
                    return;
                }
                ETConfig.syncConfigFrom(payload.configData());
            });
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (ETConfig.connectionState() == ETConfig.ConnectionState.WAITING)
                ETConfig.markUnsupported();
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            connectionGeneration++;
            if (ETConfig.connectionState() != ETConfig.ConnectionState.LOCAL)
                ETConfig.restoreLocalConfig();
        });
    }
}
