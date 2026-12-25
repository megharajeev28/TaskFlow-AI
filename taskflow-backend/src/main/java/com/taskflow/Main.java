package com.taskflow;

import com.taskflow.model.Job;
import com.taskflow.model.Priority;
import com.taskflow.scheduler.DependencyManager;
import com.taskflow.scheduler.PriorityStrategy;
import com.taskflow.scheduler.SchedulingStrategy;
import com.taskflow.worker.WorkerNode;
import com.taskflow.worker.WorkerRegistry;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;

public class Main {
    public static void main(String[] args) throws InterruptedException {
        SchedulingStrategy strategy = new PriorityStrategy();
        DependencyManager depManager = new DependencyManager(strategy);
        WorkerRegistry registry = new WorkerRegistry();

        System.out.println("=== Starting TaskFlow AI Engine (Phase 2: Dependencies + Heartbeats) ===");

        ExecutorService workerPool = Executors.newFixedThreadPool(3);
        ScheduledExecutorService retryScheduler = Executors.newSingleThreadScheduledExecutor();

        Job extractData = new Job("Extract-Data",  "DATA_SYNC", Priority.HIGH,     2, 300);
        Job genReport   = new Job("Generate-PDF",  "REPORT",    Priority.CRITICAL, 2, 250);
        Job sendEmail   = new Job("Send-Email",    "NOTIFY",    Priority.NORMAL,   2, 200);
        Job fraudCheck  = new Job("Fraud-Check",   "SECURITY",  Priority.CRITICAL, 3, 200);

        // Chain: Extract-Data -> Generate-PDF -> Send-Email
        depManager.registerDependency(genReport, extractData);
        depManager.registerDependency(sendEmail, genReport);

        // Only enqueue root jobs (no unmet dependencies)
        strategy.enqueue(extractData);
        strategy.enqueue(fraudCheck);

        for (int i = 1; i <= 3; i++) {
            workerPool.submit(new WorkerNode("worker-" + i, strategy, retryScheduler, depManager, registry));
        }

        Thread.sleep(3500);
        registry.printStatus();

        workerPool.shutdownNow();
        retryScheduler.shutdownNow();

        System.out.println("\n=== Decision Log Sample (Send-Email) ===");
        sendEmail.getDecisionLog().forEach(System.out::println);
    }
}