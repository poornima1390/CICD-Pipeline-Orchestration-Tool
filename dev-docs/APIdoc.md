
# CI/CD Server & Worker HTTP API

## 1. Overview

This document describes the HTTP APIs exposed by:

* **Server** – Orchestrates pipeline runs, persists state, and serves CLI.
* **Worker** – Executes pipeline jobs inside Docker and reports status back.

---

## 2. Base URLs

* **Server (Spring Boot)**
  `http://localhost:8080/api/`

* **Worker (Spring Boot)**
  `http://localhost:9090/api/`
  

---

## 3. Authentication

* **Authentication:** None
* No API keys or tokens are required. All endpoints are open within the trusted environment.

---

## 4. Error Handling

The server and worker use **Spring Boot defaults**:

* **400 Bad Request**

  * Returned when JSON is invalid or required fields are missing / malformed.
* **404 Not Found**

  * Returned when the requested resource (e.g., `runId`) does not exist.
* **500 Internal Server Error**

  * Returned for unhandled internal errors (e.g., database or network failures).

Error bodies are the usual Spring-style error responses (JSON with fields like `timestamp`, `status`, `error`, `path`).

---

## 5. Server API (PipelineController)

Base path: `http://localhost:8080/api`

### 5.1 Start a Pipeline Run

**POST** `/api/run`

Create a new pipeline run and dispatch it to the worker.

* **Description:**
  Triggered by the CLI. Accepts either a **named pipeline** (to be resolved on worker) or **inline YAML content**.

#### Request Body (RunRequest)

```json
{
  "pipelineName": "build-and-test",
  "pipelineYaml": null,
  "branch": "main",
  "commit": "abc123def456",
  "projectRoot": "/absolute/path/to/project"
}
```

* `pipelineName` (string, required) – Logical name of the pipeline (for `--name` runs).
* `pipelineYaml` (string, required) – Full YAML content of the pipeline (for `--file` runs).
* `branch` (string, optional) – Git branch used by CLI.
* `commit` (string, optional) – Git commit hash used by CLI.
* `projectRoot` (string, required) – Absolute project root path for the worker’s Docker mounts.

> At least **one** of `pipelineName` or `pipelineYaml` must be non-blank.
> Server **does not read** pipeline files; it only uses YAML sent in the request.

#### Response (RunResponse)

**200 OK**

```json
{
  "runId": 42,
  "status": "QUEUED"
}
```

* `runId` (long) – ID of the created pipeline run.
* `status` (string) – Initial status, always `"QUEUED"` at creation time.

---

### 5.2 Update Pipeline Run Status (Worker → Server)

**POST** `/api/run/{runId}/status`

Worker uses this to update pipeline-level status.

#### Path Parameters

* `runId` (long, required) – ID of the pipeline run.

#### Request Body (RunStatusUpdate)

```json
{
  "status": "RUNNING",
  "message": "Worker started execution"
}
```

* `status` (string, required) – One of `QUEUED`, `RUNNING`, `SUCCESS`, `FAILED`.
* `message` (string, optional) – Human-readable message / log snippet.

The server:

* Updates `PipelineRun.status` and `PipelineRun.message`.
* Sets `completedAt` when status is no longer `RUNNING`.

#### Response

* **200 OK** – Status updated.

---

### 5.3 Upsert Job Status (Worker → Server)

**POST** `/api/run/{runId}/job`

Worker sends job status updates, including logs and `allowFailure`.

#### Path Parameters

* `runId` (long, required) – ID of the pipeline run.

#### Request Body (JobStatusUpdate)

```json
{
  "jobName": "build",
  "stage": "build",
  "status": "RUNNING",
  "logs": "Starting build",
  "durationSec": null,
  "allowFailure": false
}
```

