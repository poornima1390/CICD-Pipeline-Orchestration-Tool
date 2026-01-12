package com.example.cicdserver.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data transfer object for pipeline execution initiation responses.
 * Returned to CLI clients immediately after submitting a run request,
 * providing the assigned run identifier and initial status for subsequent
 * status polling and result retrieval operations.
 * 
 * The runId serves as the primary reference for all future interactions
 * with this specific pipeline execution throughout its lifecycle.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class RunResponse {
    /**
     * Unique identifier assigned to the newly created pipeline run
     */
    private long runId;
    
    /**
     * Initial execution status (typically QUEUED immediately after creation)
     */
    private String status;
}