# Async Hash Finder

A Java 17 application that demonstrates async queue-based processing through a multi-threaded password search engine with a real-time web UI.

## Overview

The application simulates a brute-force password hash finder. It maintains an in-memory array of 1,000 passwords (common passwords + random strings). Users submit a password to search for, and multiple worker threads process the queue concurrently, comparing each password in the array until a match is found or the array is exhausted.

The purpose is to demonstrate concurrent processing patterns — a shared work queue, multiple worker threads, and real-time status monitoring via a web interface.

## Architecture

```
┌─────────────┐     POST /api/search     ┌──────────────┐
│   Browser    │ ────────────────────────► │  Javalin     │
│  (index.html)│                          │  WebServer   │
│              │ ◄──────────────────────── │  (port 7070) │
│  polling /   │    JSON responses        │              │
│  api/*       │                          └──────┬───────┘
└─────────────┘                                  │
                                                 │ submitRequest()
                                                 ▼
                                        ┌──────────────────┐
                                        │   AsyncEngine     │
                                        │                   │
                                        │  BlockingQueue    │◄─── queue.add(request)
                                        │  ┌─────┬─────┐   │
                                        │  │ W0  │ W1  │   │    workerLoop() polls
                                        │  ├─────┼─────┤   │    queue, compares one
                                        │  │ W2  │ W3  │   │    password, re-queues
                                        │  └─────┴─────┘   │    if no match
                                        │                   │
                                        │  ConcurrentHashMap│
                                        │  synchronizedList │
                                        └──────────────────┘
```

## Tech Stack

| Component | Technology |
|-----------|-----------|
| Language | Java 17 |
| Web framework | Javalin 6.1.3 |
| JSON serialization | Jackson 2.17.2 + jsr310 module |
| Frontend | Vanilla HTML/CSS/JS (single page) |
| Build | Maven + maven-shade-plugin (fat JAR) |
| Logging | SLF4J + slf4j-simple |

## Project Structure

```
src/main/java/com/asyncfinder/
├── Application.java              # Entry point, CLI args, wiring
├── engine/
│   ├── AsyncEngine.java          # Core: thread pool, queue, worker loop
│   ├── HashStore.java            # In-memory password array (1000 entries)
│   ├── SearchRequest.java        # Request model with status, history
│   ├── ComparisonEntry.java      # Single comparison record (worker, index, result)
│   ├── ActivityEntry.java        # High-level activity event (queued/compare/match/found)
│   └── WorkerStatus.java         # Worker state (idle/waiting/processing)
└── server/
    └── WebServer.java            # Javalin REST API + static file serving

src/main/resources/static/
└── index.html                    # Single-page dark-theme UI
```

## The Engine — Detailed Explanation

### Why `BlockingQueue<SearchRequest>`

The engine uses a `LinkedBlockingQueue` as the central work distribution mechanism. This is the standard Java concurrency pattern for producer-consumer problems.

**Why not a regular `ArrayList`?**
- A regular list requires manual synchronization (`synchronized` blocks) for every add/remove operation
- Multiple worker threads would need to coordinate access, creating contention and potential deadlocks
- You'd need to implement your own wait/notify logic when the queue is empty

**Why `LinkedBlockingQueue` specifically?**
- Thread-safe by design — `put()` and `poll()` are atomic operations
- Built-in blocking: `poll(timeout)` blocks the calling thread until an item is available or timeout expires, eliminating busy-waiting
- Unbounded by default (no capacity limit), so producers never block
- Fair ordering — FIFO, first submitted request gets processed first
- Separate locks for put and take operations allow higher throughput than `ArrayBlockingQueue`

**The flow:**
1. **Producer** (HTTP request handler) calls `queue.add(request)` — instant, non-blocking
2. **Consumers** (worker threads) call `queue.poll(500, MILLISECONDS)` — blocks up to 500ms waiting for work
3. If no work arrives in 500ms, worker loops back to `waiting` state
4. If work arrives, worker processes one comparison, then re-enqueues the request via `queue.put(request)` for the next comparison

### The Worker Loop — Step by Step

Each worker thread runs `workerLoop(workerId)`:

