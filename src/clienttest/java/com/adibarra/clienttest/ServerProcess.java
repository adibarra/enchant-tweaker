package com.adibarra.clienttest;

import java.io.IOException;
import java.io.PrintStream;
import java.io.UncheckedIOException;
import java.lang.management.ManagementFactory;
import java.net.ServerSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * a dedicated server in its own process and directory, started with the
 * client's java and classpath. it dies with the client
 */
final class ServerProcess {
    private final Path log;
    private final int port;
    private final Process process;
    private final PrintStream console;

    /** start a flat creative world that accepts the offline test player */
    ServerProcess(Path directory) {
        log = directory.resolve("output.log");
        try {
            Files.createDirectories(directory);
            try (ServerSocket socket = new ServerSocket(0)) {
                port = socket.getLocalPort();
            }
            Files.writeString(directory.resolve("eula.txt"), "eula=true\n");
            Files.write(directory.resolve("server.properties"),
                List.of("server-ip=127.0.0.1", "server-port=" + port, "online-mode=false",
                    "level-type=minecraft\\:flat", "gamemode=creative", "difficulty=peaceful", "spawn-protection=0",
                    "view-distance=4", "simulation-distance=4"));
            Path arguments = directory.resolve("java.args");
            Files.write(arguments, arguments());
            String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
            process = new ProcessBuilder(java, "@" + arguments.toAbsolutePath(), "nogui").directory(directory.toFile())
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Runtime.getRuntime().addShutdownHook(new Thread(process::destroyForcibly));
        console = new PrintStream(process.getOutputStream(), true, StandardCharsets.UTF_8);
    }

    /** the client's launch arguments with the server entry point */
    private static List<String> arguments() {
        List<String> arguments = new ArrayList<>(List.of("-Xmx1G"));
        for (String argument : ManagementFactory.getRuntimeMXBean().getInputArguments()) {
            if (argument.startsWith("-Dfabric.dli."))
                arguments.add(quote(argument.replace("KnotClient", "KnotServer").replace("env=client", "env=server")));
        }
        arguments.add("-cp");
        arguments.add(quote(ManagementFactory.getRuntimeMXBean().getClassPath()));
        arguments.add("net.fabricmc.devlaunchinjector.Main");
        return arguments;
    }

    private static String quote(String argument) {
        return '"' + argument.replace("\\", "\\\\") + '"';
    }

    /** the address the client joins */
    String address() {
        return "127.0.0.1:" + port;
    }

    /** whether players can join, failing at once when the server died */
    boolean ready() {
        String output = output();
        if (!process.isAlive())
            throw new IllegalStateException("the server exited with " + process.exitValue() + ", see " + log);
        return output.contains("Done (");
    }

    /** run a command as the server console */
    void run(String command) {
        console.println(command);
    }

    /** whether the process has ended */
    boolean stopped() {
        return !process.isAlive();
    }

    /** the exit code of a stopped server */
    int exitCode() {
        return process.exitValue();
    }

    private String output() {
        try {
            return Files.readString(log);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
