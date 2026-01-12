# CI/CD System — Installation & Setup Guide

This guide walks you through **installing everything** required to run your CI/CD platform:

* **Server** → runs inside **Kubernetes (Minikube)**
* **Worker** → runs **locally** in Docker or via `./gradlew bootrun`
* **CLI** → runs as a local Java JAR
* **Validator Library** → auto-resolved from Maven Central

This is meant for **users** who want to run pipelines using your system.

---

# 1. Prerequisites

Before you start, make sure the following tools are installed in your system.

## **Install Java 17**

```bash
brew install openjdk@17
```

Verify:

```bash
java -version
```

You should see **Java 17.x**.

---

## Install Docker

Download & install:

🔗 [https://www.docker.com/products/docker-desktop/](https://www.docker.com/products/docker-desktop/)

or 

```bash
brew install --cask docker
open -a Docker
```

After installation, verify:

```bash
docker --version
```

---

## Install Minikube (for Server deployment)

```bash
brew install minikube
```

Start Minikube:

```bash
minikube start
```

Enable ingress:

```bash
minikube addons enable ingress
```

---

## Install kubectl

```bash
brew install kubectl
```

Verify cluster:

```bash
kubectl get nodes
```

You should see one Minikube node.

---

## Install Gradle (optional — wrapper is included)

```bash
brew install gradle
```

Or rely on `./gradlew` (recommended).

---

# 2. Clone the repository

```bash
git clone https://github.com/CS7580-SEA-2025/te-cicd.git
```

---

# 3. Build All Modules

```bash
cd te-cicd
./gradlew clean build
```

---

# 4. Run Worker Locally

```bash
#From the root(te-cicd) run the following
cd worker
./gradlew bootRun
```

---

# 5. Deploy Server into Kubernetes (Minikube)

## Step 1 — Apply Kubernetes resources

```bash
#From the root(te-cicd) run the following
kubectl apply -f k8/
```

This will install:

* Namespace
* MySQL
* Server deployment
* Ingress

---
## Step 2 - Verify the pods are running

```bash
kubectl get pods -n cicd
```

---

## Step 3 — Access the server API

```bash
kubectl port-forward -n cicd svc/server 8080:80
```

Now server is available at:

```
http://localhost:8080/api/health
```
---



# 6. Install and Run the CLI (Local)

After building:

```bash
# From the root(te-cicd) run the following
alias cicd="java -jar cicd-tool/build/libs/cicd-tool-1.0.0.jar"
```

Verify:

```bash
cicd --help
cicd --version
```

---

# 7. Run a Pipeline

Place the pipeline inside .pipelines directory or use the ones already present in the directory.

Then run:

```bash
cicd run --name pipeline.yaml
```

Or

```bash
cicd run --file .pipelines/pipeline.yaml
```

CLI will return:

```json
{
  "runId": 1,
  "status": "QUEUED"
}
```

For a specific branch (if not main):

```bash
cicd run --file .pipelines/pipeline.yaml --branch sprint10-impl
```

For a specific commit (if not current commit):

```bash
cicd run --file .pipelines/pipeline.yaml --branch sprint10-impl --commit ABCD3455
```

---

# 8. Get Reports

Pipeline summary:

```bash
cicd report --pipeline pipeline
```

Specific run:

```bash
cicd report --pipeline pipeline --run 1
```

Stage:

```bash
cicd report --pipeline pipeline --run 1 --stage build
```

Job:

```bash
cicd report --pipeline pipeline --run 1 --stage build --job compile
```

---

