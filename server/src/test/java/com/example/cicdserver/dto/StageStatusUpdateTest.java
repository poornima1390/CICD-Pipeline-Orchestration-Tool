package com.example.cicdserver.dto;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;



class StageStatusUpdateTest {

    @Test
    void constructorAndGettersSetValues() {
        StageStatusUpdate s = new StageStatusUpdate("build", "RUNNING");
        assertEquals("build", s.getStageName());
        assertEquals("RUNNING", s.getStatus());
    }

    @Test
    void noArgsAndSettersWork() {
        StageStatusUpdate s = new StageStatusUpdate();
        s.setStageName("test");
        s.setStatus("SUCCESS");

        assertEquals("test", s.getStageName());
        assertEquals("SUCCESS", s.getStatus());
    }
}
