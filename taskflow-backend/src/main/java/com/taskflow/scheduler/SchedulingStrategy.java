package com.taskflow.scheduler;

import com.taskflow.model.Job;

public interface SchedulingStrategy {
    void enqueue(Job job);
    Job pollNext() throws InterruptedException;
    int size();
    String getName();
}