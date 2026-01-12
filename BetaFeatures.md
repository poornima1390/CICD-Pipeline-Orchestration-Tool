# Custom CI/CD System

## Overview
This document outlines all **features implemented** for the Beta release of the CI/CD Automation Tool.  
It includes detailed steps for **installation, configuration, usage**, and **verification** of the system, ensuring evaluators can reproduce results on a clean Linux setup.

---

## Core Components

| Component | Description |
|------------|-------------|
| **CLI Tool (`cicd-tool`)** | Command-line interface to validate, simulate, and execute pipelines. |
| **Server (`server`)** | Spring Boot–based backend managing pipeline orchestration and DB storage. |
| **Validator (`validator`)** | Common java library used by both cicd-tool and server |
| **Database (MySQL)** | Persists pipeline run metadata (status, time, branch, commit). |
| **Docker Executor** | Executes each job in isolated container environments. |

---

## Implemented Features

### 1. Pipeline Validation
**Command:**
```bash
# From te-cicd
cicd verify
cicd verify .pipelines/pipeline.yaml
```
Description:
Validates a YAML configuration file for schema correctness, supported fields, and dependency rules.
Detects invalid fields, missing stages, or undefined dependencies.

### 2. Dry Run

**Command:**
```bash
# From te-cicd
cicd dryrun
cicd dryrun .pipelines/pipeline.yaml
```

Description:
Checks the pipeline validity and Prints parsed stages, job order, and dependencies.

### 3. Run Pipeline

**Command:**
```bash
# From te-cicd
cicd run --name pipeline
cicd run --file .pipelines/pipeline.yaml
cicd run --file .pipelines/pipeline.yaml --branch main
cicd run --file .pipelines/pipeline.yaml --branch main --commit 1f1cbcf51c0cf711af301de91f87247bbdcd3de8
```

Description:
Executes the pipeline using the server backend. Each job runs inside a Docker container (gradle:jdk17 by default) with full isolation.

## Installation guide

### Dependencies

```bash
sudo apt update && sudo apt install -y openjdk-17-jdk docker.io mysql-server git
sudo usermod -aG docker $USER
newgrp docker
docker run --rm hello-world
docker volume create gradle-cache

```

### Repository setup
```bash
mkdir -p ~/work
cd ~/work
git clone https://github.com/CS7580-SEA-2025/te-cicd.git
cd te-cicd
```

### Database Setup
```bash
sudo mysql -u root -p

CREATE DATABASE cicd_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'cicd_user'@'localhost' IDENTIFIED BY 'password123';
GRANT ALL PRIVILEGES ON cicd_db.* TO 'cicd_user'@'localhost';
FLUSH PRIVILEGES;
```

### Set environment variables
Create server/app/.env and add the following
```bash
# Database Configuration
DB_URL=jdbc:mysql://localhost:3306/cicd_db?allowPublicKeyRetrieval=true&useSSL=false
DB_USERNAME=cicd_user
DB_PASSWORD=password123

# Workspace Directory (where builds and containers mount)
CICD_WORKSPACE_DIR=/opt/cicd/workspace
```
Create server/app/src/main/resources/application.properties and add the following:

```bash
spring.datasource.url=jdbc:mysql://localhost:3306/cicd_db?allowPublicKeyRetrieval=true&useSSL=false&serverTimezone=UTC
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQL8Dialect
spring.config.import=optional:file:.env[.properties]
```
### Validator setup

```bash
# From te-cicd
cd validator
./gradlew clean publish
```

### Server Setup

```bash
# From te-cicd
cd server
./gradlew build
./gradlew bootRun
```

### CLI Setup on a different terminal

```bash
# From te-cicd 
cd cicd-tool
./gradlew installDist
./gradlew clean build

# From cicd-tool to te-cicd
cd ..
alias cicd="java -jar ./cicd-tool/app/build/libs/app-1.0.0.jar"
cicd --help
```

### Docker Setup
```bash
# Shows running containers
docker ps

# verify docker works
docker run --rm hello-world
```
### Verify persistence in database

```bash
mysql -u cicd_user -p
# enter password: password123
USE cicd_db;
SELECT * FROM pipeline_run;
```


