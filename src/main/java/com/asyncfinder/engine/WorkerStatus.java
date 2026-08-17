package com.asyncfinder.engine;

public class WorkerStatus {

    private final int id;
    private volatile String state;
    private volatile String requestId;

    public WorkerStatus(int id, String state, String requestId) {
        this.id = id;
        this.state = state;
        this.requestId = requestId;
    }

    public int getId() { return id; }
    public String getState() { return state; }
    public String getRequestId() { return requestId; }

    public void update(String state, String requestId) {
        this.state = state;
        this.requestId = requestId;
    }
}
