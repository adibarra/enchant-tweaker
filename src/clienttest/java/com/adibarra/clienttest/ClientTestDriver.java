package com.adibarra.clienttest;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.DataConfiguration;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.GameMode;
import net.minecraft.world.gen.GeneratorOptions;
import net.minecraft.world.gen.WorldPresets;
import net.minecraft.world.level.LevelInfo;
import net.minecraft.world.rule.GameRules;

/**
 * drives the client tests that GameTests can't reach on 1.21.11. it covers the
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

    private void tick(MinecraftClient client) {
        if (script == null)
            script = new Script(client);
        if (phase == Phase.LOADING && client.getOverlay() == null && client.currentScreen != null)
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

    private static boolean inWorld(MinecraftClient client) {
        return client.world != null && client.player != null && client.currentScreen == null;
    }

    /** queue the checks that need no world */
    private void checkTitle(MinecraftClient client) {
        phase = Phase.TITLE;
        client.options.pauseOnLostFocus = false;
        Input input = new Input(client);
        new PickerChecks(client, script, input, new ConfigScreenDriver(client, script, input)).plan("title");
    }

    /** make a peaceful creative world with cheats on */
    private void createWorld(MinecraftClient client) {
        String name = "clienttest-" + System.currentTimeMillis();
        GameRules rules = new GameRules(DataConfiguration.SAFE_MODE.enabledFeatures());
        LevelInfo info = new LevelInfo(name, GameMode.CREATIVE, false, Difficulty.PEACEFUL, true, rules,
            DataConfiguration.SAFE_MODE);
        GeneratorOptions options = new GeneratorOptions(1L, false, false);
        client.createIntegratedServerLoader().createAndStart(name, info, options, WorldPresets::createDemoOptions,
            client.currentScreen);
        phase = Phase.JOINING;
        waited = 0;
    }

    /** queue every check once the player is in the world */
    private void start(MinecraftClient client) {
        phase = Phase.RUNNING;
        Input input = new Input(client);
        ConfigScreenDriver config = new ConfigScreenDriver(client, script, input);
        ConfigScreenChecks screen = new ConfigScreenChecks(client, script, input, config);
        script.step("let the world settle", 60, () -> script.check("creative world loads", client.player.isCreative(),
            "world " + client.world.getRegistryKey().getValue()));
        screen.plan(Layout.WIDE);
        screen.plan(Layout.NARROW);
        new PickerChecks(client, script, input, config).plan("world");
        ItemChecks items = new ItemChecks(client, script, input, config);
        items.plan();
        new MenuChecks(client, script, input, command -> runAsServer(client.getServer(), command)).plan("world");
        new ServerChecks(client, script, input, items).plan();
    }

    private static void runAsServer(MinecraftServer server, String command) {
        server.execute(() -> server.getCommandManager().parseAndExecute(server.getCommandSource(), command));
    }

    private void stop(MinecraftClient client) {
        phase = Phase.DONE;
        script.check("the mod's screens draw no invisible text", Input.INVISIBLE.isEmpty(), "" + Input.INVISIBLE);
        script.finish();
        client.scheduleStop();
    }

    private void giveUp(MinecraftClient client) {
        script.check("reach a world", false,
            "still on " + ConfigScreenDriver.describe(client.currentScreen) + " after " + SETUP_TICKS + " ticks");
        stop(client);
    }
}
