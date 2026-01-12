package com.example.worker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the CI/CD Worker Spring Boot application.
 * This worker component is responsible for executing pipeline jobs in isolated
 * Docker environments, processing YAML pipeline definitions, and reporting
 * execution status back to the central CI/CD server.
 * 
 * The worker operates as a standalone service that receives execution requests
 * from the main server, parses pipeline configurations, validates job structures,
 * and runs each job in designated Docker containers while monitoring progress
 * and collecting output logs.
 * 
 * Key responsibilities include:
 * - Receiving and processing pipeline execution requests from the server
 * - Parsing and validating YAML pipeline definitions
 * - Executing jobs in Docker containers with proper isolation
 * - Managing job dependencies and stage progression
 * - Reporting real-time status updates and logs to the server
 * - Handling job timeouts and error conditions gracefully
 * 
 * The worker is designed to be horizontally scalable, allowing multiple
 * worker instances to process pipeline executions concurrently while
 * maintaining reliable communication with the central server through
 * HTTP callbacks with retry mechanisms.
 */
@SpringBootApplication
public class WorkerApplication {

    // Protected constructor: visible to CGLIB subclasses used in Spring tests
    protected WorkerApplication() { }
    
    /**
     * Main application entry point that initializes the Spring Boot worker service.
     * Launches the embedded web server and prepares the worker to accept pipeline
     * execution requests from the central CI/CD server. The application context
     * includes all necessary components for Docker management, YAML processing,
     * HTTP communication, and job execution orchestration.
     * 
     * @param args Command line arguments passed to the Spring Boot application,
     *             typically used for configuration overrides and runtime settings
     */
    public static void main(String[] args) {
        SpringApplication.run(WorkerApplication.class, args);
    }
}