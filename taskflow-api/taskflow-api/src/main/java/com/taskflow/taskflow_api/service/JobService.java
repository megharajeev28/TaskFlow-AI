package com.taskflow.taskflow_api.service;

import com.taskflow.taskflow_api.entity.JobEntity;
import com.taskflow.taskflow_api.repository.JobRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class JobService {

    private final JobRepository repository;
    private final ExecutorService workerPool = Executors.newFixedThreadPool(3);
    private final ScheduledExecutorService retryScheduler = Executors.newSingleThreadScheduledExecutor();
    private final AtomicInteger workerCounter = new AtomicInteger(0);

    public JobService(JobRepository repository) {
        this.repository = repository;
    }

    public JobEntity submitJob(String name, String taskType, String priority, int maxRetries, boolean simulateFailure) {
        JobEntity job = new JobEntity(name, taskType, priority, maxRetries);
        job = repository.save(job);

        final Long jobId = job.getId();
        workerPool.submit(() -> executeJob(jobId, simulateFailure));
        return job;
    }

    private void executeJob(Long jobId, boolean simulateFailure) {
        String workerId = "worker-" + ((workerCounter.getAndIncrement() % 3) + 1);
        Optional<JobEntity> opt = repository.findById(jobId);
        if (opt.isEmpty()) return;

        JobEntity job = opt.get();
        int attempt = job.getRetryCount() + 1;
        job.setStatus("RUNNING");
        job.setAssignedWorker(workerId);
        job.setDecisionLog(job.getDecisionLog()
                + "\n[" + Instant.now() + "] Claimed by " + workerId + " (attempt " + attempt + ")");
        repository.save(job);

        try {
            Thread.sleep(1000); // Simulate work

            if (simulateFailure) {
                handleFailure(job, workerId, true);
                return;
            }

            job.setStatus("COMPLETED");
            job.setDecisionLog(job.getDecisionLog()
                    + "\n[" + Instant.now() + "] Completed successfully on " + workerId);
            repository.save(job);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            job.setStatus("FAILED");
            job.setDecisionLog(job.getDecisionLog()
                    + "\n[" + Instant.now() + "] Interrupted on " + workerId);
            repository.save(job);
        }
    }

    private void handleFailure(JobEntity job, String workerId, boolean simulateFailure) {
        int nextRetry = job.getRetryCount() + 1;
        if (nextRetry > job.getMaxRetries()) {
            job.setStatus("DEAD_LETTER");
            job.setDecisionLog(job.getDecisionLog()
                    + "\n[" + Instant.now() + "] Moved to DEAD_LETTER after " + job.getMaxRetries() + " retries");
            repository.save(job);
            return;
        }

        long backoffMs = (long) Math.pow(2, nextRetry - 1) * 400;
        job.setRetryCount(nextRetry);
        job.setStatus("PENDING");
        job.setDecisionLog(job.getDecisionLog()
                + "\n[" + Instant.now() + "] Failed on " + workerId
                + "; retry " + nextRetry + "/" + job.getMaxRetries() + " in " + backoffMs + "ms");
        repository.save(job);

        final Long jobId = job.getId();
        retryScheduler.schedule(
                () -> workerPool.submit(() -> executeJob(jobId, simulateFailure)),
                backoffMs,
                TimeUnit.MILLISECONDS
        );
    }

    public List<JobEntity> getAllJobs() {
        return repository.findAll();
    }

    public Optional<JobEntity> getJobById(Long id) {
        return repository.findById(id);
    }
}