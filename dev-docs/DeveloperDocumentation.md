
# **CI/CD Orchestration System — Developer Documentation**

*(Designed for internal developers, maintainers, and contributors)*

---

# **1. System Design**

## **1.1 High-Level Overview**

This CI/CD system consists of four primary components:

* **CLI** — User-facing command-line tool to validate, dry-run, trigger pipelines, and fetch reports.
* **Validator (Java Library)** — Published to Maven Central; used by both CLI and Server for YAML validation and schema enforcement.
* **Server (Spring Boot)** — Central orchestrator that receives run requests, validates pipelines, coordinates with the worker, and stores results.
* **Worker (Spring Boot)** — Executes stages and jobs inside Docker containers and reports results back to the server.
* **MySQL Database** — Stores pipeline run metadata, stage results, job results, logs, and historical records.

---

## **1.2 Components and Responsibilities**

### **1.2.1 CLI (Local Client)**

* Invokes the **validator** for:

  * `verify`
  * `dryrun`
* Communicates with the **Server** for:

  * `run` → triggers pipeline execution
  * `report` → fetches execution reports
* User runs CLI locally on their laptop.

```bash
# To build the CLI
cd cicd-tool
./gradlew clean build

# Tests, test report and coverage
./gradlew test jacocoTestReport

# Checkstyle
./gradlew checkstyleMain checkstyleTest

# Spotbugs
./gradlew spotbugsMain spotbugsTest

# Javadoc
./gradlew javadoc

# The reports are generated under build/reports
```

---

### **1.2.2 Validator (Java Library — Maven Central)**

* Written in Java.
* Validates pipeline YAML:

  * Syntax validation
  * Schema validation
  * Field validations
  * Stage + job structure validations
* Used internally by:

  * CLI (local validation)
  * Server (final validation before execution)

```bash
# To build the Validator
cd validator
./gradlew clean build

# Tests, test report and coverage
./gradlew test jacocoTestReport

# Checkstyle
./gradlew checkstyleMain checkstyleTest

# Spotbugs
./gradlew spotbugsMain spotbugsTest

# Javadoc
./gradlew javadoc

# The reports are generated under build/reports

```
---

### **1.2.3 Server (Spring Boot)**

* Provides REST APIs for:

  * Triggering pipelines
  * Fetching reports
  * Receiving worker callbacks
* Validates pipeline definitions using the Validator.
* Assigns work to Worker using REST APIs.
* Persists results to MySQL:

  * pipeline_runs
  * stage_runs
  * job_runs

Runs in **Kubernetes**.

```bash
# To build the Server
cd server
./gradlew clean build

# Tests, test report and coverage
./gradlew test jacocoTestReport

# Checkstyle
./gradlew checkstyleMain checkstyleTest

# Spotbugs
./gradlew spotbugsMain spotbugsTest

# Javadoc
./gradlew javadoc

# The reports are generated under build/reports

```
---

### **1.2.4 Worker (Spring Boot)**

* Runs locally on a machine with Docker access.
* Executes pipelines:

  * Creates Docker containers for each job.
  * Runs commands inside containers.
  * Captures logs.
  * Tracks duration, status, failures.
* Sends execution results back to **Server**.

```bash
# To build the Worker
cd worker
./gradlew clean build

# Tests, test report and coverage
./gradlew test jacocoTestReport

# Checkstyle
./gradlew checkstyleMain checkstyleTest

# Spotbugs
./gradlew spotbugsMain spotbugsTest

# Javadoc
./gradlew javadoc

# The reports are generated under build/reports

```

---

### **1.2.5 MySQL Datastore**

Stores complete CI/CD run history.

Tables:

* `pipeline_runs`
* `stage_runs`
* `job_runs`

Structured to allow hierarchical reporting:

pipeline → stages → jobs.

---

## **1.3 Communication Between Components**

### **1.3.1 CLI ↔ Validator**

Used for:

* `verify`
* `dryrun`

Mechanism:

* Validator jar is embedded as a dependency of CLI.
* Calls are **local in-process Java calls**.

---

### **1.3.2 CLI ↔ Server**

REST APIs:

* Trigger a pipeline run
* Fetch run reports

Example flow:
`cicd run …` → CLI → HTTP POST `/runs` → Server

---

### **1.3.3 Server ↔ Validator**

Server invokes validator library internally before pipeline execution.

---

### **1.3.4 Server ↔ Worker**

REST calls:

1. Server → Worker (`POST /execute`)
2. Worker → Server (`POST /callback/run`, `/callback/stage`, `/callback/job`)

Worker sends:

* job status
* logs
* duration
* allow_failure flag

---

### **1.3.5 Worker ↔ Docker**

Local Docker socket:
`/var/run/docker.sock`

Worker directly invokes:

* image pull
* container create
* container start/stop
* log capture

---

### **1.3.6 Server ↔ MySQL**

Standard JDBC connections.

---

## **1.4 Deployment Topology**

### **Local Developer Setup**

| Component | Location                           |
| --------- | ---------------------------------- |
| CLI       | Developer machine                  |
| Validator | Maven Central dependency           |
| Worker    | Developer machine                  |
| Server    | Could be remote or local container |
| MySQL     | Local Docker or remote Kubernetes  |

---

### **Production Deployment (as per your confirmation)**

