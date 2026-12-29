package com.adibarra.clienttest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/**
 * drives the client tests that GameTests can't reach on 26.1. it covers the
 * config screen through real mouse and keyboard input in a wide and a narrow
 * window, item tooltips, creative search tab books, any installed recipe
 * viewer, anvil and grindstone screens and joining a dedicated server. run
 * ./gradlew runClientTest, which opens a game window, makes a creative world,
 * runs every check and quits. leave the window alone while it runs. results go
 * to run/clienttest/results.txt as PASS, FAIL and SKIP lines ending with a DONE
 * line, with screenshots in run/clienttest/screenshots. the task fails when a
 * line is FAIL, the DONE line is missing or the game crashes. to cover a recipe
 * viewer, put its jar in run/clienttest/mods
 */
public final class ClientTestDriver implements ClientModInitializer {
    private static final int SETUP_TICKS = 20 * 180;

    private Script script;
    private Phase phase = Phase.LOADING;
    private int waited;

    /** how far the run has got */
    private enum Phase {
        LOADING, TITLE, JOINING, RUNNING, DONE
    }

    /** start watching client ticks */
    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft client) {
        if (script == null)
            script = new Script(client);
        if (phase == Phase.LOADING && client.getOverlay() == null && client.screen != null)
            checkTitle(client);
        else if (phase == Phase.TITLE && script.tick())
            createWorld(client);
        else if (phase == Phase.JOINING && inWorld(client))
            start(client);
        else if (phase == Phase.RUNNING && script.tick())
            stop(client);
        else if ((phase == Phase.LOADING || phase == Phase.JOINING) && ++waited > SETUP_TICKS)
            giveUp(client);
    }

    private static boolean inWorld(Minecraft client) {
        return client.level != null && client.player != null && client.screen == null;
    }

    /** queue the checks that need no world */
    private void checkTitle(Minecraft client) {
        phase = Phase.TITLE;
        client.options.pauseOnLostFocus = false;
        Input input = new Input(client);
        new PickerChecks(client, script, input, new ConfigScreenDriver(client, script, input)).plan("title");
    }

    /** make a peaceful creative world with cheats on */
    private void createWorld(Minecraft client) {
        String name = "clienttest-" + System.currentTimeMillis();
        LevelSettings info = new LevelSettings(name, GameType.CREATIVE,
            new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true,
            WorldDataConfiguration.DEFAULT);
        WorldOptions options = new WorldOptions(1L, false, false);
        client.createWorldOpenFlows().createFreshLevel(name, info, options, WorldPresets::createNormalWorldDimensions,
            client.screen);
        phase = Phase.JOINING;
        waited = 0;
    }

    /** queue every check once the player is in the world */
    private void start(Minecraft client) {
        phase = Phase.RUNNING;
        Input input = new Input(client);
        ConfigScreenDriver config = new ConfigScreenDriver(client, script, input);
        ConfigScreenChecks screen = new ConfigScreenChecks(client, script, input, config);
        script.step("let the world settle", 60, () -> script.check("creative world loads", client.player.isCreative(),
            "world " + client.level.dimension().identifier()));
        screen.plan(Layout.WIDE);
        screen.plan(Layout.NARROW);
        new PickerChecks(client, script, input, config).plan("world");
        ItemChecks items = new ItemChecks(client, script, input, config);
        items.plan();
        new MenuChecks(client, script, input, command -> runAsServer(client.getSingleplayerServer(), command))
            .plan("world");
        new ServerChecks(client, script, input, items).plan();
    }

    private static void runAsServer(MinecraftServer server, String command) {
        server.execute(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command));
    }

    private void stop(Minecraft client) {
        phase = Phase.DONE;
        script.check("the mod's screens draw no invisible text", Input.INVISIBLE.isEmpty(), "" + Input.INVISIBLE);
        script.finish();
        client.stop();
    }

    private void giveUp(Minecraft client) {
        script.check("reach a world", false,
            "still on " + ConfigScreenDriver.describe(client.screen) + " after " + SETUP_TICKS + " ticks");
        stop(client);
    }
}
