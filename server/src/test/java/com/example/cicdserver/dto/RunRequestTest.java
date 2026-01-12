package com.example.cicdserver.dto;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for RunRequest DTO.
 * Ensures full coverage of constructors, getters, setters,
 * equals, hashCode, and toString for Lombok-generated methods.
 */
class RunRequestTest {

    @Test
    void testNoArgsConstructorAndSetters() {
        RunRequest req = new RunRequest();

        req.setPipelineName("build-pipe");
        req.setPipelineYaml("stages:\n  - build");
        req.setBranch("main");
        req.setCommit("abc123");
        req.setProjectRoot("/user/project");

        assertEquals("build-pipe", req.getPipelineName());
        assertEquals("stages:\n  - build", req.getPipelineYaml());
        assertEquals("main", req.getBranch());
        assertEquals("abc123", req.getCommit());
        assertEquals("/user/project", req.getProjectRoot());
    }

    @Test
    void testAllArgsConstructor() {
        RunRequest req = new RunRequest(
                "nightly",
                "pipeline:\n  name: nightly",
                "dev",
                "commit123",
                "/root/project"
        );

        assertEquals("nightly", req.getPipelineName());
        assertEquals("pipeline:\n  name: nightly", req.getPipelineYaml());
        assertEquals("dev", req.getBranch());
        assertEquals("commit123", req.getCommit());
        assertEquals("/root/project", req.getProjectRoot());
    }

    @Test
    void testNullFields() {
        RunRequest req = new RunRequest(null, null, null, null, null);

        assertNull(req.getPipelineName());
        assertNull(req.getPipelineYaml());
        assertNull(req.getBranch());
        assertNull(req.getCommit());
        assertNull(req.getProjectRoot());

        // Set values to null via setters again
        req.setPipelineName(null);
        req.setPipelineYaml(null);
        req.setBranch(null);
        req.setCommit(null);
        req.setProjectRoot(null);

        assertNull(req.getPipelineName());
        assertNull(req.getPipelineYaml());
        assertNull(req.getBranch());
        assertNull(req.getCommit());
        assertNull(req.getProjectRoot());
    }

    @Test
    void testEqualsAndHashCode() {
        RunRequest r1 = new RunRequest("a", "yaml", "main", "c1", "/p");
        RunRequest r2 = new RunRequest("a", "yaml", "main", "c1", "/p");

        assertEquals(r1, r2);
        assertEquals(r1.hashCode(), r2.hashCode());
    }

    @Test
    void testNotEquals() {
        RunRequest r1 = new RunRequest("pipe1", "yaml1", "main", "abc", "/x");
        RunRequest r2 = new RunRequest("pipe2", "yaml2", "dev", "xyz", "/y");

        assertNotEquals(r1, r2);
    }

    @Test
    void testToStringNotEmpty() {
        RunRequest req = new RunRequest("x", "y", "z", "c", "/root");
        String s = req.toString();

        assertNotNull(s);
        assertTrue(s.contains("x"));
        assertTrue(s.contains("y"));
        assertTrue(s.contains("/root"));
    }
}
