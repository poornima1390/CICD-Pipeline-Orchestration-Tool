package com.example.cicdserver.dto;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class RunStatusUpdateTest {

    @Test
    void shouldCreateRunStatusUpdate() {
        RunStatusUpdate update = new RunStatusUpdate("SUCCESS", "done");

        assertEquals("SUCCESS", update.status());
        assertEquals("done", update.message());
    }
}
