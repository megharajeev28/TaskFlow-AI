package com.taskflow.taskflow_api.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "jobs")
public class JobEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String taskType;

    @Column(nullable = false)
    private String priority; // CRITICAL, HIGH, NORMAL, LOW

    @Column(nullable = false)
    private String status;   // PENDING, RUNNING, COMPLETED, FAILED, DEAD_LETTER

    private int retryCount = 0;
    private int maxRetries = 2;
    private String assignedWorker;

    @Column(length = 2000)
    private String decisionLog;

    private Instant createdAt = Instant.now();

    public JobEntity() {}

    public JobEntity(String name, String taskType, String priority, int maxRetries) {
        this.name = name;
        this.taskType = taskType;
        this.priority = priority;
        this.maxRetries = maxRetries;
        this.status = "PENDING";
        this.decisionLog = "[" + Instant.now() + "] Created job [" + name + "] priority=" + priority;
    }

    // Getters & Setters
    public Long getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTaskType() { return taskType; }
    public void setTaskType(String taskType) { this.taskType = taskType; }
    public String getPriority() { return priority; }
    public void setPriority(String priority) { this.priority = priority; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getRetryCount() { return retryCount; }
    public void setRetryCount(int retryCount) { this.retryCount = retryCount; }
    public int getMaxRetries() { return maxRetries; }
    public void setMaxRetries(int maxRetries) { this.maxRetries = maxRetries; }
    public String getAssignedWorker() { return assignedWorker; }
    public void setAssignedWorker(String assignedWorker) { this.assignedWorker = assignedWorker; }
    public String getDecisionLog() { return decisionLog; }
    public void setDecisionLog(String decisionLog) { this.decisionLog = decisionLog; }
    public Instant getCreatedAt() { return createdAt; }
}