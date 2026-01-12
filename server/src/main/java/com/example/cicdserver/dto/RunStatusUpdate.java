package com.example.cicdserver.dto;

import lombok.Builder;

/**
 * Data transfer object for pipeline-level status updates from worker to server.
 * Carries high-level execution progress information as the pipeline transitions
 * through different execution states. Includes optional descriptive messages
 * for providing context about status changes, particularly for failure scenarios.
 * 
 * @param status Current pipeline execution state (RUNNING, SUCCESS, FAILED)
 * @param message Optional descriptive text providing context for status changes
 */
@Builder
public record RunStatusUpdate(
        String status,
        String message
) {
        
}