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

    @Override
    public void onInitializeClient() {
        ClientPlayConnectionEvents.INIT
            .register((handler, client) -> ETConfig.beginConnection(client.isIntegratedServerRunning()));

        ClientPlayNetworking.registerGlobalReceiver(ConfigSyncPayload.ID, (payload, context) -> {
            if (payload.version() != ConfigSyncPayload.PROTOCOL_VERSION) {
                LOGGER.warn("{}Unsupported config protocol {}. Using vanilla server behavior.", EnchantTweaker.PREFIX,
                    payload.version());
                ETConfig.markUnsupported();
                return;
            }
            ETConfig.syncConfigFrom(payload.configData());
        });

        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> {
            if (ETConfig.connectionState() == ETConfig.ConnectionState.WAITING)
                ETConfig.markUnsupported();
        });

        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            if (ETConfig.connectionState() != ETConfig.ConnectionState.LOCAL)
                ETConfig.restoreLocalConfig();
        });
    }
}
