package com.adibarra.clienttest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.ScreenshotRecorder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * a queue of steps run one per client tick and at most one per drawn frame,
 * since a slow client runs several ticks between frames. it writes PASS, FAIL
 * and SKIP lines to results.txt in the run directory and screenshots next to it
 */
public final class Script {
    private static final Logger LOGGER = LoggerFactory.getLogger("Enchant Tweaker Client Tests");
    private static final int TIMEOUT = 600;
    private static boolean drawn = true;

    private final MinecraftClient client;
    private final Path results;
    private final ArrayDeque<Step> steps = new ArrayDeque<>();
    private final List<String> lines = new ArrayList<>();
    private String section = "setup";
    private int wait;
    private int tries;
    private int shots;
    private int passed;
    private int failed;

    /** an action retried every tick until it reports done, then a pause */
    private record Step(String name, int after, int limit, BooleanSupplier action) {
    }

    /** let the next step run */
    public static void frameDrawn() {
        drawn = true;
    }

    /** start an empty script that reports into the client's run directory */
    Script(MinecraftClient client) {
        this.client = client;
        results = client.runDirectory.toPath().resolve("results.txt");
        write();
    }

    /** queue an action that runs once, then waits the given ticks */
    void step(String name, int after, Runnable action) {
        steps.add(new Step(name, after, TIMEOUT, () -> {
            action.run();
            return true;
        }));
    }

    /** queue a condition polled every tick until true or timed out */
    void until(String name, int after, BooleanSupplier done) {
        until(name, after, TIMEOUT, done);
    }

    /** queue a condition with its own limit in ticks */
    void until(String name, int after, int limit, BooleanSupplier done) {
        steps.add(new Step(name, after, limit, done));
    }

    /** queue a new section name for the lines that follow */
    void section(String name) {
        step("start " + name, 0, () -> section = name);
    }

    /** record a pass or fail with the evidence behind it */
    void check(String name, boolean ok, String evidence) {
        if (ok)
            passed++;
        else
            failed++;
        record((ok ? "PASS" : "FAIL") + " | " + section + " | " + name + " | " + evidence);
    }

    /** record a check that can't run in this setup */
    void skip(String name, String reason) {
        record("SKIP | " + section + " | " + name + " | " + reason);
    }

    /** save the last drawn frame as a numbered screenshot */
    void shot(String name) {
        String file = String.format("%02d-%s-%s.png", ++shots, section, name);
        ScreenshotRecorder.saveScreenshot(client.runDirectory, file, client.getFramebuffer(), 1, message -> {
        });
    }

    /**
     * run the due step and report whether every step has finished. a step that
     * throws or times out fails and the script moves on
     */
    boolean tick() {
        if (wait > 0) {
            wait--;
            return false;
        }
        if (!drawn)
            return false;
        Step step = steps.peek();
        if (step == null)
            return true;
        drawn = false;
        boolean done;
        try {
            done = step.action().getAsBoolean();
        } catch (RuntimeException e) {
            LOGGER.error("Step '{}' threw", step.name(), e);
            check(step.name(), false, "threw " + e);
            done = true;
        }
        if (!done && ++tries > step.limit()) {
            check(step.name(), false, "gave up after " + step.limit() + " ticks");
            done = true;
        }
        if (done) {
            steps.poll();
            tries = 0;
            wait = step.after();
        }
        return false;
    }

    /** write the DONE line that marks a finished run */
    void finish() {
        record("DONE | " + passed + " passed | " + failed + " failed");
    }

    private void record(String line) {
        LOGGER.info(line);
        lines.add(line);
        write();
    }

    private void write() {
        try {
            Files.write(results, lines);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
