package com.example.cicdserver.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data transfer object for initiating new pipeline executions from CLI clients.
 * This version follows the updated specification where the server receives
 * the pipeline YAML CONTENT directly rather than a file path.
 *
 * Clients must provide either:
 *   1) pipelineName  – predefined pipeline under .pipelines
 *   OR
 *   2) pipelineYaml  – inline YAML contents for ad-hoc pipelines
 *
 * The server must NOT read files from disk (especially when deployed in
 * Kubernetes). Therefore, the CLI serializes the YAML file into this DTO and
 * transmits it directly.
 *
 * The server uses this object to create the pipeline run record and then
 * dispatch an ExecuteRequest containing all YAML to the worker container.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RunRequest {

    /**
     * Name of a predefined pipeline under the project's .pipelines directory.
     * Mutually exclusive with pipelineYaml.
     */
    private String pipelineName;

    /**
     * Raw YAML CONTENT of the pipeline file.
     * This replaces the earlier pipelineFile path approach.
     * The content is passed directly to the worker for parsing.
     */
    private String pipelineYaml;

    /**
     * Source control branch context for this execution.
     * This must match the developer's currently checked-out Git branch.
     */
    private String branch;

    /**
     * Specific git commit hash being built in this execution.
     * This must match the developer's currently checked-out commit.
     */
    private String commit;

    /**
     * Absolute path of the project root on the developer's machine.
     * Used only for worker-side checkout operations (if worker performs Git actions).
     * The server does NOT access this path.
     */
    private String projectRoot;
}
