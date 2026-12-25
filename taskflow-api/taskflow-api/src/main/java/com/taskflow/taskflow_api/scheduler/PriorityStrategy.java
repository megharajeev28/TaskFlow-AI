package com.taskflow.scheduler;

import com.taskflow.model.Job;
import java.util.Comparator;
import java.util.concurrent.PriorityBlockingQueue;

public class PriorityStrategy implements SchedulingStrategy {
    private final PriorityBlockingQueue<Job> queue = new PriorityBlockingQueue<>(
        16,
        Comparator.comparingInt((Job j) -> j.getPriority().getLevel())
                  .thenComparing(Job::getCreatedAt) // FIFO tie-breaker
    );

    @Override
    public void enqueue(Job job) {
        queue.offer(job);
    }

    @Override
    public Job pollNext() throws InterruptedException {
        return queue.take();
    }

    @Override
    public int size() {
        return queue.size();
    }

    @Override
    public String getName() {
        return "PRIORITY";
    }
}