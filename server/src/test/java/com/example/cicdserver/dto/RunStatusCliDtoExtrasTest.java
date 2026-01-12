package com.example.cicdserver.dto;

import com.example.cicdserver.model.PipelineRun;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class RunStatusCliDtoExtrasTest {

    @Test
    void isTerminalReturnsFalseForNullStatus() {
        RunStatusCliDto dto = RunStatusCliDto.builder().status(null).build();
        assertFalse(dto.isTerminal());
    }

    @Test
    void fromEntityProducesEqualDtosForSameEntity() {
        LocalDateTime now = LocalDateTime.now();
        PipelineRun pr = PipelineRun.builder()
                .id(50L)
                .pipelineName("eq-p")
                .runNo(9)
                .status(PipelineRun.Status.FAILED)
                .message("bad")
                .startedAt(now)
                .completedAt(now)
                .build();

        RunStatusCliDto a = RunStatusCliDto.fromEntity(pr);
        RunStatusCliDto b = RunStatusCliDto.fromEntity(pr);

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