| Component | Deployment                                            |
| --------- | ----------------------------------------------------- |
| CLI       | Local on user laptops                                 |
| Validator | Maven Central                                         |
| Server    | Kubernetes cluster                                    |
| Worker    | Runs locally on dedicated machine, using local Docker |
| MySQL     | Kubernetes MySQL deployment                           |

---

## **1.5 **HLD Diagram**

 *![Another local image](design/HLD.png)*

---

## **1.6 Sequence Diagram**

*![Another local image](design/SequenceDiagram.png)*
(From CLI → Server → Worker → Server → DB → CLI)


---

# **2. CLI Reference**

## **2.1 Top-Level Commands**

```
cicd --version
cicd --help
```

---

## **2.2 Validation Commands**

### **2.2.1 `cicd verify`**

Validates pipeline files using the Validator.

#### Usage

```
cicd verify
cicd verify <folder>
cicd verify <file-path>
```

#### Parameters

| Parameter     | Required | Default       | Description                         |
| ------------- | -------- | ------------- | ----------------------------------- |
| `<folder>`    | optional | `.pipelines/` | Directory containing pipeline YAMLs |
| `<file-path>` | optional | `.pipelines/` | Path to single pipeline file        |

---

### **2.2.2 `cicd dryrun`**

Performs static analysis + stage/job expansion without executing.

#### Usage

```
cicd dryrun
cicd dryrun <folder>
cicd dryrun <file-path>
```

#### Parameters same as `verify`.

---

## **2.3 Run Command**

### **2.3.1 `cicd run`**

#### Usage

```
cicd run --name <pipeline-name>
cicd run --file <file-path>
cicd run --file <file-path> --branch <branch>
cicd run --file <file-path> --branch <branch> --commit <hash>
```

#### Options

| Option     | Required           | Default        | Description                         |
| ---------- | ------------------ | -------------- | ----------------------------------- |
| `--name`   | YES (if no --file) | —              | Name of pre-registered pipeline     |
| `--file`   | YES (if no --name) | —              | Path to pipeline YAML               |
| `--branch` | optional           | `main`         | Git branch associated with this run |
| `--commit` | optional           | current commit | Commit SHA for traceability         |

Conflict rule:
**Must supply either `--name` or `--file`. Never both.**

---

## **2.4 Report Command**

### **Usage**

```
cicd report --pipeline <pipeline-name>
cicd report --pipeline <pipeline-name> --run <runNo>
cicd report --pipeline <pipeline-name> --run <runNo> --stage <stageNo>
cicd report --pipeline <pipeline-name> --run <runNo> --stage <stageNo> --job <jobNo>
```

### Options

| Option       | Required | Default    | Description     |
| ------------ | -------- | ---------- | --------------- |
| `--pipeline` | YES      | —          | Pipeline name   |
| `--run`      | optional | latest run | Run number      |
| `--stage`    | optional | all stages | Filter by stage |
| `--job`      | optional | all jobs   | Filter by job   |

---

# **3. Data Store (MySQL)**

## **3.1 Tables**

Based on your confirmation:

1. `pipeline_runs`
2. `stage_runs`
3. `job_runs`

---

## **3.2 Schema Definitions**

### **3.2.1 `pipeline_runs`**

```sql
CREATE TABLE pipeline_runs (
    id             CHAR(36) PRIMARY KEY,     -- UUID
    pipeline_id    CHAR(36),
    branch         VARCHAR(255),
    commit         VARCHAR(255),
    message        TEXT,
    status         VARCHAR(50),
    started_at     TIMESTAMP,
    completed_at   TIMESTAMP,
    pipeline_name  VARCHAR(255),
    repo_url       VARCHAR(1024),
    run_no         INT,
    pipeline_file  VARCHAR(1024),
    pipeline_yaml  TEXT
);
```

---

### **3.2.2 `stage_runs`**

```sql
CREATE TABLE stage_runs (
    id               CHAR(36) PRIMARY KEY,
    pipeline_run_id  CHAR(36),
    stage_name       VARCHAR(255),
    status           VARCHAR(50),
    started_at       TIMESTAMP,
    completed_at     TIMESTAMP,
    pipeline         VARCHAR(255)
);
```

---

### **3.2.3 `job_runs`**

```sql
CREATE TABLE job_runs (
    id             CHAR(36) PRIMARY KEY,
    stage_run_id   CHAR(36),
    pipeline_id    CHAR(36),
    stage          VARCHAR(255),
    job_name       VARCHAR(255),
    status         VARCHAR(50),
    logs           TEXT,
    started_at     TIMESTAMP,
    completed_at   TIMESTAMP,
    duration_sec   INT,
    pipeline       VARCHAR(255),
    allow_failure  BOOLEAN
);
```

---

# **3.3 Keys (Primary / Foreign)**


### **Primary Keys**

* `pipeline_runs.id`
* `stage_runs.id`
* `job_runs.id`

---

### **Foreign Keys**

```sql
ALTER TABLE stage_runs
ADD CONSTRAINT fk_stage_runs_pipeline
FOREIGN KEY (pipeline_run_id)
REFERENCES pipeline_runs(id);
```

```sql
ALTER TABLE job_runs
ADD CONSTRAINT fk_job_runs_stage
FOREIGN KEY (stage_run_id)
REFERENCES stage_runs(id);
```

---
