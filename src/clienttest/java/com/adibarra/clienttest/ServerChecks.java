package com.adibarra.clienttest;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.world.item.enchantment.Enchantments;

import com.adibarra.enchanttweaker.ETConfig;

/**
 * joins a dedicated server whose settings differ from the client's own, changes
 * one while connected and leaves again
 */
final class ServerChecks {
    private static final int START_TICKS = 20 * 180;
    private static final String CAP = "sharpness";

    private final Minecraft client;
    private final Script script;
    private final ItemChecks items;
    private final MenuChecks menus;
    private ServerProcess server;

    /** check a server with the shared input and item checks */
    ServerChecks(Minecraft client, Script script, Input input, ItemChecks items) {
        this.client = client;
        this.script = script;
        this.items = items;
        menus = new MenuChecks(client, script, input, command -> server.run(command));
    }

    /** queue the whole visit, starting from a world with a sharpness cap of 10 */
    void plan() {
        script.section("server");
        leave();
        script.step("start a server", 20,
            () -> server = new ServerProcess(client.gameDirectory.toPath().resolve("server")));
        script.until("wait for the server", 5, START_TICKS, () -> server.ready());
        script.step("change the server's settings", 20, () -> {
            server.run("et config capmod_enabled true");
            server.run("et config " + CAP + " 7");
        });
        script.step("join the server", 5, () -> {
            ServerData info = new ServerData("clienttest", server.address(), ServerData.Type.OTHER);
            ConnectScreen.startConnecting(client.screen, client, ServerAddress.parseString(server.address()), info,
                false, null);
        });
        script.until("reach the server's world", 40, START_TICKS,
            () -> client.level != null && client.player != null && client.screen == null);
        script.step("check the synced settings", 1, () -> script.check("joining uses the server's sharpness cap of 7",
            ETConfig.connectionState() == ETConfig.ConnectionState.SYNCED && cap() == 7 && savedCap(), state()));
        items.tooltip(Enchantments.SHARPNESS, 9, "Sharpness IX / VII");
        items.creative("sharpness", Enchantments.SHARPNESS, 7);
        script.step("raise the server's cap", 20, () -> server.run("et config " + CAP + " 8"));
        script.step("check the live change", 1, () -> script
            .check("a change on the server reaches the connected client", cap() == 8 && savedCap(), state()));
        menus.plan("server");
        script.section("server");
        leave();
        script
            .step("check the restored settings", 1,
                () -> script.check("leaving brings back the client's own settings",
                    ETConfig.connectionState() == ETConfig.ConnectionState.LOCAL && ETConfig.getOrDefault(CAP, -1) == 10
                        && savedCap(),
                    "state " + ETConfig.connectionState() + " cap " + ETConfig.getOrDefault(CAP, -1)));
        script.step("stop the server", 1, () -> server.run("stop"));
        script.until("wait for the server to stop", 1, () -> server.stopped());
        script.step("check the server's exit", 1,
            () -> script.check("the server stops cleanly", server.exitCode() == 0, "exit " + server.exitCode()));
    }

    /** disconnect the way the pause menu does */
    private void leave() {
        script.step("leave the world", 5,
            () -> client.schedule(() -> client.disconnectFromWorld(ClientLevel.DEFAULT_QUIT_MESSAGE)));
        script.until("wait for the title screen", 20,
            () -> client.level == null && client.screen != null && client.getOverlay() == null);
        script.step("show the title screen", 5, () -> client.setScreen(new TitleScreen()));
    }

    private static int cap() {
        return ItemChecks.entry(Enchantments.SHARPNESS).value().getMaxLevel();
    }

    private static boolean savedCap() {
        return ConfigScreenDriver.fileHas(CAP, "10");
    }

    private static String state() {
        return "state " + ETConfig.connectionState() + " cap " + cap() + " saved " + ConfigScreenDriver.fileValue(CAP);
    }
}
