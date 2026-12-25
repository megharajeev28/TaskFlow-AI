package com.taskflow.worker;

import com.taskflow.model.Job;
import com.taskflow.model.JobStatus;
import com.taskflow.scheduler.DependencyManager;
import com.taskflow.scheduler.SchedulingStrategy;
import com.taskflow.worker.WorkerRegistry.WorkerState;

import java.util.Random;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

public class WorkerNode implements Runnable {
    private final String workerId;
    private final SchedulingStrategy strategy;
    private final ScheduledExecutorService retryScheduler;
    private final DependencyManager dependencyManager;
    private final WorkerRegistry registry;
    private final Random random = new Random();

    public WorkerNode(String workerId,
                      SchedulingStrategy strategy,
                      ScheduledExecutorService retryScheduler,
                      DependencyManager dependencyManager,
                      WorkerRegistry registry) {
        this.workerId = workerId;
        this.strategy = strategy;
        this.retryScheduler = retryScheduler;
        this.dependencyManager = dependencyManager;
        this.registry = registry;
        this.registry.register(workerId);
    }

    @Override
    public void run() {
        while (!Thread.currentThread().isInterrupted()) {
            try {
                registry.heartbeat(workerId, WorkerState.IDLE, null);
                Job job = strategy.pollNext();
                if (!job.tryClaim(workerId)) {
                    continue;
                }

                registry.heartbeat(workerId, WorkerState.BUSY, job.getId());
                System.out.printf("[%s] RUNNING   %-16s | id=%s | priority=%s%n",
                        workerId, job.getName(), job.getId(), job.getPriority());

                Thread.sleep(job.getDurationMs());

                if (random.nextInt(4) == 0) {
                    handleFailure(job);
                } else {
                    job.setStatus(JobStatus.COMPLETED);
                    job.log("Completed successfully on " + workerId);
                    System.out.printf("[%s] COMPLETED %-16s | id=%s%n",
                            workerId, job.getName(), job.getId());
                    dependencyManager.onJobCompleted(job);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private void handleFailure(Job job) {
        int attempt = job.incrementRetry();
        if (attempt > job.getMaxRetries()) {
            job.setStatus(JobStatus.DEAD_LETTER);
            job.log("Moved to DEAD_LETTER after " + job.getMaxRetries() + " retries");
            System.out.printf("[%s] DEAD_LTR  %-16s | id=%s (exhausted retries)%n",
                    workerId, job.getName(), job.getId());
            dependencyManager.onJobDeadLetter(job);
            return;
        }

        long backoffMs = (long) Math.pow(2, attempt - 1) * 400;
        job.setStatus(JobStatus.PENDING);
        job.log("Failed on " + workerId + "; retry " + attempt + "/" + job.getMaxRetries() + " in " + backoffMs + "ms");
        System.out.printf("[%s] RETRYING  %-16s | id=%s | attempt=%d/%d in %dms%n",
                workerId, job.getName(), job.getId(), attempt, job.getMaxRetries(), backoffMs);

        retryScheduler.schedule(() -> strategy.enqueue(job), backoffMs, TimeUnit.MILLISECONDS);
    }
}