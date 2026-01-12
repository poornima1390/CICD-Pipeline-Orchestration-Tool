package com.example.cicdserver.service;

import com.example.cicdserver.dto.ExecuteRequest;
import com.example.cicdserver.dto.JobStatusUpdate;
import com.example.cicdserver.dto.RunRequest;
import com.example.cicdserver.dto.RunStatusUpdate;
import com.example.cicdserver.dto.StageStatusUpdate;
import com.example.cicdserver.model.JobRun;
import com.example.cicdserver.model.PipelineRun;
import com.example.cicdserver.model.StageRun;
import com.example.cicdserver.repository.JobRunRepository;
import com.example.cicdserver.repository.PipelineRunRepository;
import com.example.cicdserver.repository.StageRunRepository;
import com.example.validator.PipelineValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import lombok.RequiredArgsConstructor;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Core orchestration service for managing the full lifecycle of a CI/CD pipeline run.
 *
 * Design rules:
 *  - Server never reads pipeline files from disk.
 *  - CLI sends pipelineName when using --name.
 *  - CLI sends pipelineYaml when using --file.
 *  - Branch and commit have already been validated in the CLI.
 *  - Worker receives YAML content (if provided) via ExecuteRequest.
 */
@Service
@RequiredArgsConstructor
public class PipelineService {

    private final PipelineRunRepository runRepo;
    private final StageRunRepository stageRepo;
    private final JobRunRepository jobRepo;
    private final ObjectMapper mapper = new ObjectMapper();

    @Value("${worker.url:http://localhost:9090}")
    private String workerUrl;

    /**
     * Creates a new pipeline run and dispatches it to a worker node.
     *
     * Spec alignment:
     *  - Either pipelineName (from --name) or pipelineYaml (from --file) must be present.
     *  - For --name runs: pipelineName is set, pipelineYaml may be null.
     *  - For --file runs: pipelineYaml is set, pipelineName may be set by CLI
     *    (for example to the file's base name), but the server does not infer it.
     *
     * @param req incoming request from CLI
     * @return runId of the created PipelineRun
     */
    public long createAndDispatchRun(RunRequest req) {
        
        boolean hasName = req.getPipelineName() != null && !req.getPipelineName().isBlank();
        boolean hasYaml = req.getPipelineYaml() != null && !req.getPipelineYaml().isBlank();

        // At least one must be provided. This matches the spec semantics
        // where CLI passes either a named pipeline or an inline YAML.
        if (req.getPipelineYaml() != null && !req.getPipelineYaml().isBlank()) {
            PipelineValidator validator = new PipelineValidator();
            if (!validator.validateYamlContent(req.getPipelineYaml())) {
                throw new IllegalArgumentException("Invalid pipeline YAML (validation failed)");
            }
        }



        // 1. Decide canonical pipeline name:
        //    - If CLI sent a name, use it directly.
        //    - Otherwise fall back to a generic name for ad-hoc YAML.
        String pipelineName = hasName ? req.getPipelineName().trim() : "inline-pipeline";

        // 2. Create PipelineRun entity
        PipelineRun run = new PipelineRun();
        run.setPipelineName(pipelineName);
        // Option C: for named pipelines we let the worker resolve the file path,
        // so pipelineFile is left null at the server level.
        run.setPipelineFile(null);
        run.setPipelineYaml(hasYaml ? req.getPipelineYaml() : null);
        run.setBranch(req.getBranch());
        run.setCommit(req.getCommit());
        run.setStatus(PipelineRun.Status.QUEUED);
        run.setStartedAt(LocalDateTime.now());

        // 3. Assign next run number for this pipeline
        int runNo = runRepo.findMaxRunNoByPipelineName(pipelineName).orElse(0) + 1;
        run.setRunNo(runNo);

        // 4. Persist run (capture saved instance so id is available)
        PipelineRun saved = runRepo.save(run);
        if (saved != null) {
            run = saved;
        }

        // 5. Dispatch to worker (async)
        ExecuteRequest exec = new ExecuteRequest(
                run.getId(),
                req.getProjectRoot(),
                req.getPipelineYaml(), // may be null for --name runs
                req.getBranch(),
                req.getCommit()
        );
        System.out.println(exec);

        dispatchToWorker(exec);

        return run.getId();
    }

    /**
     * Dispatches an execution request to the worker in a background thread.
     */
    private void dispatchToWorker(ExecuteRequest request) {
        OkHttpClient client = new OkHttpClient.Builder()
                .connectTimeout(Duration.ofSeconds(30))
                .writeTimeout(Duration.ofMinutes(5))
                .readTimeout(Duration.ofMinutes(15))
                .build();

        RequestBody body;
        try {
            body = RequestBody.create(
                    mapper.writeValueAsBytes(request),
                    MediaType.parse("application/json")
            );
        } catch (IOException e) {
            throw new RuntimeException("Failed to serialize worker request", e);
        }

        Request httpReq = new Request.Builder()
                .url(workerUrl + "/api/execute")
                .post(body)
                .build();

        new Thread(() -> {
            try (Response resp = client.newCall(httpReq).execute()) {
                if (!resp.isSuccessful()) {
                    System.err.println("[WORKER DISPATCH] Failed: HTTP " + resp.code());
                } else {
                    System.out.println("[WORKER DISPATCH] Worker accepted run " + request.runId());
                }
            } catch (IOException e) {
                System.err.println("[WORKER DISPATCH] Connection error: " + e.getMessage());
            }
        }).start();

        
    }