```
while (running) {
    1. Set state → "waiting"
    2. poll queue (500ms timeout)
    3. If nothing → loop back to 1
    4. Set state → "processing"
    5. Read current index from request
    6. Get password at that index from HashStore
    7. Compare: stored.equals(request.password)
    8. Log the comparison (globalLog + activityLog)
    9. If MATCH:
       - Mark request as FOUND
       - Log FOUND event
       - Do NOT re-enqueue (request is done)
    10. If NO MATCH:
       - Increment currentIndex on the request
       - Sleep for sleepMs (simulates hash computation cost)
       - Re-enqueue request via queue.put()
    11. Set state → "idle"
}
```

**Key design decisions:**

- **One comparison per queue cycle** — Each time a worker picks up a request, it performs exactly ONE comparison, then puts it back in the queue. This allows multiple workers to interleave work on the same request and gives the UI regular update points.

- **Re-enqueue on no match** — The request is not "owned" by any worker. Any available worker can pick it up next. This naturally load-balances across workers.

- **Sleep between comparisons** — `Thread.sleep(sleepMs)` simulates the time a real hash computation would take. With `sleep=10` (the default), this also throttles the rate so the UI can keep up visually.

- **State transitions** — Each request goes through: `QUEUED → PROCESSING → (FOUND | NOT_FOUND)`. The status is set on the `SearchRequest` object, which is shared across threads (fields are `volatile`).

### Concurrency Controls

| Data Structure | Type | Purpose |
|----------------|------|---------|
| `queue` | `LinkedBlockingQueue` | Thread-safe work distribution |
| `requests` | `ConcurrentHashMap<String, SearchRequest>` | Request lookup by ID |
| `globalLog` | `Collections.synchronizedList(ArrayList)` | Every comparison record |
| `activityLog` | `Collections.synchronizedList(ArrayList)` | High-level activity events |
| `workerStatuses` | `ConcurrentHashMap<Integer, WorkerStatus>` | Worker state tracking |
| `running` | `AtomicBoolean` | Shutdown signal |
| `totalComparisons` | `AtomicLong` | Global counter |
| `sleepMs` | `volatile long` | Read by all workers, written by HTTP handler |
| `SearchRequest.currentIndex` | `volatile int` | Read/written by any worker |
| `SearchRequest.status` | `volatile Status` | Read/written by any worker |

### Snapshot for Serialization

`getGlobalLog()` and `getActivityLog()` return `List.copyOf()` snapshots. This prevents `ConcurrentModificationException` when Jackson serializes the list while workers are still appending to it. The `/api/log` and `/api/activity` endpoints further wrap the sublist in `new ArrayList<>()` for the same reason.

## REST API

| Method | Endpoint | Description |
|--------|----------|-------------|
| `POST` | `/api/search` | Submit single password `{"password":"..."}` → returns request ID |
| `POST` | `/api/batch` | Submit `{"count": N}` random passwords from sample list |
| `GET` | `/api/requests` | All requests with status, progress, history |
| `GET` | `/api/requests/{id}` | Single request by ID |
| `GET` | `/api/engine/config` | Current config: sleepMs, workerCount, arraySize, queueSize, totalComparisons |
| `PUT` | `/api/engine/config` | Update `{"sleepMs": N}` at runtime |
| `GET` | `/api/log?limit=N` | Last N comparison entries (workerId, index, result, comparedWith) |
| `GET` | `/api/activity?limit=N` | Last N activity events (queued, compare, match, found, not_found) |
| `GET` | `/api/workers` | Worker states (idle/waiting/processing + current requestId) |

## UI Layout

Three-panel dark theme:

1. **Controls** — Search input, batch generator, engine config (sleep slider, worker count), status counters
2. **Requests** — Cards for each request showing ID, password, status badge, comparison count, progress bar
3. **Workers + Activity** — Worker status cards (top) + scrolling activity log (bottom) with per-entry timestamps, worker ID, type, and comparison details

The UI polls `/api/*` every 1 second.

## Building and Running

```bash
# Build (requires Maven)
mvn package -DskipTests

# Run with defaults (4 workers, 10ms sleep, 1000 passwords)
java -jar target/AsyncHashFinder-1.0-SNAPSHOT.jar

# Run with custom config
java -jar target/AsyncHashFinder-1.0-SNAPSHOT.jar --workers 8 --sleep 5 --size 5000
```

Then open http://localhost:7070

## CLI Arguments

| Argument | Default | Description |
|----------|---------|-------------|
| `--workers` | 4 | Number of worker threads |
| `--sleep` | 10 | Milliseconds to sleep between comparisons (simulates computation) |
| `--size` | 1000 | Number of passwords in the hash store |
