package com.example.cicdserver.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RunResponseExtrasTest {

    @Test
    void equalsAndHashCodeWork() {
        RunResponse a = new RunResponse(1L, "QUEUED");
        RunResponse b = new RunResponse(1L, "QUEUED");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void toStringContainsFields() {
        RunResponse r = new RunResponse(2L, "RUNNING");
        String s = r.toString();
        assertTrue(s.contains("2"));
        assertTrue(s.contains("RUNNING"));
    }
}
