package com.example.worker.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * Unit tests for ExecuteRequest model ensuring full coverage of
 * constructors, getters, setters, equals, hashCode, and toString.
 */
class ExecuteRequestTest {

    @Test
    void testAllArgsConstructorAndGetters() {
        ExecuteRequest req = new ExecuteRequest(
                10L,
                "/root/project",
                "pipeline: yaml",
                "main",
                "abc123"
        );

        assertEquals(10L, req.getRunId());
        assertEquals("/root/project", req.getProjectRoot());
        assertEquals("pipeline: yaml", req.getPipelineYaml());
        assertEquals("main", req.getBranch());
        assertEquals("abc123", req.getCommit());
    }

    @Test
    void testNoArgsConstructorAndSetters() {
        ExecuteRequest req = new ExecuteRequest();

        req.setRunId(5L);
        req.setProjectRoot("/path");
        req.setPipelineYaml("yaml");
        req.setBranch("dev");
        req.setCommit("abcd");

        assertEquals(5L, req.getRunId());
        assertEquals("/path", req.getProjectRoot());
        assertEquals("yaml", req.getPipelineYaml());
        assertEquals("dev", req.getBranch());
        assertEquals("abcd", req.getCommit());
    }

    @Test
    void testEqualsAndHashCode() {
        ExecuteRequest r1 = new ExecuteRequest(1L, "/a", "y", "b", "c");
        ExecuteRequest r2 = new ExecuteRequest(1L, "/a", "y", "b", "c");

        // Lombok @Data generates proper equals/hashCode
        assertEquals(r1, r2);
        assertEquals(r1.hashCode(), r2.hashCode());
    }

    @Test
    void testToStringNotNull() {
        ExecuteRequest req = new ExecuteRequest(
                99L,
                "/test",
                "yaml-content",
                "branch",
                "hash"
        );

        String text = req.toString();
        assertNotNull(text);
        // not asserting contents — only that toString is generated
    }
}
