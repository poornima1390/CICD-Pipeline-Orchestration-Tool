# **CI/CD Orchestration System – README**

A lightweight, extensible **CI/CD orchestration platform** built from scratch for running declarative pipelines, executing jobs inside Docker, and providing a fully functional CLI–Server–Worker architecture.
This system includes:

* A **Command Line Interface (CLI)**
* A **Spring Boot Server** that orchestrates pipelines
* A **Spring Boot Worker** that executes jobs in Docker
* A **Validator library** (published to Maven Central)
* A **MySQL-backed datastore**
* Full Kubernetes deployment support

This repository contains everything needed to run, extend, and understand the system.

---

# **Overview**

This CI/CD system allows users to define YAML pipelines, validate them, dry-run them, execute them on a distributed worker, and view detailed reports.
It implements core features found in industry-standard tools (GitHub Actions, Jenkins, Tekton), but in a simplified, educational, and highly customizable form.

**Core components:**

| Component     | Description                                                     |
| ------------- | --------------------------------------------------------------- |
| **CLI**       | User-facing command-line tool for interacting with the platform |
| **Validator** | Java-based validation library with strict schema rules          |
| **Server**    | Orchestrates pipeline runs, persists metadata to MySQL          |
| **Worker**    | Executes jobs in Docker and returns results                     |
| **MySQL**     | Stores runs, stages, jobs, logs, and metadata                   |

---

# 🔧 **Key Features**

* `cicd --version` → Display CLI version
* `cicd --help` → View all commands
* `cicd verify` → Validate pipeline YAML
* `cicd dryrun` → Preview evaluated pipeline
* `cicd run` → Trigger pipeline execution
* `cicd report` → View pipeline results
* Strict schema validation via Validator
* Distributed job execution via Worker
* MySQL-backed persistence layer
* Full Kubernetes deployment stack
* Extensible architecture with clear API boundaries

---

# **Documentation**

All documentation is purposefully separated into modular, easy-to-navigate files.

### **1. Features**

A complete list of all implemented features, partial implementations, and known gaps.

👉 [`Features.md`](./dev-docs/Features.md)

---

### **2. Usage Documentation**

Covers CLI usage, examples, commands, flags, and sample outputs.

👉 [`UsageDocumentation.md`](./dev-docs/UsageDocumentation.md)

---

### **3. Developer Documentation**

Deep-dive into system internals:

* Architecture
* Components
* Communication flows
* Topology
* Dev workflows
* Build instructions

👉 [`DeveloperDocumentation.md`](./dev-docs/DeveloperDocumentation.md)

---

### **4. API Documentation**

Describes all Server and Worker REST endpoints, request/response formats, status codes, and expected behaviors.

👉 [`APIdoc.md`](./dev-docs/APIdoc.md)

---

### **5. High Level Design (HLD)**

Contains the overall system architecture diagram, component boundaries, and core abstractions.

👉 [`HighLevelDesign.md`](./dev-docs/design/HighLevelDesign.md)

---

### 📄 **6. Sequence Diagram**

Documents the end-to-end pipeline execution flow:

* CLI → Server → Validator → Worker → Server → DB → CLI

👉 [`SequenceDiagram.md`](./dev-docs/design/SequenceDiagram.md)

---

