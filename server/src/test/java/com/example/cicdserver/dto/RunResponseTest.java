package com.example.cicdserver.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;


class RunResponseTest {

    @Test
    void constructorAndGettersSetValues() {
        RunResponse r = new RunResponse(123L, "QUEUED");
        assertEquals(123L, r.getRunId());
        assertEquals("QUEUED", r.getStatus());
    }

    @Test
    void noArgsAndSettersWork() {
        RunResponse r = new RunResponse();
        r.setRunId(7L);
        r.setStatus("RUNNING");

        assertEquals(7L, r.getRunId());
        assertEquals("RUNNING", r.getStatus());
    }
}
