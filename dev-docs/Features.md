# **CI/CD – Feature Documentation**

This document outlines the currently implemented features of the CI/CD CLI tool, including version commands, validation options, run workflows, reporting, and partially supported capabilities such as `allowFailure`. Each section also includes example usage and status notes.

---

# **1. Version Command**

### **Feature**

Displays the installed version of the CI/CD CLI tool.

### **Command**

```bash
cicd --version
```

### **Behavior**

* Returns the semantic version of the CLI (e.g., `1.0.0`).
* Useful for debugging, compatibility checks, and pipeline reproducibility.

---

# **2. Help Command**

### **Feature**

Lists all commands supported by the CLI along with descriptions and usage options.

### **Command**

```bash
cicd --help
```

### **Behavior**

* Shows a complete help menu.
* Includes all available subcommands such as `verify`, `dryrun`, `run`, `report`.

---

# **3. Verify Command**

### **Feature**

Validates pipeline YAML files using the Validator (Java library).

### **Supported Behaviors**

* Schema validation
* Type checking
* Structure validation
* Circular dependency detection
* Strict key validation
* Returns detailed error messages (line numbers supported, column numbers not implemented yet)
* Validates all pipelines in a given directory

### **Commands**

```bash
# Default directory and file (.pipelines/pipeline.yaml)
cicd verify  

# Single file
cicd verify .pipelines/pipeline.yaml

# Complete folder
cicd verify .pipelines/

# Test invalid pipelines
cicd verify test-pipelines/circular-dependency.yaml
cicd verify test-pipelines/extra-keys.yaml
cicd verify test-pipelines/incorrect-types.yaml
```

---

# **4. Dry Run Command**

### **Feature**

Prints the evaluated pipeline structure (expanded stages, jobs, input resolution).

### **Commands**

```bash
cicd dryrun
cicd dryrun .pipelines/pr.yaml
```

### **Behavior**

* Shows the evaluated form of the YAML pipeline.
* Useful for debugging before triggering an actual run.

---

# **5. Run Command**

### **Feature**

Triggers a CI/CD pipeline run on the server.

### **Supported Options**

* `--name <pipeline-name>`
* `--file <path>`
* `--branch <branch-name>`
* `--commit <commit-hash>`

### **Commands**

```bash
cicd run --name pipeline
cicd run --file .pipelines/pipeline.yaml

# Explicit branch
cicd run --file .pipelines/pipeline.yaml --branch main

# Branch variations
cicd run --file .pipelines/pr.yaml --branch sprint8-implementation

# Branch + commit
cicd run --file .pipelines/pipeline.yaml \
         --branch sprint5-implementation \
         --commit 1f1cbcf51c0cf711af301de91f87247bbdcd3de8
```

### **Behavior**

* CLI sends run request to server.
* Server validates pipeline with Validator.
* Server forwards jobs to Worker.
* Worker executes jobs inside Docker and returns status/logs.
* Server persists results and returns a run ID to CLI.

---

# **6. allowFailure (Partial Implementation)**

### **Feature Status:** *Partially Implemented*

* Validation for `allowFailure` key **works**.
* Server and Worker pipeline execution logic **not fully completed**.
* Due to time constraints and bugs, pipeline continues to treat failed jobs as fatal.

---

# **7. Report Command – Fully Implemented**

### **Feature**

Fetches pipeline run results from the server, including:

* Run-level summary
* Stage-level breakdown
* Job-level logs and statuses
* Filtering by run, stage, job

### **Commands**

```bash
# Entire pipeline history
cicd report --pipeline pr.yaml

# Specific run
cicd report --pipeline pipeline.yaml --run 1

# Specific stage
cicd report --pipeline pipeline.yaml --run 1 --stage build

# Specific job
cicd report --pipeline pipeline.yaml --run 1 --stage build --job compile
```

### **Behavior**

* CLI sends report request to server.
* Server queries MySQL:

  * `pipeline_runs`
  * `stage_runs`
  * `job_runs`
* Server returns structured result back to CLI.
* CLI prints readable output.

---

# **8. Not Implemented**

### Column number reporting in errors

Current validator errors show:

```
Error at line X: <message>
```

But **column number support** is not yet implemented.
This requires changes to the YAML parser integration and error propagation.

---

