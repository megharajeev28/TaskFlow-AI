package com.taskflow.model;

public enum JobStatus {
    WAITING_DEPENDENCY,
    PENDING,
    RUNNING,
    COMPLETED,
    FAILED,
    DEAD_LETTER,
    CANCELLED
}