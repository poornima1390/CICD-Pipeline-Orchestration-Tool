package com.example.cicdserver.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertEquals;

class StageRunTest {

    @Test
    void builderAndGettersAndEnumBehavior() {
        LocalDateTime started = LocalDateTime.now().minusSeconds(10);
        LocalDateTime completed = LocalDateTime.now();

        StageRun sr = StageRun.builder()
                .pipeline("pipe1")
                .stageName("test")
                .status(StageRun.Status.SUCCESS)
                .startedAt(started)
                .completedAt(completed)
                .build();

        assertNotNull(sr);
        assertEquals("pipe1", sr.getPipeline());
        assertEquals("test", sr.getStageName());
        assertEquals(StageRun.Status.SUCCESS, sr.getStatus());
        assertEquals(started, sr.getStartedAt());
        assertEquals(completed, sr.getCompletedAt());

        // enum sanity
        assertEquals("RUNNING", StageRun.Status.RUNNING.name());
        assertEquals(StageRun.Status.valueOf("FAILED"), StageRun.Status.FAILED);
    }

    @Test
    void equalsAndHashCodeMatchWhenFieldsEqual() {
        StageRun a = StageRun.builder()
                .pipeline("p")
                .stageName("s")
                .status(StageRun.Status.RUNNING)
                .build();

        StageRun b = StageRun.builder()
                .pipeline("p")
                .stageName("s")
                .status(StageRun.Status.RUNNING)
                .build();

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }
}
