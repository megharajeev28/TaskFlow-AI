# TaskFlow AI Architecture & Operations Guide

## Scheduling Strategies
TaskFlow AI supports two primary scheduling strategies:
- FIFO (First-In, First-Out): Processes jobs strictly in the order they are enqueued using a LinkedBlockingQueue.
- Priority Strategy: Uses a PriorityBlockingQueue ordered by priority level (CRITICAL=1, HIGH=2, NORMAL=3, LOW=4) with createdAt timestamp as a FIFO tie-breaker so older jobs of the same priority run first.

## Atomic Job Claiming
Workers claim jobs using tryClaim(workerId), which uses AtomicReference compareAndSet(PENDING, RUNNING). This prevents race conditions where two worker threads might accidentally execute the same job.

## Retries and Exponential Backoff
When a job fails during execution, TaskFlow AI increments its retryCount. If retryCount is within maxRetries, the job returns to PENDING and is rescheduled with exponential backoff: 2^(attempt - 1) * 400ms (400ms for retry 1, 800ms for retry 2, 1600ms for retry 3).

## Dead Letter Queue (DEAD_LETTER)
If a job exceeds maxRetries, it moves to DEAD_LETTER status. Dependent jobs waiting on a DEAD_LETTER prerequisite are automatically transitioned to CANCELLED by DependencyManager so they do not hang indefinitely.

## Job Dependencies
Jobs with prerequisites start in WAITING_DEPENDENCY status. They are registered in DependencyManager and are only moved to PENDING and enqueued once their prerequisite job reaches COMPLETED.

## Worker Heartbeats
WorkerRegistry tracks each worker's state (IDLE, BUSY, DEAD), currentJobId, and lastHeartbeat timestamp. If a worker stops sending heartbeats beyond the timeout threshold, detectDeadWorkers flags it as DEAD.

## Decision Log
Every job records a timestamped decisionLog covering creation, dependency waits, worker claims, failures with backoff durations, retries, and final completion or DEAD_LETTER transitions.

## Troubleshooting Common Issues
- Job stuck in WAITING_DEPENDENCY: Check the prerequisite job status. If it failed or is still running, the dependent job will remain held until it reaches COMPLETED.
- Job moved to DEAD_LETTER: Inspect its decisionLog to see which workers failed it and how many retries were attempted. Consider increasing maxRetries or fixing the underlying task handler.
- Frontend cannot reach backend: Verify Spring Boot is running on http://localhost:8080 and that CORS is enabled via @CrossOrigin.