* `jobName` (string, required) – Job name (YAML key).
* `stage` (string, required) – Stage this job belongs to.
* `status` (string, required) – One of `RUNNING`, `SUCCESS`, `FAILED`.
* `logs` (string, optional) – Log lines from worker.
* `durationSec` (number, required) – Execution duration in seconds.
* `allowFailure` (boolean, optional) – Whether failure of this job should **not** fail the stage/pipeline.

**Behavior:**

* If a job with same `jobName` in the stage already exists, it is updated.
* Otherwise a new `JobRun` is created.
* Logs are **appended** to previous logs for that job.
* When status is not `RUNNING`, `completedAt` and possibly `durationSec` are set.
* Stage and pipeline completion are re-evaluated:

  * Stage becomes `FAILED` if any non-`allowFailure` job failed; otherwise `SUCCESS`.
  * Pipeline becomes `FAILED` if any stage failed; otherwise `SUCCESS`.

#### Response

* **200 OK** – Job upserted.

---

### 5.4 Upsert Stage Status (Worker → Server)

**POST** `/api/run/{runId}/stage`

Worker uses this to create or update a stage entry.

#### Path Parameters

* `runId` (long, required) – ID of the pipeline run.

#### Request Body (StageStatusUpdate)

```json
{
  "stageName": "build",
  "status": "RUNNING",
  "message": "Stage started"
}
```

* `stageName` (string, optional) – Stage name.
  If null, server defaults to `"default"`.
* `status` (string, optional) – One of `RUNNING`, `SUCCESS`, `FAILED`.
* `message` (string, optional) – (If present in your DTO; you said `stageName, message`, but code primarily uses `status`.)

**Behavior:**

* If stage exists for `(runId, stageName)`, it is updated.
* Else a new `StageRun` is created with `RUNNING` status and `startedAt = now`.
* When status becomes non-`RUNNING`, `completedAt` is set.

#### Response

* **200 OK** – Stage upserted.

---

### 5.5 Get Pipeline Run Status (Server → CLI)

**GET** `/api/run/{runId}/status`

CLI polls this to fetch current run status.

#### Path Parameters

* `runId` (long, required) – ID of the pipeline run.

#### Response (RunStatusCliDto)

**200 OK**

```json
{
  "runId": 42,
  "pipeline": "build-and-test",
  "runNo": 3,
  "status": "RUNNING",
  "message": "Build stage in progress",
  "startedAt": "2025-12-01T11:20:15",
  "completedAt": null
}
```

* `runId` (long) – Pipeline run ID.
* `pipeline` (string) – Pipeline name.
* `runNo` (integer) – Sequential run number for that pipeline.
* `status` (string) – `QUEUED`, `RUNNING`, `SUCCESS`, or `FAILED`.
* `message` (string, nullable) – Latest summary message.
* `startedAt` (string, ISO-8601) – Start timestamp.
* `completedAt` (string or `"N/A"` or null) – Completion timestamp when finished.

---

### 5.6 Health Check

**GET** `/api/health`

Quick health check endpoint.

#### Response

**200 OK**

```text
Server is up and running
```
---

### 5.7 Report
Base path: `http://localhost:8080/api/report`

#### 5.7.1 Pipeline Summary

**GET** `/pipeline/{pipeline}`
Fetch summary of all runs for a given pipeline.

#### Response

```json
{
  "report": {
    "pipeline": "pipeline.yaml",
    "totalRuns": 12,
    "runs": [...]
  }
}
```

#### 5.7.2 Run Summary

**GET** `/pipeline/{pipeline}/run/{runNo}`
Fetch summary of the specified run for a given pipeline.

#### Response

```json
{
  "run-no" : 2,
    "status" : "SUCCESS",
    "git-branch" : "sprint10-impl",
    "git-hash" : "6b5030d2904251455b47f589b8864cc8fb645631",
    "start" : "2025-11-29T06:03:07.451901",
    "end" : "2025-11-29T06:03:52.674893"
}
```

#### 5.7.2 Stage Summary

