package com.example.cicdserver.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Id;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Column;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;

@SuppressFBWarnings(
        value = {"EI_EXPOSE_REP", "EI_EXPOSE_REP2"},
        justification = "JPA entity relationships must expose objects"
)

/**
 * Represents a complete pipeline execution in the CI/CD system.
 * This entity is the root of the execution hierarchy and stores:
 *  • Source control info (branch, commit)
 *  • Pipeline definition info (name, file name, YAML content)
 *  • Execution lifecycle state (status, timing, messages)
 *  • A run number to support versioned execution history
 *
 * The server stores the *entire pipeline YAML content* since it cannot
 * access the developer's filesystem (Kubernetes environment). The YAML
 * is passed to workers during execution.
 */
@Entity
@Table(name = "pipeline_runs")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PipelineRun {

    /**
     * High-level lifecycle state of a pipeline run.
     */
    public enum Status {
        QUEUED,
        RUNNING,
        SUCCESS,
        FAILED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * Canonical name of the pipeline (e.g., "default" or "pipeline.yaml").
     */
    @Column(name = "pipeline_name", nullable = false)
    private String pipelineName;

    /**
     * The original file name (or relative path) passed by the CLI.
     * Stored only for reference/reporting. May be null if a named pipeline was used.
     */
    @Column(name = "pipeline_file")
    private String pipelineFile;

    /**
     * Full YAML content of the pipeline definition.
     * Stored because the server cannot access developer filesystem.
     * 
     * The worker receives and executes this content.
     */
    @Column(name = "pipeline_yaml", columnDefinition = "TEXT")
    private String pipelineYaml;

    /**
     * Sequential run number for the given pipeline.
     * Provides history ordering (Run #1, #2, #3…)
     */
    @Column(name = "run_no", nullable = false)
    private Integer runNo;

    /**
     * Git branch used for this run.
     */
    @Column(name = "branch")
    private String branch;

    /**
     * Git commit hash used for this run.
     */
    @Column(name = "commit")
    private String commit;

    /**
     * Repository URL (may be optional depending on your spec).
     */
    @Column(name = "repo_url")
    private String repoUrl;

    /**
     * Current pipeline execution state.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "status")
    private Status status;

    /**
     * Optional human-readable message set by worker/server on completion/failure.
     */
    @Column(name = "message", columnDefinition = "TEXT")
    private String message;

    /** Timestamp when the run was created/started. */
    @Column(name = "started_at")
    private LocalDateTime startedAt;

    /** Timestamp when the run reached a terminal state. */
    @Column(name = "completed_at")
    private LocalDateTime completedAt;
}
