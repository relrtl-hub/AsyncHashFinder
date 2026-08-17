package com.asyncfinder;

import com.asyncfinder.engine.AsyncEngine;
import com.asyncfinder.server.WebServer;

public class Application {

    public static void main(String[] args) {
        int workers = 4;
        long sleepMs = 10;
        int arraySize = 1000;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--workers" -> workers = Integer.parseInt(args[++i]);
                case "--sleep" -> sleepMs = Long.parseLong(args[++i]);
                case "--size" -> arraySize = Integer.parseInt(args[++i]);
            }
        }

        System.out.println("Starting Async Hash Finder");
        System.out.println("  Workers:     " + workers);
        System.out.println("  Sleep:       " + sleepMs + "ms");
        System.out.println("  Array Size:  " + arraySize);

        AsyncEngine engine = new AsyncEngine(workers, sleepMs, arraySize);
        WebServer server = new WebServer(engine, 7070);
        server.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            System.out.println("Shutting down...");
            server.stop();
            engine.shutdown();
        }));
    }
}
