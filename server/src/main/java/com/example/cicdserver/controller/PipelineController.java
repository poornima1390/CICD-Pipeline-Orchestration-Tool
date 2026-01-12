package com.example.cicdserver.controller;

import com.example.cicdserver.dto.JobStatusUpdate;
import com.example.cicdserver.dto.RunRequest;
import com.example.cicdserver.dto.RunResponse;
import com.example.cicdserver.dto.RunStatusCliDto;
import com.example.cicdserver.dto.RunStatusUpdate;
import com.example.cicdserver.dto.StageStatusUpdate;
import com.example.cicdserver.service.PipelineService;
import com.example.cicdserver.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.example.cicdserver.service.PipelineQueryService;


/**
 * REST controller responsible for handling all pipeline execution API operations.
 *
 * Updated design:
 * - Server receives pipeline YAML CONTENT from CLI (not a file path).
 * - Worker receives YAML directly through ExecuteRequest.
 * - Server does not read or load any YAML files.
 *
 * Endpoints:
 * 1. POST /api/run               — create a new pipeline run (CLI → server)
 * 2. POST /api/run/{id}/status   — worker pipeline status updates
 * 3. POST /api/run/{id}/stage    — worker stage status updates
 * 4. POST /api/run/{id}/job      — worker job status/logs updates
 * 5. GET  /api/health            — health check
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class PipelineController {

    private final PipelineService pipelineService;
    private final ReportService reportService;
    private final PipelineQueryService queryService;

    /**
     * Triggered by the CLI client.
     * Creates a new pipeline run and dispatches it to the worker.
     *
     * Updated specification:
     * - Request may contain either pipelineName OR pipelineYaml.
     * - Server does not read YAML files; CLI sends YAML directly.
     *
     * @param request RunRequest containing pipelineName or pipelineYaml
     * @return ResponseEntity with runId and initial status
     */
    @PostMapping("/run")
    public ResponseEntity<RunResponse> startPipeline(@RequestBody RunRequest request) {
        long runId = pipelineService.createAndDispatchRun(request);
        return ResponseEntity.ok(new RunResponse(runId, "QUEUED"));
    }

    /**
     * Worker → server: updates pipeline-level status.
     *
     * @param runId pipeline run ID
     * @param update status update payload
     * @return empty HTTP 200 response
     */
    @PostMapping("/run/{runId}/status")
    public ResponseEntity<Void> updateRunStatus(
            @PathVariable Long runId,
            @RequestBody RunStatusUpdate update) {

        pipelineService.updateRunStatus(runId, update);
        return ResponseEntity.ok().build();
    }

    /**
     * Worker → server: inserts or updates job-level execution details.
     *
     * @param runId pipeline run ID
     * @param update job status/logs update payload
     * @return empty HTTP 200 response
     */
    @PostMapping("/run/{runId}/job")
    public ResponseEntity<Void> updateJobStatus(
            @PathVariable Long runId,
            @RequestBody JobStatusUpdate update) {

        pipelineService.upsertJob(runId, update);
        return ResponseEntity.ok().build();
    }

    /**
     * Worker → server: inserts or updates stage-level execution details.
     *
     * @param runId pipeline run ID
     * @param update stage details update payload
     * @return empty HTTP 200 response
     */
    @PostMapping("/run/{runId}/stage")
    public ResponseEntity<Void> updateStageStatus(
            @PathVariable Long runId,
            @RequestBody StageStatusUpdate update) {

        pipelineService.upsertStage(runId, update);
        return ResponseEntity.ok().build();
    }

    /**
     * Basic service health check.
     *
     * @return server availability confirmation
     */
    @GetMapping("/health")
    public ResponseEntity<String> health() {
        return ResponseEntity.ok("Server is up and running");
    }

    /**
     * Server → cli: updates pipeline-level status.
     *
     * @param runId pipeline run ID
     * @return empty HTTP 200 response
     */
    @GetMapping("/run/{runId}/status")
    public ResponseEntity<RunStatusCliDto> getRunStatus(@PathVariable Long runId) {
        return ResponseEntity.ok(queryService.getRunStatus(runId));
    }

}
