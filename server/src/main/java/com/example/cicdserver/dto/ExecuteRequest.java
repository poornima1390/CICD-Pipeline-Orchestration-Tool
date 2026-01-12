package com.example.cicdserver.dto;

import lombok.Builder;

/**
 * Data transfer object for dispatching pipeline execution requests
 * from the CI/CD Server to Worker nodes.
 *
 * This updated version follows the new specification:
 * - The worker receives the RAW YAML CONTENT directly (pipelineYaml).
 * - No file paths are sent, because workers run in Kubernetes and
 *   cannot access developer machine file systems.
 *
 * The worker uses these fields to:
 *   1) Parse the pipeline definition
 *   2) Execute stages and jobs
 *   3) Send status updates back to the server
 */
@Builder
public record ExecuteRequest(

        /**
         * Unique identifier of the pipeline run created by the server.
         */
        long runId,

        /**
         * Absolute path to the developer's project root.
         * This is used only if the worker performs Git-based checkout.
         * The worker never accesses this path directly on the server side.
         */
        String projectRoot,

        /**
         * Raw YAML content of the pipeline definition.
         * Replaces the earlier file-path approach.
         * This is the only source needed by the worker to start parsing.
         */
        String pipelineYaml,

        /**
         * Git branch for this execution. Always matches developer's current branch
         * (validated in the CLI before request is sent).
         */
        String branch,

        /**
         * Git commit hash for this execution. Always matches developer's current commit
         * (validated in the CLI before request is sent).
         */
        String commit
) {
        
}
