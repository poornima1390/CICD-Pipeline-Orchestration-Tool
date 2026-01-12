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
 * Represents a stage execution within a pipeline run in the CI/CD system.
 * Serves as an intermediate grouping entity between pipeline runs and job runs,
 * enabling logical organization of jobs into sequential or parallel stages.
 * Tracks stage-level status, timing, and progression independently from individual
 * jobs while aggregating results from contained job executions.
 * 
 * Stages provide the structural framework for pipeline organization and enable
 * stage-focused reporting and progress tracking within complex pipeline executions.
 */
@Entity
@Table(name = "stage_runs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StageRun {

    /**
     * Represents the execution state of a stage throughout its lifecycle.
     * Stages begin in RUNNING state and transition to terminal SUCCESS or FAILED states
     * upon completion of all contained jobs, enabling stage-level status tracking
     * and pipeline progression monitoring.
     */
    public enum Status {
        /** Stage is currently executing contained jobs */
        RUNNING, 
        /** All jobs in the stage completed successfully */
        SUCCESS, 
        /** One or more jobs in the stage failed during execution */
        FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** 
     * Parent pipeline run that contains this stage execution.
     * Maintains the hierarchical relationship to the overall pipeline context
     * while enabling efficient pipeline-level stage queries and timeline reporting.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "pipeline_run_id", nullable = false)
    private PipelineRun pipelineRun;

    /** 
     * Denormalized pipeline name for efficient querying and reporting.
     * Stored redundantly to avoid joins when filtering or grouping stages by pipeline
     * name, optimizing read performance for stage-focused reports and dashboards.
     */
    @Column(name = "pipeline", nullable = false)
    private String pipeline;

    @Column(name = "stage_name", nullable = false)
    private String stageName;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private Status status;

    @Column(name = "started_at")
    private LocalDateTime startedAt;

    @Column(name = "completed_at")
    private LocalDateTime completedAt;
}