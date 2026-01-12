package com.example.cicdserver.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;

@SuppressFBWarnings(
        value = {"EI_EXPOSE_REP", "EI_EXPOSE_REP2"},
        justification = "JPA entity relationships must expose objects"
)
/**
 * Represents an individual job execution within a pipeline stage in the CI/CD system.
 * Tracks the complete lifecycle of a single job including status transitions, execution
 * logs, timing information, and relational hierarchy within the pipeline structure.
 * Each job run belongs to both a pipeline run and a stage run, maintaining dual
 * relationships for flexible querying and reporting.
 * 
 * The entity supports both real-time status updates during execution and comprehensive
 * historical reporting after completion through its detailed field structure.
 */
@Entity
@Table(name = "job_runs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JobRun {

    /**
     * Represents the execution state of a job throughout its lifecycle.
     * Jobs begin in RUNNING state and transition to terminal SUCCESS or FAILED states
     * upon completion, enabling clear status tracking and outcome determination.
     */
    public enum Status {
        /** Job is currently executing */
        RUNNING, 
        /** Job completed successfully without errors */
        SUCCESS, 
        /** Job failed during execution with errors */
        FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 
     * Parent pipeline run that contains this job execution.
     * Maintains the primary relationship to the overall pipeline execution context
     * while allowing efficient pipeline-level job queries and aggregations.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pipeline_id", nullable = false)
    private PipelineRun pipelineRun;

    /** 
     * Parent stage run that directly contains this job execution.
     * Establishes the immediate hierarchical relationship for stage-level job
     * grouping and enables stage-focused progress tracking and reporting.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stage_run_id", nullable = false)
    private StageRun stageRun;

    /** 
     * Denormalized pipeline name for efficient querying and reporting.
     * Stored redundantly to avoid joins when filtering or grouping jobs by pipeline
     * name in reports and dashboards, optimizing read performance.
     */
    @Column(name = "pipeline", nullable = false)
    private String pipeline;

    /** 
     * Denormalized stage name for backward compatibility and quick filtering.
     * Maintained alongside the stage run relationship to support existing queries
     * and provide immediate stage context without additional database joins.
     */
    @Column(name = "stage", nullable = false)
    private String stage;

    @Column(name = "job_name", nullable = false)
    private String jobName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Status status;

    /** 
     * Accumulated execution output and error logs from the job.
     * Stores the complete console output generated during job execution,
     * including both standard output and error streams for debugging and
     * audit purposes. Uses TEXT column type to accommodate large log volumes.
     */
    @Column(name = "logs", columnDefinition = "TEXT")
    private String logs;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    /** 
     * Calculated execution duration in seconds.
     * Represents the total time taken for job execution from start to completion.
     * Can be either calculated automatically from timestamps or provided directly
     * from worker reports for precision in timing-sensitive environments.
     */
    @Column(name = "duration_sec")
    private Long durationSec;

    @Column(name = "allow_failure", nullable = false)
    @Builder.Default
    private boolean allowFailure = false;
}