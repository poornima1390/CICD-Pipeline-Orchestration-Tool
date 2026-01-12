package com.example.worker.service;

import com.example.validator.PipelineValidator;
import com.example.worker.model.ExecuteRequest;
import com.example.worker.model.JobResult;
import com.example.worker.util.DockerRunner;
import com.fasterxml.jackson.databind.ObjectMapper;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.yaml.snakeyaml.Yaml;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * Core service responsible for executing a pipeline on the worker node.
 *
 * Design / spec alignment:
 *  - Worker NEVER reads pipeline YAML from the filesystem.
 *    It only uses ExecuteRequest.pipelineYaml (inline string).
 *  - Worker does NOT validate Git branch/commit (CLI already enforces that).
 *  - Worker uses PipelineValidator to validate YAML content.
 *  - Worker supports BOTH job formats:
 *      (A) map-style:
 *          job:
 *            stage: build
 *            image: ...
 *            script: [...]
 *
 *      (B) list-of-maps style:
 *          job:
 *            - stage: build
 *            - image: ...
 *            - script:
 *                - ./gradlew build
 *
 *  - Worker sends run, stage, job updates to the server.
 *  - Server remains the source of truth for final pipeline/stage statuses.
 */
@Service
public class ExecutionService {

    @Value("${server.url:http://localhost:8080}")
    private String serverUrl;

    private static final MediaType JSON = MediaType.parse("application/json");

    private final ObjectMapper mapper = new ObjectMapper();

    private final OkHttpClient client = new OkHttpClient.Builder()
            .connectTimeout(Duration.ofSeconds(60))
            .writeTimeout(Duration.ofSeconds(60))
            .readTimeout(Duration.ofMinutes(3))
            .callTimeout(Duration.ofMinutes(5))
            .retryOnConnectionFailure(true)
            .build();

    /**
     * Entry point invoked by ExecuteController when the server posts
     * an ExecuteRequest for a given run.
     *
     * @param req incoming execution request
     * @return JobResult summarizing worker-side outcome
     */
    public JobResult executePipeline(ExecuteRequest req) {
        long runId = req.getRunId();
        System.out.println("▶ Worker executing run ID: " + runId);

        // Immediately mark pipeline RUNNING on the server.
        notifyRunStatusSafe(runId, "RUNNING", "Worker started execution");

        // 1) Validate + parse YAML content
        Map<String, Object> yaml = validateAndParseYaml(runId, req.getPipelineYaml());
        if (yaml == null) {
            // validateAndParseYaml already sent FAILED to server
            return JobResult.failed("Pipeline YAML invalid");
        }

        // 2) Extract stages + jobs
        List<String> stages = extractStages(yaml);
        Map<String, Map<String, Object>> jobs = extractJobs(yaml);

        System.out.println("📦 Parsed stages: " + stages);
        System.out.println("🧩 Parsed jobs: " + jobs.keySet());

        boolean hasBlockingFailures = false;

        // 3) Execute stages sequentially; within each stage execute jobs sequentially.
        try {
            for (String stage : stages) {
                System.out.println("\n=== Stage: " + stage + " ===");

                // Notify stage RUNNING; server will set final SUCCESS/FAILED.
                notifyStageSafe(runId, stage, "RUNNING");

                for (Map.Entry<String, Map<String, Object>> jobEntry : jobs.entrySet()) {
                    String jobName = jobEntry.getKey();
                    Map<String, Object> jobDef = jobEntry.getValue();

                    String jobStage = Objects.toString(jobDef.get("stage"), "");
                    if (!stage.equals(jobStage)) {
                        continue; // not this stage
                    }

                    boolean allowFailure = isAllowFailure(jobDef);

                    // Job RUNNING notification.
                    notifyJobSafe(
                            runId,
                            jobName,
                            stage,
                            "RUNNING",
                            "Starting " + jobName,
                            null,
                            allowFailure
                    );

                    boolean ok = runJob(req, jobName, stage, jobDef, allowFailure);

                    if (!ok && !allowFailure) {
                        hasBlockingFailures = true;
                    }
                }

                // Do NOT explicitly send SUCCESS / FAILED for stage here.
                // Server infers final stage status in updateStageIfComplete().
            }

            // Do NOT explicitly send SUCCESS / FAILED for the whole run.
            // Server infers final pipeline status once all stages complete.

            if (hasBlockingFailures) {
                return JobResult.failed("Pipeline finished with blocking job failures");
            } else {
                return JobResult.success("Pipeline finished; only allowed failures (if any) failed");
            }

        } catch (Exception ex) {
            String msg = "Unexpected error during execution: " + ex.getMessage();
            System.err.println("❌ " + msg);
            notifyRunStatusSafe(runId, "FAILED", msg);
            return JobResult.failed(msg);
        }
    }

