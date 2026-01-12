package com.example.cicdserver.dto;

import com.example.cicdserver.model.PipelineRun;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;


class RunStatusCliDtoTest {

    @Test
    void fromEntityMapsFieldsAndFormatsTimestampsAndIsTerminalBehavior() {
        LocalDateTime started = LocalDateTime.of(2023, 1, 2, 3, 4, 5);
        LocalDateTime completed = LocalDateTime.of(2023, 1, 2, 3, 10, 0);

        PipelineRun pr = PipelineRun.builder()
                .id(11L)
                .pipelineName("p")
                .runNo(7)
                .status(PipelineRun.Status.SUCCESS)
                .message("done")
                .startedAt(started)
                .completedAt(completed)
                .build();

        RunStatusCliDto dto = RunStatusCliDto.fromEntity(pr);

        assertNotNull(dto);
        assertEquals(11L, dto.getRunId());
        assertEquals("p", dto.getPipeline());
        assertEquals(7, dto.getRunNo());
        assertEquals("SUCCESS", dto.getStatus());
        assertEquals("done", dto.getMessage());
        assertEquals("2023-01-02T03:04:05", dto.getStartedAt());
        assertEquals("2023-01-02T03:10:00", dto.getCompletedAt());
        assertTrue(dto.isTerminal());

        // when completedAt is null, DTO should carry null and non-terminal for RUNNING
        PipelineRun running = PipelineRun.builder()
                .id(12L)
                .pipelineName("p2")
                .runNo(8)
                .status(PipelineRun.Status.RUNNING)
                .startedAt(started)
                .completedAt(null)
                .build();

        RunStatusCliDto dto2 = RunStatusCliDto.fromEntity(running);
        assertNull(dto2.getCompletedAt());
        assertEquals("RUNNING", dto2.getStatus());
        assertFalse(dto2.isTerminal());
    }

    @Test
    void terminalChecksCoverExpectedValues() {
        assertTrue(RunStatusCliDto.builder().status("SUCCESS").build().isTerminal());
        assertTrue(RunStatusCliDto.builder().status("FAILED").build().isTerminal());
        assertFalse(RunStatusCliDto.builder().status("RUNNING").build().isTerminal());
        assertFalse(RunStatusCliDto.builder().status("QUEUED").build().isTerminal());
    }

    @Test
    void builderAndGettersWorkAsExpected() {
        RunStatusCliDto dto = RunStatusCliDto.builder()
                .runId(10L)
                .pipeline("pipeline")
                .runNo(1)
                .status("RUNNING")
                .message("msg")
                .startedAt("2025-01-01T10:00:00")
                .completedAt(null)
                .build();

        assertEquals(10L, dto.getRunId());
        assertEquals("pipeline", dto.getPipeline());
        assertEquals(1, dto.getRunNo());
        assertEquals("RUNNING", dto.getStatus());
        assertEquals("msg", dto.getMessage());
        assertEquals("2025-01-01T10:00:00", dto.getStartedAt());
        assertNull(dto.getCompletedAt());
    }
}
