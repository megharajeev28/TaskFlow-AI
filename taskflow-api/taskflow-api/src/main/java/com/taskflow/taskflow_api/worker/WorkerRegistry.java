package com.taskflow.worker;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class WorkerRegistry {
    public enum WorkerState { IDLE, BUSY, DEAD }

    public static class WorkerInfo {
        public final String workerId;
        public volatile WorkerState state;
        public volatile String currentJobId;
        public volatile Instant lastHeartbeat;

        public WorkerInfo(String workerId) {
            this.workerId = workerId;
            this.state = WorkerState.IDLE;
            this.lastHeartbeat = Instant.now();
        }
    }

    private final Map<String, WorkerInfo> workers = new ConcurrentHashMap<>();

    public void register(String workerId) {
        workers.put(workerId, new WorkerInfo(workerId));
    }

    public void heartbeat(String workerId, WorkerState state, String jobId) {
        WorkerInfo info = workers.get(workerId);
        if (info != null) {
            info.state = state;
            info.currentJobId = jobId;
            info.lastHeartbeat = Instant.now();
        }
    }

    public void detectDeadWorkers(long timeoutMs) {
        Instant now = Instant.now();
        for (WorkerInfo info : workers.values()) {
            long ageMs = now.toEpochMilli() - info.lastHeartbeat.toEpochMilli();
            if (info.state != WorkerState.DEAD && ageMs > timeoutMs) {
                info.state = WorkerState.DEAD;
                System.out.printf("[REGISTRY]  ALERT: %s marked DEAD (no heartbeat for %dms)%n",
                        info.workerId, ageMs);
            }
        }
    }

    public void printStatus() {
        System.out.println("\n=== Worker Registry Status ===");
        for (WorkerInfo info : workers.values()) {
            System.out.printf("  %-10s | state=%-4s | activeJob=%s%n",
                    info.workerId, info.state,
                    info.currentJobId == null ? "none" : info.currentJobId);
        }
    }
}