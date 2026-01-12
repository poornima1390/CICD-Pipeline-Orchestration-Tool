package com.example.cicdserver.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import com.example.cicdserver.dto.RunStatusCliDto;
import com.example.cicdserver.model.PipelineRun;
import com.example.cicdserver.repository.PipelineRunRepository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

/**
 * Unit tests for {@link PipelineQueryService}.
 * Ensures correct behavior for status retrieval
 * and proper handling of missing pipeline runs.
 */
class PipelineQueryServiceTest {

    private PipelineRunRepository runRepo;
    private PipelineQueryService service;

    @BeforeEach
    void setup() {
        runRepo = Mockito.mock(PipelineRunRepository.class);
        service = new PipelineQueryService(runRepo);
    }

    @Test
    void testGetRunStatusSuccess() {
        PipelineRun run = new PipelineRun();
        run.setId(5L);
        run.setPipelineName("pipeline");
        run.setRunNo(3);
        run.setStatus(PipelineRun.Status.RUNNING);
        run.setBranch("dev");
        run.setCommit("abcd1234");
        run.setStartedAt(LocalDateTime.now());
        run.setCompletedAt(null);

        when(runRepo.findById(5L)).thenReturn(Optional.of(run));

        RunStatusCliDto dto = service.getRunStatus(5L);

        assertEquals("pipeline", dto.getPipeline());
        assertEquals(3, dto.getRunNo());
        assertEquals("RUNNING", dto.getStatus());

    }

    @Test
    void testGetRunStatusNotFound() {
        when(runRepo.findById(10L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () ->
                service.getRunStatus(10L));
    }
}
