package com.taskflow.taskflow_api.controller;

import com.taskflow.taskflow_api.entity.JobEntity;
import com.taskflow.taskflow_api.service.JobService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/jobs")
@CrossOrigin(origins = "*")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @PostMapping
    public ResponseEntity<JobEntity> createJob(@RequestBody Map<String, Object> body) {
        String name = (String) body.getOrDefault("name", "Untitled-Job");
        String taskType = (String) body.getOrDefault("taskType", "GENERAL");
        String priority = (String) body.getOrDefault("priority", "NORMAL");
        int maxRetries = body.containsKey("maxRetries") ? ((Number) body.get("maxRetries")).intValue() : 2;
        boolean simulateFailure = Boolean.TRUE.equals(body.get("simulateFailure"));

        return ResponseEntity.ok(jobService.submitJob(name, taskType, priority, maxRetries, simulateFailure));
    }

    @GetMapping
    public List<JobEntity> listJobs() {
        return jobService.getAllJobs();
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobEntity> getJob(@PathVariable Long id) {
        return jobService.getJobById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}