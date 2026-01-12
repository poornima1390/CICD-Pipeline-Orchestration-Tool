package com.example.cicdserver.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class StageStatusUpdateExtrasTest {

    @Test
    void equalsAndHashCodeWorkForSameValues() {
        StageStatusUpdate a = new StageStatusUpdate("s1", "SUCCESS");
        StageStatusUpdate b = new StageStatusUpdate("s1", "SUCCESS");

        assertEquals(a, b);
        assertEquals(a.hashCode(), b.hashCode());
    }

    @Test
    void allowsNullFieldsAndStillOperable() {
        StageStatusUpdate s = new StageStatusUpdate();
        s.setStageName(null);
        s.setStatus(null);

        assertNull(s.getStageName());
        assertNull(s.getStatus());
        // still produces a string representation
        assertNotNull(s.toString());
    }
}
