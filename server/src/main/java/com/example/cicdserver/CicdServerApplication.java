package com.example.cicdserver;

import io.github.cdimascio.dotenv.Dotenv;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Main entry point for the CI/CD Server Spring Boot application.
 * Orchestrates the complete pipeline execution platform that coordinates between
 * CLI clients, worker nodes, and persistent storage. The server handles pipeline
 * run creation, worker dispatch, status tracking, and comprehensive reporting
 * through a REST API interface.
 * 
 * Key System Responsibilities:
 * - REST API endpoints for pipeline execution and status reporting
 * - MySQL database persistence for pipeline runs, stages, and jobs
 * - Worker node coordination and execution dispatch
 * - Real-time status updates and progress tracking
 * - Hierarchical reporting from pipeline to job level
 * 
 * @see com.example.cicdserver.controller.PipelineController
 * @see com.example.cicdserver.controller.ReportController  
 * @see com.example.cicdserver.service.PipelineService
 */
@SpringBootApplication
public class CicdServerApplication {

    // Protected constructor: visible to CGLIB subclasses but not public (satisfies Checkstyle)
    protected CicdServerApplication() { }
    
    /**
     * Main application entry point that initializes the Spring Boot application
     * with environment-aware configuration loading. Supports dual configuration
     * strategies:
     * 
     * Local Development: 
     * - Loads variables from .env file in project root
     * - Automatically sets system properties for Spring Boot detection
     * - Provides developer-friendly configuration without deployment overhead
     * 
     * Containerized Deployment (Docker/Kubernetes):
     * - Gracefully ignores missing .env files
     * - Relies on environment variables, ConfigMaps, or Secrets
     * - Maintains twelve-factor app compliance for cloud environments
     * 
     * The environment loading strategy ensures seamless transition between
     * development and production environments without code changes or
     * configuration conflicts.
     * 
     * @param args Command line arguments passed to the Spring Boot application
     */
    public static void main(String[] args) {
        // Load .env only if present — ignore if missing (Docker/K8s)
        Dotenv dotenv = Dotenv.configure()
                .ignoreIfMissing()     // Silent fallback for container environments
                .ignoreIfMalformed()   // Robust handling of malformed configuration
                .load();

        // Apply .env variables only when running locally
        dotenv.entries().forEach(entry ->
            System.setProperty(entry.getKey(), entry.getValue())
        );

        SpringApplication.run(CicdServerApplication.class, args);
    }
}