package com.example.worker.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Worker-side DTO for the pipeline execution request.
 *
 * The worker receives:
 *  - YAML content (pipelineYaml)
 *  - project root path for Docker mounts
 *  - branch and commit values for informational/debugging purposes
 *
 * Worker does NOT:
 *  - read any YAML file from disk
 *  - validate Git state (CLI already does this)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExecuteRequest {

    private long runId;

    /** Absolute project root path (used for Docker mount only) */
    private String projectRoot;

    /** FULL YAML content of the pipeline (not a path) */
    private String pipelineYaml;

    /** Git branch used during this run (informational) */
    private String branch;

    /** Git commit used during this run (informational) */
    private String commit;
}
