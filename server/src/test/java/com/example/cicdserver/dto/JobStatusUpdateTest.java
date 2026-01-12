package com.example.cicdserver.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * Unit tests for JobStatusUpdate.
 * Ensures all fields, constructors, setters, getters,
 * equals/hashCode, and toString behave correctly.
 */
class JobStatusUpdateTest {

    @Test
    void testAllArgsConstructorAndAccessors() {
        JobStatusUpdate u = new JobStatusUpdate(
                "compile",
                "build",
                "RUNNING",
                "logs here",
                10L,
                Boolean.TRUE
        );

        assertEquals("compile", u.getJobName());
        assertEquals("build", u.getStage());
        assertEquals("RUNNING", u.getStatus());
        assertEquals("logs here", u.getLogs());
        assertEquals(10L, u.getDurationSec());
        assertEquals(Boolean.TRUE, u.getAllowFailure());
    }

    @Test
    void testNoArgsConstructorAndSetters() {
        JobStatusUpdate u = new JobStatusUpdate();

        u.setJobName("statics");
        u.setStage("test");
        u.setStatus("SUCCESS");
        u.setLogs("done");
        u.setDurationSec(5L);
        u.setAllowFailure(Boolean.FALSE);

        assertEquals("statics", u.getJobName());
        assertEquals("test", u.getStage());
        assertEquals("SUCCESS", u.getStatus());
        assertEquals("done", u.getLogs());
        assertEquals(5L, u.getDurationSec());
        assertEquals(Boolean.FALSE, u.getAllowFailure());
    }

    @Test
    void testEqualsAndHashCode() {
        JobStatusUpdate a = new JobStatusUpdate(
                "compile",
                "build",
                "RUNNING",
                "logs",
                1L,
                Boolean.FALSE
        );

        JobStatusUpdate b = new JobStatusUpdate(
                "compile",
                "build",
                "RUNNING",
                "logs",
                1L,
                Boolean.FALSE
        );

        JobStatusUpdate c = new JobStatusUpdate(
                "other",
                "stage",
                "FAILED",
                "xxx",
                99L,
                Boolean.TRUE
        );

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
        assertNotEquals(a, c);
    }

    @Test
    void testToStringContainsFields() {
        JobStatusUpdate u = new JobStatusUpdate(
                "compile",
                "build",
                "SUCCESS",
                "logdata",
                15L,
                Boolean.TRUE
        );

        String text = u.toString();

        // Just ensure toString reflects all fields (record-like behavior)
        assertEquals(true, text.contains("compile"));
        assertEquals(true, text.contains("build"));
        assertEquals(true, text.contains("SUCCESS"));
        assertEquals(true, text.contains("logdata"));
        assertEquals(true, text.contains("15"));
        assertEquals(true, text.contains("true"));
    }
}