**GET** `/pipeline/{pipeline}/run/{runNo}/stage/{stage}`
Fetch summary of the specified stage for a given pipeline.

#### Response

```json
{
  "stage" : "build",
    "status" : "SUCCESS",
    "git-branch" : "sprint10-impl",
    "git-hash" : "6b5030d2904251455b47f589b8864cc8fb645631",
    "start" : "2025-11-29T06:03:07.451901",
    "end" : "2025-11-29T06:03:52.674893"
}
```

#### 5.7.2 Job Summary

**GET** `/pipeline/{pipeline}/run/{runNo}/stage/{stage}/job/{job}`
Fetch summary of the specified job for a given pipeline.

#### Response

```json
{
  "job" : "compile",
    "status" : "SUCCESS",
    "git-branch" : "sprint10-impl",
    "git-hash" : "6b5030d2904251455b47f589b8864cc8fb645631",
    "start" : "2025-11-29T06:03:07.451901",
    "end" : "2025-11-29T06:03:52.674893"
}
```

---

## 6. Worker API

Base path: `http://localhost:9090/api`

### 6.1 Execute Pipeline (Server → Worker)

**POST** `/api/execute`

The server dispatches a run to the worker using this endpoint.

#### Request Body (ExecuteRequest)

```json
{
  "runId": 42,
  "projectRoot": "/absolute/path/to/project",
  "pipelineYaml": "stages:\n  - build\n  - test\njob_build:\n  stage: build\n  image: gradle:jdk17\n  script:\n    - ./gradlew build\n",
  "branch": "main",
  "commit": "abc123def456"
}
```

* `runId` (long, required) – Server-side pipeline run ID to associate callbacks with.
* `projectRoot` (string, required) – Host project root path to mount into Docker.
* `pipelineYaml` (string, required for YAML-inline runs) – Full YAML content.
* `branch` (string, optional) – Git branch (for logging/diagnostics).
* `commit` (string, optional) – Git commit hash (for logging/diagnostics).

**Behavior (ExecutionService):**

1. Marks run as `RUNNING` on the server via `/api/run/{id}/status`.
2. Validates YAML via **shared validator**:

   * Calls `PipelineValidator.validateYamlContent(yamlContent)`.
   * If invalid, sends `FAILED` status to server and returns a failed `JobResult`.
3. Parses YAML to extract:

   * **stages** list (or default: build, test, doc, deploy).
   * **jobs** with normalized fields:

     * `stage`, `image`, `working_dir`, `script[]`, `failures` (allowFailure), `needs[]`.
4. Executes stages sequentially, jobs sequentially within a stage.
5. For each job:

   * Sends job `RUNNING` → `SUCCESS`/`FAILED` via `/api/run/{id}/job`.
   * Uses `DockerRunner.run(...)` to actually execute commands inside Docker.
6. Relies on server to infer final stage and pipeline status from jobs.

#### Response (JobResult)

**200 OK**

```json
{
  "success": true,
  "message": "Pipeline finished; only allowed failures (if any) failed"
}
```

* `success` (boolean) – Overall worker-side outcome.
* `message` (string) – Summary (e.g. “Pipeline finished with blocking job failures”).

On internal error, it returns:

```json
{
  "success": false,
  "message": "Unexpected error during execution: <details>"
}
```

and also marks run as `FAILED` on the server.

---

## 7. Data Model Schemas

These schemas describe entities persisted on the server side.

### 7.1 PipelineRun

Represents a single pipeline execution.

```json
{
  "id": 42,
  "pipelineName": "build-and-test",
  "pipelineFile": null,
  "pipelineYaml": "stages: ...",
  "runNo": 3,
  "branch": "main",
  "commit": "abc123def456",
  "repoUrl": "https://github.com/your-org/example-repo.git",
  "status": "RUNNING",
  "message": "Build stage in progress",
  "startedAt": "2025-12-01T11:20:15",
  "completedAt": null
}
```