    // ----------------------------------------------------------------------
    // YAML VALIDATION + PARSING
    // ----------------------------------------------------------------------

    /**
     * Validates YAML using PipelineValidator and parses it into a Map.
     *
     * @param runId       pipeline run ID (for server notifications)
     * @param yamlContent raw YAML string passed from the server
     * @return parsed YAML as a Map or null on failure
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> validateAndParseYaml(long runId, String yamlContent) {
        if (yamlContent == null || yamlContent.isBlank()) {
            String msg = "Pipeline YAML content is empty";
            System.err.println("❌ " + msg);
            notifyRunStatusSafe(runId, "FAILED", msg);
            return null;
        }

        // 1) Validate YAML structure / semantics via shared validator
        try {
            PipelineValidator validator = new PipelineValidator();
            if (!validator.validateYamlContent(yamlContent)) {
                String msg = "Pipeline YAML failed validation (see server/validator logs)";
                System.err.println("❌ " + msg);
                notifyRunStatusSafe(runId, "FAILED", msg);
                return null;
            }
            System.out.println("✅ Pipeline validation passed (worker-side)");
        } catch (Exception e) {
            String msg = "Validation error: " + e.getMessage();
            System.err.println("❌ " + msg);
            notifyRunStatusSafe(runId, "FAILED", msg);
            return null;
        }

        // 2) Parse YAML into a root Map
        try {
            Object root = new Yaml().load(yamlContent);
            if (!(root instanceof Map<?, ?> map)) {
                throw new IllegalArgumentException("Pipeline YAML root must be a mapping");
            }
            return (Map<String, Object>) map;
        } catch (Exception e) {
            String msg = "YAML parsing failed: " + e.getMessage();
            System.err.println("❌ " + msg);
            notifyRunStatusSafe(runId, "FAILED", msg);
            return null;
        }
    }

    // ----------------------------------------------------------------------
    // STAGE + JOB EXTRACTION (SUPPORTS BOTH FORMATS)
    // ----------------------------------------------------------------------

    /**
     * Extracts the list of stages from the YAML.
     * Fallback to default stages if not present.
     */
    private List<String> extractStages(Map<String, Object> yaml) {
        Object stages = yaml.get("stages");
        if (stages instanceof List<?> list) {
            return list.stream()
                    .map(Object::toString)
                    .collect(Collectors.toList());
        }
        // Fallback used if 'stages' is missing.
        return List.of("build", "test", "doc", "deploy");
    }

