package com.asyncfinder.server;

import com.asyncfinder.engine.AsyncEngine;
import com.asyncfinder.engine.ComparisonEntry;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.staticfiles.Location;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

public class WebServer {

    private final AsyncEngine engine;
    private final Javalin app;
    private final ObjectMapper mapper;

    public WebServer(AsyncEngine engine, int port) {
        this.engine = engine;
        this.mapper = new ObjectMapper();
        this.mapper.registerModule(new JavaTimeModule());
        this.mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        this.app = Javalin.create(config -> {
            config.staticFiles.add("static", Location.CLASSPATH);
        });

        setupRoutes();
    }

    private void setupRoutes() {
        app.get("/", ctx -> ctx.redirect("/index.html"));

        app.post("/api/search", ctx -> {
            Map<String, String> body = ctx.bodyAsClass(Map.class);
            String password = body.getOrDefault("password", "");
            String id = engine.submitRequest(password);
            ctx.json(Map.of("id", id, "password", password, "status", "QUEUED"));
        });

        app.post("/api/batch", ctx -> {
            Map<String, Object> body = ctx.bodyAsClass(Map.class);
            int count = ((Number) body.getOrDefault("count", 10)).intValue();
            List<String> passwords = generateRandomPasswords(count);
            List<String> ids = engine.submitBatch(passwords);
            ctx.json(Map.of("ids", ids, "count", ids.size()));
        });

        app.get("/api/requests", ctx -> ctx.json(engine.getAllRequests()));

        app.get("/api/requests/{id}", ctx -> {
            var request = engine.getRequest(ctx.pathParam("id"));
            if (request == null) ctx.status(404).json(Map.of("error", "Not found"));
            else ctx.json(request);
        });

        app.put("/api/engine/config", ctx -> {
            Map<String, Object> body = ctx.bodyAsClass(Map.class);
            if (body.containsKey("sleepMs")) {
                engine.setSleepMs(((Number) body.get("sleepMs")).longValue());
            }
            ctx.json(configResponse());
        });

        app.get("/api/engine/config", ctx -> ctx.json(configResponse()));

        app.get("/api/log", ctx -> {
            int limit = ctx.queryParamAsClass("limit", Integer.class).getOrDefault(200);
            List<ComparisonEntry> log = engine.getGlobalLog();
            int from = Math.max(0, log.size() - limit);
            ctx.json(new java.util.ArrayList<>(log.subList(from, log.size())));
        });

        app.get("/api/activity", ctx -> {
            int limit = ctx.queryParamAsClass("limit", Integer.class).getOrDefault(100);
            var log = engine.getActivityLog();
            int from = Math.max(0, log.size() - limit);
            ctx.json(new java.util.ArrayList<>(log.subList(from, log.size())));
        });

        app.get("/api/workers", ctx -> ctx.json(engine.getWorkerStatuses()));
    }

    private Map<String, Object> configResponse() {
        return Map.of(
            "sleepMs", engine.getSleepMs(),
            "workerCount", engine.getWorkerCount(),
            "arraySize", engine.getArraySize(),
            "queueSize", engine.getQueueSize(),
            "totalComparisons", engine.getTotalComparisons()
        );
    }

    private List<String> generateRandomPasswords(int count) {
        String[] samples = {"password", "123456", "admin", "letmein", "dragon",
            "monkey", "master", "qwerty", "login", "abc123", "111111", "mustang",
            "access", "shadow", "michael", "superman", "hello", "cheese", "passw0rd",
            "secret", "hacker", "test123", "p@ssw0rd", "qwerty123", "iloveyou"};
        Random random = new Random();
        List<String> result = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            result.add(samples[random.nextInt(samples.length)]);
        }
        return result;
    }

    public void start() {
        app.start(7070);
        System.out.println("Server running at http://localhost:7070");
    }

    public void stop() {
        app.stop();
    }
}
