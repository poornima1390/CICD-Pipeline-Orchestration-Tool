package com.example.cicdserver.repository;

import com.example.cicdserver.model.PipelineRun;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * Repository for managing PipelineRun entity persistence and queries.
 * Provides comprehensive data access methods for pipeline execution records,
 * including run number sequencing, pipeline history retrieval, and execution
 * statistics for reporting and dashboard features.
 */
public interface PipelineRunRepository extends JpaRepository<PipelineRun, Long> {

    /**
     * Retrieves the complete execution history for a specific pipeline.
     * Returns all runs for the given pipeline name sorted by start time in
     * descending order, providing immediate access to the most recent executions
     * for pipeline performance analysis and trend reporting.
     * 
     * @param pipelineName Name of the pipeline to retrieve history for
     * @return List of pipeline runs from most recent to oldest
     */
    List<PipelineRun> findByPipelineNameOrderByStartedAtDesc(String pipelineName);

    /**
     * Retrieves a specific pipeline run by pipeline name and run number.
     * Enables precise access to individual execution records for detailed
     * reporting, status checking, and run-specific operations.
     * 
     * @param pipelineName Name of the pipeline containing the run
     * @param runNo Specific run number to retrieve
     * @return Optional containing the pipeline run if found
     */
    Optional<PipelineRun> findByPipelineNameAndRunNo(String pipelineName, int runNo);

    /**
     * Counts total execution runs for a specific pipeline.
     * Provides basic metric for pipeline usage statistics and dashboard
     * summary displays without loading full execution records.
     * 
     * @param pipelineName Name of the pipeline to count runs for
     * @return Total number of execution runs for the pipeline
     */
    int countByPipelineName(String pipelineName);

    /**
     * Finds the highest run number for a specific pipeline.
     * Used during new run creation to generate sequential run numbers
     * that maintain execution history ordering and prevent conflicts.
     * 
     * @param pipelineName Name of the pipeline to find maximum run number for
     * @return Optional containing the maximum run number if any runs exist
     */
    @Query("SELECT MAX(r.runNo) FROM PipelineRun r WHERE r.pipelineName = :pipelineName")
    Optional<Integer> findMaxRunNoByPipelineName(@Param("pipelineName") String pipelineName);
}