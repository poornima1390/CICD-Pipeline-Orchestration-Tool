package com.example.cicdserver.service;

import com.example.cicdserver.dto.RunStatusCliDto;
import com.example.cicdserver.model.PipelineRun;
import com.example.cicdserver.repository.PipelineRunRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Service responsible for querying pipeline execution status information
 * for CLI clients and real-time monitoring systems.
 * 
 */
@Service
@RequiredArgsConstructor
public class PipelineQueryService {

    private final PipelineRunRepository runRepo;

    /**
     * Retrieves the current execution status of a specific pipeline run
     * and converts it to a client-optimized DTO format.
     * 
     * @param runId Unique identifier of the pipeline run to retrieve status for
     * @return RunStatusCliDto containing current execution state, metadata,
     *         and formatted timestamps for CLI consumption
     * @throws IllegalArgumentException if no pipeline run exists with the
     *         specified runId, ensuring clients receive meaningful error
     *         information for invalid status requests
     */
    public RunStatusCliDto getRunStatus(Long runId) {
        PipelineRun run = runRepo.findById(runId)
                .orElseThrow(() -> new IllegalArgumentException("Pipeline run not found: " + runId));

        return RunStatusCliDto.fromEntity(run);
    }
}