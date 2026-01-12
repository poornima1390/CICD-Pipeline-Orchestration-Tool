package com.example.worker.controller;

import com.example.worker.model.ExecuteRequest;
import com.example.worker.model.JobResult;
import com.example.worker.service.ExecutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.http.ResponseEntity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for ExecuteController ensuring full coverage and
 * passing checkstyle + spotbugs rules.
 */
class ExecuteControllerTest {

    private ExecutionService executionService;
    private ExecuteController controller;

    @BeforeEach
    void setUp() {
        executionService = mock(ExecutionService.class);
        controller = new ExecuteController(executionService);
    }

    @Test
    void executePipelineShouldCallServiceAndReturnResponse() {

        ExecuteRequest request = new ExecuteRequest(
                42L,
                "/project/root",
                "pipeline: yaml",
                "main",
                "abc123"
        );

        JobResult serviceResult = new JobResult(true, "Completed successfully");


        when(executionService.executePipeline(request)).thenReturn(serviceResult);

        ResponseEntity<JobResult> response = controller.executePipeline(request);

        assertNotNull(response, "Response must not be null");
        assertEquals(200, response.getStatusCodeValue(), "Expected HTTP 200");

        JobResult body = response.getBody();
        assertNotNull(body, "Response body must not be null");
        
        assertEquals("Completed successfully", body.getMessage());
        assertEquals(true, body.isSuccess());

        ArgumentCaptor<ExecuteRequest> captor = ArgumentCaptor.forClass(ExecuteRequest.class);
        verify(executionService).executePipeline(captor.capture());

        ExecuteRequest captured = captor.getValue();
        
        assertEquals("/project/root", captured.getProjectRoot());
        assertEquals("pipeline: yaml", captured.getPipelineYaml());
        assertEquals("main", captured.getBranch());
        assertEquals("abc123", captured.getCommit());
    }

    @Test
    void executePipelineShouldPropagateServiceFailure() {

        ExecuteRequest request = new ExecuteRequest(
                100L,
                "/root",
                "yaml",
                "dev",
                "deadbeef"
        );

        JobResult failure = new JobResult(false, "Execution failed");


        when(executionService.executePipeline(request)).thenReturn(failure);

        ResponseEntity<JobResult> response = controller.executePipeline(request);

        assertNotNull(response);
        assertEquals(200, response.getStatusCodeValue());

        JobResult result = response.getBody();
        assertNotNull(result);
        assertEquals(false, result.isSuccess());
        assertEquals("Execution failed", result.getMessage());
    }
}
