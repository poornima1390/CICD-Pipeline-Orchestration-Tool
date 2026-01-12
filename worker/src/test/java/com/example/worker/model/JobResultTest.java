package com.example.worker.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for JobResult model ensuring full coverage of all
 * constructors, factory methods, getters, setters, equals, hashCode
 * and toString methods.
 */
class JobResultTest {

    @Test
    void testAllArgsConstructorAndGetters() {
        JobResult result = new JobResult(true, "done");

        assertTrue(result.isSuccess());
        assertEquals("done", result.getMessage());
    }

    @Test
    void testSetters() {
        JobResult result = new JobResult(false, "initial");

        result.setSuccess(true);
        result.setMessage("updated");

        assertTrue(result.isSuccess());
        assertEquals("updated", result.getMessage());
    }

    @Test
    void testSuccessFactory() {
        JobResult result = JobResult.success("ok");

        assertTrue(result.isSuccess());
        assertEquals("ok", result.getMessage());
    }

    @Test
    void testFailedFactory() {
        JobResult result = JobResult.failed("err");

        assertFalse(result.isSuccess());
        assertEquals("err", result.getMessage());
    }

    @Test
    void testEqualsAndHashCode() {
        JobResult r1 = new JobResult(true, "x");
        JobResult r2 = new JobResult(true, "x");

        assertEquals(r1, r2);
        assertEquals(r1.hashCode(), r2.hashCode());
    }

    @Test
    void testToStringNotNull() {
        JobResult result = new JobResult(false, "msg");
        String str = result.toString();

        assertNotNull(str);
    }
}
