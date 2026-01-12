# Tech Stack Specification

## Project Overview
Custom CI/CD system with local execution capabilities, built as a Java command-line interface (CLI) application.

## 1. Programming Language
**Java 17**
- **Rationale:** Strong typing, excellent CLI tool support, rich ecosystem for parsing, Docker integration, and mature testing frameworks.
- **JDK Distribution:** Eclipse Temurin 17
- **Language Features:** Records, pattern matching, enhanced switch expressions for cleaner configuration data classes.

## 2. Build Tool
**Gradle 8.4+**
- **Rationale:** Flexible Groovy DSL, superior performance with incremental builds, rich plugin ecosystem, and better support for custom tasks needed for CLI development.
- **Build Configuration:** `build.gradle` with convention plugins
- **Wrapper:** Gradle Wrapper for consistent builds across environments

## 3. Plugins & Quality Tools

### Testing & Coverage
- **JUnit Jupiter 5.10.0** - Modern testing framework with parameterized tests
- **JaCoCo 0.8.10** - Code coverage reporting with 80% minimum requirement
- **AssertJ 3.24.2** - Fluent assertions for better test readability
- **Mockito 5.5.0** - Mocking framework for unit testing

### Documentation Generation
- **JavaDoc** - Standard API documentation generation
- **Custom Gradle Task** for generating user documentation and CLI help

### Static Analysis
- **Checkstyle 10.12.1** - Code style enforcement (Google Java Style)
- **SpotBugs 4.7.3** - Static bytecode analysis for bug patterns
- **Error Prone** - Compiler-integrated static analysis

### Linters/Formatters
- **Google Java Format** - Automatic code formatting
- **Checkstyle** - Code convention enforcement
- **Gradle Lint Plugin** - Build script linting

## 4. Key Libraries

### Core Dependencies 
```gradle
// YAML parsing 
implementation 'org.yaml:snakeyaml:2.2'

// CLI framework - annotation-based command definition
implementation 'info.picocli:picocli:4.7.5'
annotationProcessor 'info.picocli:picocli-codegen:4.7.5'

// Testing
testImplementation 'org.junit.jupiter:junit-jupiter:5.10.0'
testImplementation 'org.assertj:assertj-core:3.24.2'
testImplementation 'org.mockito:mockito-core:5.5.0'

// Git integration
implementation 'org.eclipse.jgit:org.eclipse.jgit:6.7.0.202309050840-r'

// Docker client
implementation 'com.github.docker-java:docker-java-core:3.3.4'
implementation 'com.github.docker-java:docker-java-transport-httpclient5:3.3.4'

// Database (SQLite for local development)
implementation 'org.xerial:sqlite-jdbc:3.42.0.0'

// Logging
implementation 'org.slf4j:slf4j-api:2.0.7'
implementation 'ch.qos.logback:logback-classic:1.4.11'

// JSON processing for reporting
implementation 'com.fasterxml.jackson.core:jackson-databind:2.15.2'
implementation 'com.fasterxml.jackson.dataformat:jackson-dataformat-yaml:2.15.2'

```
## 5. Frameworks
### Primary Framework
- Picocli - CLI framework for building sophisticated command-line applications

    - Features: Annotation-based commands, auto-completion, color output, subcommand support

    - Lightweight architecture without application servers

## 6. Software Dependencies
### External Software Requirements
- Git 2.25+ - Version control system integration

- Docker 20.10+ - Container runtime for job execution

- Java 17 - Runtime environment

### Database
- Primary: SQLite 3.42+

- Rationale: Zero configuration, single-file database, perfect for local development

- File-based storage: ~/.cicd/system.db

- Future Consideration: MySQL 8.0+ for multi-user server deployment

### Containerization
- Docker Engine for local job execution

- Docker Images: Various language and tool images (e.g., eclipse-temurin:17, gradle:jdk21, node:18)

## 7. Repository & Pipeline Configuration
- Repository Structure: Single Repository Approach 

- Pipeline Structure: 
    - PR Pipeline (.pipelines/pr.yaml)
    - Merge to Main Pipeline (.pipelines/main.yaml)
    - Release Pipeline (.pipelines/release.yaml)

## 8. Development Environment
### IDE Configuration
- VS Code with Java extensions

- Formatter: Google Java Format

- Build: Gradle with wrapper

### Quality Gates
- Test Coverage: Minimum 80% line coverage

- Static Analysis: Zero SpotBugs errors, Checkstyle compliance

- Build: Must pass all validation stages