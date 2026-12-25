package com.taskflow.model;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

public class Job {
    private final String id;
    private final String name;
    private final String taskType;
    private final Priority priority;
    private final int maxRetries;
    private final long durationMs;
    private final Instant createdAt;

    private final AtomicReference<JobStatus> status = new AtomicReference<>(JobStatus.PENDING);
    private volatile int retryCount = 0;
    private volatile String assignedWorkerId;
    private final List<String> decisionLog = new ArrayList<>();

    public Job(String name, String taskType, Priority priority, int maxRetries, long durationMs) {
        this.id = UUID.randomUUID().toString().substring(0, 8);
        this.name = name;
        this.taskType = taskType;
        this.priority = priority;
        this.maxRetries = maxRetries;
        this.durationMs = durationMs;
        this.createdAt = Instant.now();
        log("Created job [" + name + "] type=" + taskType + " priority=" + priority);
    }

    public boolean tryClaim(String workerId) {
        if (status.compareAndSet(JobStatus.PENDING, JobStatus.RUNNING)) {
            this.assignedWorkerId = workerId;
            log("Claimed by " + workerId + " (attempt " + (retryCount + 1) + ")");
            return true;
        }
        return false;
    }

    public synchronized void log(String message) {
        decisionLog.add("[" + Instant.now() + "] " + message);
    }

    public synchronized List<String> getDecisionLog() {
        return new ArrayList<>(decisionLog);
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public String getTaskType() { return taskType; }
    public Priority getPriority() { return priority; }
    public int getMaxRetries() { return maxRetries; }
    public long getDurationMs() { return durationMs; }
    public Instant getCreatedAt() { return createdAt; }
    public JobStatus getStatus() { return status.get(); }
    public void setStatus(JobStatus newStatus) { status.set(newStatus); }
    public int getRetryCount() { return retryCount; }
    public int incrementRetry() { return ++retryCount; }
    public String getAssignedWorkerId() { return assignedWorkerId; }
}