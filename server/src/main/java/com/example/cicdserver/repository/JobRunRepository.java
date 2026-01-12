package com.example.cicdserver.repository;

import com.example.cicdserver.model.JobRun;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for managing JobRun entity persistence and queries.
 * Provides data access methods for job execution records within the CI/CD system,
 * supporting both pipeline-level and stage-level job retrieval for comprehensive
 * reporting and status tracking.
 */

public interface JobRunRepository extends JpaRepository<JobRun, Long> {
    /**
     * Retrieves all job runs for a specific pipeline execution, ordered chronologically.
     * Useful for generating complete pipeline execution reports and analyzing job
     * execution sequences across the entire pipeline run.
     * 
     * @param pipelineRunId Unique identifier of the parent pipeline run
     * @return List of job runs in execution order within the pipeline
     */
    List<JobRun> findByPipelineRunIdOrderByIdAsc(Long pipelineRunId);

    /**
     * Retrieves all job runs belonging to a specific stage within a pipeline execution.
     * Enables stage-focused reporting and status aggregation by providing access to
     * all jobs contained within a particular stage run.
     * 
     * @param stageRunId Unique identifier of the parent stage run
     * @return List of job runs in execution order within the stage
     */
    List<JobRun> findByStageRunIdOrderByIdAsc(Long stageRunId);
}