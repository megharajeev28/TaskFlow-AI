package com.taskflow.taskflow_api.repository;

import com.taskflow.taskflow_api.entity.JobEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface JobRepository extends JpaRepository<JobEntity, Long> {
    List<JobEntity> findByStatus(String status);
}