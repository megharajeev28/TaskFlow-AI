package com.taskflow.scheduler;

import com.taskflow.model.Job;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class FifoStrategy implements SchedulingStrategy {
    private final BlockingQueue<Job> queue = new LinkedBlockingQueue<>();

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
        return "FIFO";
    }
}