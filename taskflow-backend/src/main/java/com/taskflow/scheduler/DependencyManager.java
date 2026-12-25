package com.taskflow.scheduler;

import com.taskflow.model.Job;
import com.taskflow.model.JobStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class DependencyManager {
    private final SchedulingStrategy strategy;
    // Maps prerequisiteJobId -> list of dependent jobs waiting on it
    private final Map<String, List<Job>> waitingMap = new ConcurrentHashMap<>();

    public DependencyManager(SchedulingStrategy strategy) {
        this.strategy = strategy;
    }

    public void registerDependency(Job dependentJob, Job prerequisiteJob) {
        dependentJob.setStatus(JobStatus.WAITING_DEPENDENCY);
        dependentJob.log("Waiting for prerequisite job: " + prerequisiteJob.getName()
                + " (id=" + prerequisiteJob.getId() + ")");

        waitingMap.computeIfAbsent(prerequisiteJob.getId(), k -> new ArrayList<>())
                  .add(dependentJob);

        System.out.printf("[DEP-MGR]   HOLDING   %-16s | waiting on %s (id=%s)%n",
                dependentJob.getName(), prerequisiteJob.getName(), prerequisiteJob.getId());
    }

    public void onJobCompleted(Job completedJob) {
        List<Job> dependents = waitingMap.remove(completedJob.getId());
        if (dependents == null) return;

        for (Job dep : dependents) {
            dep.setStatus(JobStatus.PENDING);
            dep.log("Prerequisite " + completedJob.getName() + " completed; moved to PENDING queue");
            strategy.enqueue(dep);
            System.out.printf("[DEP-MGR]   RELEASED  %-16s | prerequisite %s COMPLETED%n",
                    dep.getName(), completedJob.getName());
        }
    }

    public void onJobDeadLetter(Job failedJob) {
        List<Job> dependents = waitingMap.remove(failedJob.getId());
        if (dependents == null) return;

        for (Job dep : dependents) {
            dep.setStatus(JobStatus.CANCELLED);
            dep.log("Cancelled because prerequisite " + failedJob.getName() + " moved to DEAD_LETTER");
            System.out.printf("[DEP-MGR]   CANCELLED %-16s | prerequisite %s DEAD_LETTER%n",
                    dep.getName(), failedJob.getName());
        }
    }
}