* `id` (long)
* `pipelineName` (string)
* `pipelineFile` (string or null) – historically used; now left null in server run creation.
* `pipelineYaml` (string or null) – inline YAML for `--file` runs.
* `runNo` (int)
* `branch` (string)
* `commit` (string)
* `repoUrl` (string or null) – if you store it.
* `status` (enum / string) – `QUEUED`, `RUNNING`, `SUCCESS`, `FAILED`.
* `message` (string or null)
* `startedAt` (ISO-8601 timestamp)
* `completedAt` (ISO-8601 or null)

---

### 7.2 StageRun

Represents a single stage execution within a pipeline run.

```json
{
  "id": 101,
  "pipelineRun": 42,
  "pipeline": "build-and-test",
  "stageName": "build",
  "status": "RUNNING",
  "startedAt": "2025-12-01T11:21:00",
  "completedAt": null
}
```

* `id` (long)
* `pipelineRun` (long or PipelineRun reference)
* `pipeline` (string) – Pipeline name (denormalized).
* `stageName` (string)
* `status` (string) – `RUNNING`, `SUCCESS`, `FAILED`.
* `startedAt` (ISO-8601 timestamp)
* `completedAt` (ISO-8601 or null)

---

### 7.3 JobRun

Represents a single job execution inside a stage.

```json
{
  "id": 501,
  "pipelineRun": 42,
  "stageRun": 101,
  "pipeline": "build-and-test",
  "stage": "build",
  "jobName": "build",
  "status": "SUCCESS",
  "logs": "Starting build...\nBUILD SUCCESSFUL",
  "startedAt": "2025-12-01T11:21:05",
  "completedAt": "2025-12-01T11:22:10",
  "durationSec": 65,
  "allowFailure": false
}
```

* `id` (long)
* `pipelineRun` (long or PipelineRun reference)
* `stageRun` (long or StageRun reference)
* `pipeline` (string) – Pipeline name.
* `stage` (string) – Stage name.
* `jobName` (string)
* `status` (string) – `RUNNING`, `SUCCESS`, `FAILED`.
* `logs` (string) – Aggregated log text.
* `startedAt` (ISO-8601 timestamp)
* `completedAt` (ISO-8601 or null)
* `durationSec` (long or null)
* `allowFailure` (boolean) – From YAML `failures` flag.

---

## 8. DTO Reference

### 8.1 RunRequest

```json
{
  "pipelineName": "string",
  "pipelineYaml": "string",
  "branch": "string",
  "commit": "string",
  "projectRoot": "string"
}
```

### 8.2 RunResponse

```json
{
  "runId": 0,
  "status": "QUEUED"
}
```

### 8.3 RunStatusUpdate

```json
{
  "status": "RUNNING",
  "message": "string"
}
```

### 8.4 StageStatusUpdate

```json
{
  "stageName": "build",
  "status": "RUNNING",
  "message": "string"
}
```

### 8.5 JobStatusUpdate

```json
{
  "jobName": "build",
  "stage": "build",
  "status": "RUNNING",
  "logs": "string",
  "durationSec": 12,
  "allowFailure": false
}
```

### 8.6 RunStatusCliDto

```json
{
  "runId": 42,
  "pipeline": "build-and-test",
  "runNo": 3,
  "status": "RUNNING",
  "message": "string",
  "startedAt": "2025-12-01T11:20:15",
  "completedAt": null
}
```

### 8.7 ExecuteRequest (Worker)

```json
{
  "runId": 42,
  "projectRoot": "/absolute/path/to/project",
  "pipelineYaml": "string",
  "branch": "main",
  "commit": "abc123"
}
```

### 8.8 JobResult (Worker)

```json
{
  "success": true,
  "message": "string"
}
```

---

If you want, I can now:

* Add a **“Sequence of calls”** section that shows a full CLI → Server → Worker → Server flow, or
* Add docs for your **reporting endpoints** once you paste your `ReportController` code.
