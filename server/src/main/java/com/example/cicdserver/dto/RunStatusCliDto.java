package com.example.cicdserver.dto;

import com.example.cicdserver.model.PipelineRun;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import lombok.Builder;
import lombok.Data;

/**
 * Data transfer object for providing lightweight pipeline execution status
 * information to CLI clients and monitoring systems.
 * 
 * This DTO is specifically optimized for frequent polling operations by
 * providing essential status information in a compact format with minimal
 * overhead. It includes core execution metadata, formatted timestamps,
 * and utility methods for client-side status evaluation.
 * 
 * The DTO supports efficient serialization/deserialization for network
 * transmission and includes convenience methods for terminal state detection
 * and timestamp formatting consistent with the reporting system.
 */
@Data
@Builder
public class RunStatusCliDto {

    /**
     * Unique database identifier of the pipeline run
     */
    private Long runId;
    
    /**
     * Name of the pipeline being executed
     */
    private String pipeline;
    
    /**
     * Sequential execution number within the pipeline
     */
    private Integer runNo;
    
    /**
     * Current execution status (QUEUED, RUNNING, SUCCESS, FAILED)
     */
    private String status;
    
    /**
     * Optional descriptive message about execution progress or outcome
     */
    private String message;
    
    /**
     * ISO-formatted timestamp when the pipeline execution started
     */
    private String startedAt;
    
    /**
     * ISO-formatted timestamp when the pipeline execution completed (null if ongoing)
     */
    private String completedAt;

    /**
     * Creates a RunStatusCliDto instance from a PipelineRun entity.
     * Transforms the database entity into a client-friendly DTO format
     * with properly formatted timestamps and status representations.
     * This factory method ensures consistent data transformation and
     * handles null values gracefully for incomplete executions.
     * 
     * @param r PipelineRun entity to convert to DTO format
     * @return RunStatusCliDto instance populated with entity data
     */
    public static RunStatusCliDto fromEntity(PipelineRun r) {
        return RunStatusCliDto.builder()
                .runId(r.getId())
                .pipeline(r.getPipelineName())
                .runNo(r.getRunNo())
                .status(r.getStatus().name())
                .message(r.getMessage())
                .startedAt(fmt(r.getStartedAt()))
                .completedAt(fmt(r.getCompletedAt()))
                .build();
    }

    /**
     * Formats a LocalDateTime object into ISO-standard string representation.
     * Provides consistent timestamp formatting across the application and
     * handles null values by returning null instead of throwing exceptions.
     * This ensures the DTO can represent both ongoing and completed executions.
     * 
     * @param t LocalDateTime object to format, may be null
     * @return ISO-formatted date string or null if input is null
     */
    private static String fmt(LocalDateTime t) {
        return t == null ? null : t.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME);
    }

    /**
     * Determines if the pipeline execution has reached a terminal state.
     * Terminal states indicate that the pipeline execution has completed
     * and no further status changes are expected. This method enables
     * clients to efficiently decide when to stop polling for status updates.
     * 
     * @return true if the status is SUCCESS or FAILED, false for
     *         QUEUED or RUNNING states where execution is still ongoing
     */
    public boolean isTerminal() {
        return "SUCCESS".equals(status) || "FAILED".equals(status);
    }
}