package com.example.cicdserver.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data transfer object for stage-level status updates from worker to server.
 * Tracks the execution progress of logical stage groupings within pipeline runs,
 * enabling stage-level status aggregation and progression tracking independent
 * of individual job statuses within each stage.
 * 
 * Workers send these updates as stages begin execution and when they complete,
 * providing the intermediate hierarchy level between pipeline and job status tracking.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class StageStatusUpdate {
    /**
     * Unique identifier of the stage within the pipeline
     */
    private String stageName; 
    
    /**
     * Current execution status (RUNNING, SUCCESS, FAILED)
     */
    private String status; 
}