    /**
     * Extracts jobs from YAML and normalizes them into a consistent structure:
     *   - stage: String
     *   - image: String
     *   - working_dir: String
     *   - script: List<String>
     *   - failures: Boolean
     *   - needs: List<String>
     *
     * Supports both:
     *   A) map-style job definitions
     *   B) list-of-maps job definitions
     */
    @SuppressWarnings("unchecked")
    private Map<String, Map<String, Object>> extractJobs(Map<String, Object> yaml) {
        Map<String, Map<String, Object>> jobs = new LinkedHashMap<>();

        for (Map.Entry<String, Object> e : yaml.entrySet()) {
            String key = e.getKey();
            if ("pipeline".equals(key) || "stages".equals(key)) {
                continue;
            }

            Object val = e.getValue();

            // Case A: job is defined as a map
            if (val instanceof Map<?, ?> map) {
                Map<String, Object> jobMap = (Map<String, Object>) map;
                jobs.put(key, normalizeJobMap(jobMap));
            } else if (val instanceof List<?> list) {
                Map<String, Object> merged = new LinkedHashMap<>();
                List<String> scriptAccum = new ArrayList<>();
                List<String> needsAccum = new ArrayList<>();

                for (Object item : list) {
                    if (item instanceof Map<?, ?> part) {
                        for (Map.Entry<?, ?> fieldEntry : part.entrySet()) {
                            String fieldName = String.valueOf(fieldEntry.getKey());
                            Object fieldVal = fieldEntry.getValue();

                            switch (fieldName) {
                                case "stage" -> merged.put("stage", fieldVal);
                                case "image" -> merged.put("image", fieldVal);
                                case "working_dir" -> merged.put("working_dir", fieldVal);
                                case "failures" -> merged.put("failures", fieldVal);
                                case "needs" -> {
                                    if (fieldVal instanceof List<?> needsList) {
                                        for (Object n : needsList) {
                                            if (n instanceof String s) {
                                                needsAccum.add(s);
                                            }
                                        }
                                    }
                                }
                                case "script" -> {
                                    if (fieldVal instanceof String s) {
                                        scriptAccum.add(s);
                                    } else if (fieldVal instanceof List<?> scriptList) {
                                        for (Object s : scriptList) {
                                            if (s instanceof String s2) {
                                                scriptAccum.add(s2);
                                            }
                                        }
                                    }
                                }
                                default -> {
                                    // ignore unknown fields in this format
                                }
                            }
                        }
                    } else if (item instanceof String s) {
                        // bare string in list is assumed to be a script line
                        scriptAccum.add(s);
                    }
                }

                if (!scriptAccum.isEmpty()) {
                    merged.put("script", scriptAccum);
                }
                if (!needsAccum.isEmpty()) {
                    merged.put("needs", needsAccum);
                }

                jobs.put(key, normalizeJobMap(merged));
            } else {
                System.out.println("⚠ Skipping unknown job type for key=" + key +
                        " (type=" + (val == null ? "null" : val.getClass().getSimpleName()) + ")");
            }
        }

        System.out.println("🧪 Jobs after normalization:");
        for (Map.Entry<String, Map<String, Object>> entry : jobs.entrySet()) {
            System.out.println("  • " + entry.getKey() + " -> " + entry.getValue());
        }

        return jobs;
    }

    /**
     * Normalizes a job definition and ensures types:
     *  - script is always List<String>
     *  - failures is Boolean (or absent)
     *  - needs is List<String>
     */
    @SuppressWarnings("unchecked")
    private Map<String, Object> normalizeJobMap(Map<String, Object> in) {
        Map<String, Object> out = new LinkedHashMap<>();

        Object stage = in.get("stage");
        if (stage instanceof String s) {
            out.put("stage", s);
        }

        Object image = in.get("image");
        if (image instanceof String s) {
            out.put("image", s);
        }

        Object workingDir = in.get("working_dir");
        if (workingDir instanceof String s) {
            out.put("working_dir", s);
        }

        // Script normalization
        Object script = in.get("script");
        List<String> cmds = new ArrayList<>();
        if (script instanceof String s) {
            cmds.add(s);
        } else if (script instanceof List<?> l) {
            for (Object x : l) {
                if (x instanceof String s2) {
                    cmds.add(s2);
                }
            }
        }
        if (!cmds.isEmpty()) {
            out.put("script", cmds);
        }

        // Failures flag (mapped to allowFailure)
        Object failures = in.get("failures");
        if (failures instanceof Boolean b) {
            out.put("failures", b);
        } else if (failures instanceof String s) {
            out.put("failures", Boolean.parseBoolean(s));
        }

        // Needs (dependencies) - currently not enforced in execution order,
        // but preserved for potential future use
        Object needs = in.get("needs");
        if (needs instanceof List<?> l) {
            List<String> ns = l.stream()
                    .filter(o -> o instanceof String)
                    .map(Object::toString)
                    .collect(Collectors.toList());
            if (!ns.isEmpty()) {
                out.put("needs", ns);
            }
        }

        return out;
    }

    /**
     * Reads the 'failures' flag and converts to allowFailure.
     * Default is false (blocking).
     */
    private boolean isAllowFailure(Map<String, Object> jobDef) {
        Object v = jobDef.get("failures");
        if (v instanceof Boolean b) {
            return b;
        }
        if (v instanceof String s) {
            return Boolean.parseBoolean(s);
        }
        return false;
    }

