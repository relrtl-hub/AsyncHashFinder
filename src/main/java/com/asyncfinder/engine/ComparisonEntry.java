package com.asyncfinder.engine;

import java.time.Instant;

public class ComparisonEntry {

    public enum Result { MATCH, NO_MATCH }

    private final int workerId;
    private final int index;
    private final Result result;
    private final String comparedWith;
    private final String targetPassword;
    private final Instant timestamp;
    private final boolean isFinal;

    public ComparisonEntry(int workerId, int index, Result result, String comparedWith, String targetPassword, boolean isFinal) {
        this.workerId = workerId;
        this.index = index;
        this.result = result;
        this.comparedWith = comparedWith;
        this.targetPassword = targetPassword;
        this.timestamp = Instant.now();
        this.isFinal = isFinal;
    }

    public int getWorkerId() { return workerId; }
    public int getIndex() { return index; }
    public Result getResult() { return result; }
    public String getComparedWith() { return comparedWith; }
    public String getTargetPassword() { return targetPassword; }
    public Instant getTimestamp() { return timestamp; }
    public boolean isFinal() { return isFinal; }
}
