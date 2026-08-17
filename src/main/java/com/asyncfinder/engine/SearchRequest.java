package com.asyncfinder.engine;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class SearchRequest {

    public enum Status {
        QUEUED, PROCESSING, FOUND, NOT_FOUND
    }

    private final String id;
    private final String password;
    private volatile Status status;
    private volatile int currentIndex;
    private volatile int foundAt;
    private final Instant createdAt;
    private volatile Instant updatedAt;
    private final List<ComparisonEntry> history;

    public SearchRequest(String password) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.password = password;
        this.status = Status.QUEUED;
        this.currentIndex = 0;
        this.foundAt = -1;
        this.createdAt = Instant.now();
        this.updatedAt = Instant.now();
        this.history = new ArrayList<>();
    }

    public String getId() { return id; }
    public String getPassword() { return password; }
    public Status getStatus() { return status; }
    public int getCurrentIndex() { return currentIndex; }
    public int getFoundAt() { return foundAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<ComparisonEntry> getHistory() { return history; }

    public void setStatus(Status status) { this.status = status; this.updatedAt = Instant.now(); }
    public void setCurrentIndex(int currentIndex) { this.currentIndex = currentIndex; this.updatedAt = Instant.now(); }
    public void setFoundAt(int foundAt) { this.foundAt = foundAt; }

    public void addComparison(ComparisonEntry entry) {
        this.history.add(entry);
        this.updatedAt = Instant.now();
    }
}
