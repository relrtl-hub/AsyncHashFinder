package com.asyncfinder.engine;

import java.time.Instant;

public class ActivityEntry {

    public enum Type { QUEUED, COMPARE, MATCH, FOUND, NOT_FOUND }

    private final int workerId;
    private final String requestId;
    private final String password;
    private final int index;
    private final String comparedWith;
    private final String message;
    private final Type type;
    private final Instant timestamp;

    public ActivityEntry(int workerId, String requestId, String password, int index,
                         String comparedWith, String message, Type type) {
        this.workerId = workerId;
        this.requestId = requestId;
        this.password = password;
        this.index = index;
        this.comparedWith = comparedWith;
        this.message = message;
        this.type = type;
        this.timestamp = Instant.now();
    }

    public int getWorkerId() { return workerId; }
    public String getRequestId() { return requestId; }
    public String getPassword() { return password; }
    public int getIndex() { return index; }
    public String getComparedWith() { return comparedWith; }
    public String getMessage() { return message; }
    public Type getType() { return type; }
    public Instant getTimestamp() { return timestamp; }
}
