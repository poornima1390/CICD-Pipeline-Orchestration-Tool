package com.example.cicdserver.repository;

import com.example.cicdserver.model.StageRun;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Repository for managing StageRun entity persistence and queries.
 * Provides data access methods for stage execution records within pipeline runs,
 * enabling stage-level progress tracking, status aggregation, and hierarchical
 * reporting within the CI/CD execution framework.
 */
public interface StageRunRepository extends JpaRepository<StageRun, Long> {
    /**
     * Retrieves all stage runs for a specific pipeline execution in chronological order.
     * Returns stages in the sequence they were executed, providing the complete
     * stage progression for pipeline execution analysis and timeline reporting.
     * 
     * @param pipelineRunId Unique identifier of the parent pipeline run
     * @return List of stage runs in execution order
     */
    List<StageRun> findByPipelineRunIdOrderByStartedAtAsc(Long pipelineRunId);

    /**
     * Retrieves a specific stage run within a pipeline execution by stage name.
     * Enables precise access to individual stage records for status updates,
     * progress tracking, and stage-focused reporting operations.
     * 
     * @param pipelineRunId Unique identifier of the parent pipeline run
     * @param stageName Name of the specific stage to retrieve
     * @return Optional containing the stage run if found
     */
    Optional<StageRun> findByPipelineRunIdAndStageName(Long pipelineRunId, String stageName);
}