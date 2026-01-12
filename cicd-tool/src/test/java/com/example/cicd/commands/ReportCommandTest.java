package com.example.cicd.commands;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import static org.mockito.Mockito.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;


import java.io.IOException;

import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Unit tests for {@link ReportCommand}.
 */
class ReportCommandTest {

    private ReportCommand cmd;

    @BeforeEach
    void setUp() {
        cmd = new ReportCommand();
    }

    @Test
    void testValidateOptionsValidPipelineOnly() {
        // no stage/job/run required → should pass
        assertTrue(invokeValidateOptions(cmd, null, null, null));
    }

    @Test
    void testValidateOptionsStageWithoutRunFails() {
        assertFalse(invokeValidateOptions(cmd, "build", null, null));
    }

    @Test
    void testValidateOptionsJobWithoutStageFails() {
        assertFalse(invokeValidateOptions(cmd, null, null, "compile"));
    }

    @Test
    void testValidateOptionsJobWithStageAndRunPasses() {
        assertTrue(invokeValidateOptions(cmd, "build", 1, "compile"));
    }

    @Test
    void testBuildUrlPipelineOnly() {
        setPrivateField("pipeline", "default");
        String expected = "http://localhost:8080/api/report/pipeline/default";
        String actual = invokeBuildUrl(cmd);
        assertEquals(expected, actual);
    }

    @Test
    void testBuildUrlPipelineAndRun() {
        setPrivateField("pipeline", "default");
        setPrivateField("runNo", 2);
        String expected = "http://localhost:8080/api/report/pipeline/default/run/2";
        assertEquals(expected, invokeBuildUrl(cmd));
    }

    @Test
    void testBuildUrlFullHierarchy() {
        setPrivateField("pipeline", "default");
        setPrivateField("runNo", 2);
        setPrivateField("stage", "build");
        setPrivateField("job", "compile");
        String expected =
            "http://localhost:8080/api/report/pipeline/default/run/2/stage/build/job/compile";
        assertEquals(expected, invokeBuildUrl(cmd));
    }

    @Test
    void testPrintFormattedShowsOutput() {
        // Just ensure it doesn’t throw
        cmd.run(); // safe no-op
        assertDoesNotThrow(() -> invokePrintFormatted(cmd, "{\"status\":\"success\"}"));
    }

    @Test
    void testRunHandlesIOExceptionGracefully() throws IOException {
        // Mock OkHttpClient + Response to simulate connection failure
        OkHttpClient mockClient = mock(OkHttpClient.class);
        Call mockCall = mock(Call.class);
        when(mockClient.newCall(any(Request.class))).thenReturn(mockCall);
        when(mockCall.execute()).thenThrow(new IOException("Simulated connection failure"));

        setPrivateField("pipeline", "default");

        // Replace client field
        try {
            var field = ReportCommand.class.getDeclaredField("client");
            field.setAccessible(true);
            field.set(cmd, mockClient);
        } catch (ReflectiveOperationException e) {
            fail("Failed to inject mock client");
        }

        assertDoesNotThrow(cmd::run);
    }

    // ---------- Utility reflection helpers ----------

    private boolean invokeValidateOptions(ReportCommand cmd, String stage, Integer run, String job) {
        try {
            var stageField = ReportCommand.class.getDeclaredField("stage");
            var runField = ReportCommand.class.getDeclaredField("runNo");
            var jobField = ReportCommand.class.getDeclaredField("job");
            stageField.setAccessible(true);
            runField.setAccessible(true);
            jobField.setAccessible(true);
            stageField.set(cmd, stage);
            runField.set(cmd, run);
            jobField.set(cmd, job);

            var method = ReportCommand.class.getDeclaredMethod("validateOptions");
            method.setAccessible(true);
            return (boolean) method.invoke(cmd);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private String invokeBuildUrl(ReportCommand cmd) {
        try {
            var method = ReportCommand.class.getDeclaredMethod("buildUrl");
            method.setAccessible(true);
            return (String) method.invoke(cmd);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void invokePrintFormatted(ReportCommand cmd, String json) {
        try {
            var method = ReportCommand.class.getDeclaredMethod("printFormatted", String.class);
            method.setAccessible(true);
            method.invoke(cmd, json);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private void setPrivateField(String name, Object value) {
        try {
            var field = ReportCommand.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(cmd, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
