package com.asyncfinder.engine;

import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;
import java.util.logging.Logger;

public class AsyncEngine {

    private static final Logger log = Logger.getLogger(AsyncEngine.class.getName());

    private final HashStore hashStore;
    private final BlockingQueue<SearchRequest> queue;
    private final Map<String, SearchRequest> requests;
    private final List<ComparisonEntry> globalLog;
    private final List<ActivityEntry> activityLog;
    private final Map<Integer, WorkerStatus> workerStatuses;
    private final ExecutorService workerPool;
    private final AtomicBoolean running;
    private final AtomicLong totalComparisons;

    private volatile int workerCount;
    private volatile long sleepMs;
    private Consumer<ComparisonEntry> onComparison;

    public AsyncEngine(int initialWorkers, long sleepMs, int arraySize) {
        this.hashStore = new HashStore(arraySize);
        this.queue = new LinkedBlockingQueue<>();
        this.requests = new ConcurrentHashMap<>();
        this.globalLog = Collections.synchronizedList(new ArrayList<>());
        this.activityLog = Collections.synchronizedList(new ArrayList<>());
        this.workerStatuses = new ConcurrentHashMap<>();
        this.running = new AtomicBoolean(true);
        this.totalComparisons = new AtomicLong(0);
        this.workerCount = initialWorkers;
        this.sleepMs = sleepMs;
        this.workerPool = Executors.newFixedThreadPool(initialWorkers);
        startWorkers(initialWorkers);
    }

    private void startWorkers(int count) {
        for (int i = 0; i < count; i++) {
            final int workerId = i;
            workerStatuses.put(workerId, new WorkerStatus(workerId, "idle", null));
            workerPool.submit(() -> workerLoop(workerId));
        }
    }

    private void workerLoop(int workerId) {
        while (running.get()) {
            try {
                workerStatuses.get(workerId).update("waiting", null);
                SearchRequest request = queue.poll(500, TimeUnit.MILLISECONDS);
                if (request == null) continue;

                request.setStatus(SearchRequest.Status.PROCESSING);
                workerStatuses.get(workerId).update("processing", request.getId());
                int index = request.getCurrentIndex();

                if (index < hashStore.size()) {
                    String stored = hashStore.get(index);
                    boolean matched = stored.equals(request.getPassword());

                    ComparisonEntry entry = new ComparisonEntry(workerId, index,
                            matched ? ComparisonEntry.Result.MATCH : ComparisonEntry.Result.NO_MATCH,
                            stored, request.getPassword(), false);
                    request.addComparison(entry);
                    globalLog.add(entry);
                    totalComparisons.incrementAndGet();

                    activityLog.add(new ActivityEntry(workerId, request.getId(), request.getPassword(),
                            index, stored, matched ? "MATCH" : "checking",
                            matched ? ActivityEntry.Type.MATCH : ActivityEntry.Type.COMPARE));

                    if (onComparison != null) {
                        try { onComparison.accept(entry); } catch (Exception ignored) {}
                    }

                    if (matched) {
                        request.setFoundAt(index);
                        request.setStatus(SearchRequest.Status.FOUND);
                        ComparisonEntry finalEntry = new ComparisonEntry(workerId, index,
                                ComparisonEntry.Result.MATCH, stored, request.getPassword(), true);
                        activityLog.add(new ActivityEntry(workerId, request.getId(), request.getPassword(),
                                index, stored, "FOUND", ActivityEntry.Type.FOUND));
                        log.info("Worker-" + workerId + ": FOUND \"" + request.getPassword() + "\" at index " + index);
                    } else {
                        request.setCurrentIndex(index + 1);
                        if (sleepMs > 0) Thread.sleep(sleepMs);
                        queue.put(request);
                    }
                } else {
                    request.setStatus(SearchRequest.Status.NOT_FOUND);
                    activityLog.add(new ActivityEntry(workerId, request.getId(), request.getPassword(),
                            index, null, "NOT_FOUND", ActivityEntry.Type.NOT_FOUND));
                    log.info("Worker-" + workerId + ": NOT_FOUND \"" + request.getPassword() + "\" after " + hashStore.size() + " comparisons");
                }

                workerStatuses.get(workerId).update("idle", null);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                log.warning("Worker error: " + e.getMessage());
            }
        }
    }

    public String submitRequest(String password) {
        SearchRequest request = new SearchRequest(password);
        requests.put(request.getId(), request);
        queue.add(request);
        activityLog.add(new ActivityEntry(-1, request.getId(), password,
                0, null, "queued", ActivityEntry.Type.QUEUED));
        return request.getId();
    }

    public List<String> submitBatch(List<String> passwords) {
        List<String> ids = new ArrayList<>();
        for (String pw : passwords) {
            ids.add(submitRequest(pw));
        }
        return ids;
    }

    public SearchRequest getRequest(String id) { return requests.get(id); }
    public Collection<SearchRequest> getAllRequests() { return requests.values(); }
    public List<ComparisonEntry> getGlobalLog() { return List.copyOf(globalLog); }
    public List<ActivityEntry> getActivityLog() { return List.copyOf(activityLog); }
    public Map<Integer, WorkerStatus> getWorkerStatuses() { return workerStatuses; }
    public int getQueueSize() { return queue.size(); }
    public long getTotalComparisons() { return totalComparisons.get(); }
    public int getWorkerCount() { return workerCount; }
    public long getSleepMs() { return sleepMs; }
    public int getArraySize() { return hashStore.size(); }
    public void setSleepMs(long sleepMs) { this.sleepMs = sleepMs; }
    public void setOnComparison(Consumer<ComparisonEntry> handler) { this.onComparison = handler; }

    public void shutdown() {
        running.set(false);
        workerPool.shutdownNow();
    }
}