    // ----------------------------------------------------------------------
    // JOB EXECUTION (Docker)
    // ----------------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private boolean runJob(ExecuteRequest req,
                           String jobName,
                           String stage,
                           Map<String, Object> jobDef,
                           boolean allowFailure) {

        String image = Objects.toString(jobDef.getOrDefault("image", "gradle:jdk17"));
        String workingDir = Objects.toString(jobDef.getOrDefault("working_dir", "."));
        List<String> commands =
                (List<String>) jobDef.getOrDefault("script", List.<String>of());

        System.out.println("▶ Running job: " + jobName +
                " (image=" + image +
                ", wd=" + workingDir +
                ", allow_failure=" + allowFailure + ")");

        long start = System.currentTimeMillis();

        for (String cmd : commands) {
            boolean ok = DockerRunner.run(image, req.getProjectRoot(), workingDir, cmd);
            if (!ok) {
                long duration = (System.currentTimeMillis() - start) / 1000;
                notifyJobSafe(
                        req.getRunId(),
                        jobName,
                        stage,
                        "FAILED",
                        "Failed command: " + cmd,
                        duration,
                        allowFailure
                );
                return false;
            }
        }

        long duration = (System.currentTimeMillis() - start) / 1000;
        notifyJobSafe(
                req.getRunId(),
                jobName,
                stage,
                "SUCCESS",
                "Completed successfully",
                duration,
                allowFailure
        );
        return true;
    }

    // ----------------------------------------------------------------------
    // SERVER NOTIFICATION HELPERS
    // ----------------------------------------------------------------------

    /** POST /api/run/{id}/status */
    private void notifyRunStatusSafe(long runId, String status, String message) {
        try {
            Map<String, Object> payload = Map.of("status", status, "message", message);
            RequestBody body = RequestBody.create(mapper.writeValueAsBytes(payload), JSON);
            Request req = new Request.Builder()
                    .url(serverUrl + "/api/run/" + runId + "/status")
                    .post(body)
                    .build();
            safeCall(req, "notifyRunStatus(" + status + ")");
        } catch (Exception e) {
            System.err.println("Failed to build notifyRunStatus: " + e.getMessage());
        }
    }

    /** POST /api/run/{id}/stage */
    private void notifyStageSafe(long runId, String stageName, String status) {
        try {
            Map<String, Object> payload = Map.of("stageName", stageName, "status", status);
            RequestBody body = RequestBody.create(mapper.writeValueAsBytes(payload), JSON);
            Request req = new Request.Builder()
                    .url(serverUrl + "/api/run/" + runId + "/stage")
                    .post(body)
                    .build();
            safeCall(req, "notifyStage(" + stageName + "," + status + ")");
        } catch (Exception e) {
            System.err.println("Failed to build notifyStage: " + e.getMessage());
        }
    }

    /**
     * POST /api/run/{id}/job
     * Includes "allowFailure" so the server-side JobStatusUpdate DTO
     * can drive allow-failure semantics.
     */
    private void notifyJobSafe(long runId,
                               String jobName,
                               String stage,
                               String status,
                               String logs,
                               Long durationSec,
                               Boolean allowFailure) {
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("jobName", jobName);
            payload.put("stage", stage);
            payload.put("status", status);
            if (logs != null) {
                payload.put("logs", logs);
            }
            if (durationSec != null) {
                payload.put("durationSec", durationSec);
            }
            if (allowFailure != null) {
                payload.put("allowFailure", allowFailure);
            }

            RequestBody body = RequestBody.create(mapper.writeValueAsBytes(payload), JSON);
            Request req = new Request.Builder()
                    .url(serverUrl + "/api/run/" + runId + "/job")
                    .post(body)
                    .build();
            safeCall(req, "notifyJob(" + jobName + "," + status + ")");
        } catch (Exception e) {
            System.err.println("Failed to build notifyJob: " + e.getMessage());
        }
    }

    /** Simple HTTP call wrapper with retries and exponential backoff. */
    private void safeCall(Request req, String context) {
        int attempts = 3;
        long backoffMs = 1000L;
        for (int i = 1; i <= attempts; i++) {
            try (Response resp = client.newCall(req).execute()) {
                if (resp != null && resp.isSuccessful()) {
                    return;
                }
                int code = resp != null ? resp.code() : -1;
                System.err.println("⚠ Server returned " + code + " during " + context + " (attempt " + i + ")");
            } catch (Exception e) {
                System.err.println("⚠ " + context + " attempt " + i + " failed: " + e.getMessage());
            }

            try {
                TimeUnit.MILLISECONDS.sleep(backoffMs);
            } catch (InterruptedException ignored) {
                Thread.currentThread().interrupt();
                return;
            }
            backoffMs *= 2;
        }
        System.err.println("❌ Could not reach server after retries for " + context);
    }
}
