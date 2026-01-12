package com.example.cicdserver.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data transfer object for job-level status updates sent from worker to server.
 * Carries real-time execution information for individual jobs within pipeline stages,
 * including status transitions, accumulated logs, and execution timing. Workers send
 * these updates periodically during job execution and upon job completion.
 * 
 * The stage field enables proper job grouping within the pipeline hierarchy and
 * ensures jobs are associated with the correct parent stage for reporting.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class JobStatusUpdate {
    /**
     * Unique identifier of the job within its stage
     */
    private String jobName;
    
    /**
     * Name of the stage containing this job for hierarchical grouping
     */
    private String stage;        
    
    /**
     * Current execution status (RUNNING, SUCCESS, FAILED)
     */
    private String status;
    
    /**
     * Incremental or complete console output from job execution
     */
    private String logs;
    
    /**
     * Optional execution duration in seconds for precise timing
     */
    private Long durationSec;

    /**
     * Decides whether the failure is allowed or not
     */
    private Boolean allowFailure;
}