    /**
     * Updates pipeline run status from worker.
     */
    public void updateRunStatus(Long runId, RunStatusUpdate upd) {
        PipelineRun run = runRepo.findById(runId).orElseThrow();
        run.setStatus(PipelineRun.Status.valueOf(upd.status()));
        run.setMessage(upd.message());

        if (run.getStatus() != PipelineRun.Status.RUNNING) {
            run.setCompletedAt(LocalDateTime.now());
        }

        runRepo.save(run);
    }

    /**
     * Upserts a StageRun entity.
     */
    public void upsertStage(Long runId, StageStatusUpdate upd) {
        PipelineRun run = runRepo.findById(runId).orElseThrow();

        String stageName = upd.getStageName() != null ? upd.getStageName() : "default";

        StageRun stage = stageRepo.findByPipelineRunIdAndStageName(runId, stageName)
                .orElseGet(() -> {
                    StageRun s = new StageRun();
                    s.setPipelineRun(run);
                    s.setPipeline(run.getPipelineName());
                    s.setStageName(stageName);
                    s.setStatus(StageRun.Status.RUNNING);
                    s.setStartedAt(LocalDateTime.now());
                    return s;
                });

        if (upd.getStatus() != null) {
            stage.setStatus(StageRun.Status.valueOf(upd.getStatus()));
            if (stage.getStatus() != StageRun.Status.RUNNING) {
                stage.setCompletedAt(LocalDateTime.now());
            }
        }

        stageRepo.save(stage);
    }

    /**
     * Upserts a JobRun including allow_failure and log aggregation.
     */
    public void upsertJob(Long runId, JobStatusUpdate upd) {
        PipelineRun run = runRepo.findById(runId)
                .orElseThrow(() -> new IllegalArgumentException("Pipeline run not found"));

        // 1. StageRun
        StageRun stage = stageRepo.findByPipelineRunIdAndStageName(runId, upd.getStage())
                .orElseGet(() -> {
                    StageRun s = new StageRun();
                    s.setPipelineRun(run);
                    s.setPipeline(run.getPipelineName());
                    s.setStageName(upd.getStage());
                    s.setStatus(StageRun.Status.RUNNING);
                    s.setStartedAt(LocalDateTime.now());
                    return stageRepo.save(s);
                });

        // 2. JobRun
        List<JobRun> jobsInStage = jobRepo.findByStageRunIdOrderByIdAsc(stage.getId());

        JobRun job = jobsInStage.stream()
                .filter(j -> j.getJobName().equals(upd.getJobName()))
                .findFirst()
                .orElseGet(() -> {
                    JobRun j = new JobRun();
                    j.setPipelineRun(run);
                    j.setStageRun(stage);
                    j.setPipeline(run.getPipelineName());
                    j.setStage(upd.getStage());
                    j.setJobName(upd.getJobName());
                    j.setStatus(JobRun.Status.RUNNING);
                    j.setStartedAt(LocalDateTime.now());
                    return j;
                });

        boolean allowFailure = upd.getAllowFailure() != null && upd.getAllowFailure();
        job.setAllowFailure(allowFailure);

        if (upd.getLogs() != null) {
            String existing = job.getLogs();
            job.setLogs(existing == null ? upd.getLogs() : existing + "\n" + upd.getLogs());
        }

        if (upd.getStatus() != null) {
            JobRun.Status newStatus = JobRun.Status.valueOf(upd.getStatus());
            job.setStatus(newStatus);

            if (newStatus != JobRun.Status.RUNNING) {
                job.setCompletedAt(LocalDateTime.now());
                if (upd.getDurationSec() != null) {
                    job.setDurationSec(upd.getDurationSec());
                }
            }
        }

        jobRepo.save(job);

        // 3. Stage and pipeline completion checks
        updateStageIfComplete(stage);
        stageRepo.save(stage);

        updatePipelineIfComplete(run);
        runRepo.save(run);
    }

    /**
     * Stage-level completion logic with allow_failure semantics.
     */
    private void updateStageIfComplete(StageRun stage) {
        List<JobRun> jobs = jobRepo.findByStageRunIdOrderByIdAsc(stage.getId());

        boolean allDone = jobs.stream().allMatch(j ->
                j.getStatus() == JobRun.Status.SUCCESS
                        || j.getStatus() == JobRun.Status.FAILED);

        if (!allDone) {
            return;
        }

        boolean blockingFailure = jobs.stream().anyMatch(j ->
                j.getStatus() == JobRun.Status.FAILED && !j.isAllowFailure());

        stage.setStatus(blockingFailure
                ? StageRun.Status.FAILED
                : StageRun.Status.SUCCESS);

        stage.setCompletedAt(LocalDateTime.now());
    }

    /**
     * Pipeline-level completion logic based on all stages.
     */
    private void updatePipelineIfComplete(PipelineRun run) {
        List<StageRun> stages =
                stageRepo.findByPipelineRunIdOrderByStartedAtAsc(run.getId());

        boolean allDone = stages.stream().allMatch(s ->
                s.getStatus() == StageRun.Status.SUCCESS
                        || s.getStatus() == StageRun.Status.FAILED);

        if (!allDone) {
            return;
        }

        boolean hasFailures = stages.stream().anyMatch(s ->
                s.getStatus() == StageRun.Status.FAILED);

        run.setStatus(hasFailures
                ? PipelineRun.Status.FAILED
                : PipelineRun.Status.SUCCESS);

        run.setCompletedAt(LocalDateTime.now());
    }
}
