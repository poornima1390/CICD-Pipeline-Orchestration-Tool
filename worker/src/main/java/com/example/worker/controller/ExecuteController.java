package com.example.worker.controller;

import com.example.worker.model.ExecuteRequest;
import com.example.worker.model.JobResult;
import com.example.worker.service.ExecutionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;


/**
 * REST endpoint used by the CI/CD Server to trigger execution on this Worker.
 *
 * Alignment with architecture:
 *  - Receives ExecuteRequest containing the FULL pipeline YAML as a String.
 *  - Does not deal with files or Git; simply forwards to ExecutionService.
 */
@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ExecuteController {

    private final ExecutionService executionService;

    /**
     * Trigger execution of a pipeline on this worker.
     *
     * @param req ExecuteRequest containing:
     *            - runId
     *            - projectRoot
     *            - pipelineYaml
     *            - branch / commit (for logs only)
     * @return JobResult summarizing the worker-side outcome
     */
    @PostMapping("/execute")
    public ResponseEntity<JobResult> executePipeline(@RequestBody ExecuteRequest req) {
        System.out.println("Worker received ExecuteRequest for runId=" + req.getRunId());
        JobResult result = executionService.executePipeline(req);
        return ResponseEntity.ok(result);
    }
}
