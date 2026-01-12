package com.example.worker.service;

import com.example.validator.PipelineValidator;
import com.example.worker.model.ExecuteRequest;
import com.example.worker.model.JobResult;
import com.example.worker.util.DockerRunner;
import java.lang.reflect.Field;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;
import org.mockito.Mockito;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Unit tests for {@link ExecutionService}.
 *
 * These tests:
 *  - mock PipelineValidator (constructed inside the service)
 *  - mock DockerRunner.run(...) (static)
 *  - use MockWebServer so no real HTTP calls are made
 *  - drive all behaviour through executePipeline()
 */
class ExecutionServiceTest {

    private ExecutionService executionService;
    private MockWebServer mockWebServer;

    @BeforeEach
    void setUp() throws Exception {
        executionService = new ExecutionService();
        mockWebServer = new MockWebServer();
        mockWebServer.start();

        // Set serverUrl field via reflection so safeCall() hits MockWebServer
        setField(executionService, "serverUrl",
                mockWebServer.url("/").toString().replaceAll("/$", ""));
    }

    @AfterEach
    void tearDown() throws Exception {
        mockWebServer.shutdown();
    }

    /**
     * Helper to set private field via reflection.
     * Kept private so SpotBugs does not flag REFLF for a public API.
     */
    private void setField(Object target, String name, Object value) throws Exception {
        Field f = target.getClass().getDeclaredField(name);
        f.setAccessible(true);
        f.set(target, value);
    }

    @Test
    void executePipelineShouldSucceedForValidYamlListOfMaps() throws Exception {
        // YAML using list-of-maps job format
        String yaml = ""
                + "pipeline: demo\n"
                + "stages:\n"
                + "  - build\n"
                + "compile:\n"
                + "  - stage: build\n"
                + "  - image: gradle:jdk17\n"
                + "  - working_dir: cicd-tool\n"
                + "  - script:\n"
                + "      - ./gradlew build\n";

        // 4 notifications:
        //  - run RUNNING
        //  - stage RUNNING
        //  - job RUNNING
        //  - job SUCCESS
        for (int i = 0; i < 4; i++) {
            mockWebServer.enqueue(new MockResponse().setResponseCode(200));
        }

        ExecuteRequest req = new ExecuteRequest(1L, "/tmp/project", yaml, "main", "abc123");

        try (MockedConstruction<PipelineValidator> validatorMock =
                     Mockito.mockConstruction(PipelineValidator.class,
                             (mock, context) -> Mockito.when(
                                     mock.validateYamlContent(Mockito.anyString())
                             ).thenReturn(true));
             MockedStatic<DockerRunner> dockerMock = Mockito.mockStatic(DockerRunner.class)) {

            dockerMock.when(() ->
                    DockerRunner.run(Mockito.anyString(),
                            Mockito.anyString(),
                            Mockito.anyString(),
                            Mockito.anyString()))
                    .thenReturn(true);

            JobResult result = executionService.executePipeline(req);

            assertTrue(result.isSuccess());
            assertEquals("Pipeline finished; only allowed failures (if any) failed",
                    result.getMessage());
        }
    }

    @Test
    void executePipelineShouldFailWhenValidatorRejectsYaml() throws Exception {
        // Any YAML; validator will reject
        String yaml = "pipeline: demo\n";

        // 2 notifications:
        //  - run RUNNING
        //  - run FAILED (from validateAndParseYaml)
        for (int i = 0; i < 2; i++) {
            mockWebServer.enqueue(new MockResponse().setResponseCode(200));
        }

        ExecuteRequest req = new ExecuteRequest(2L, "/tmp/project", yaml, "main", "abc123");

        try (MockedConstruction<PipelineValidator> validatorMock =
                     Mockito.mockConstruction(PipelineValidator.class,
                             (mock, context) -> Mockito.when(
                                     mock.validateYamlContent(Mockito.anyString())
                             ).thenReturn(false))) {

            JobResult result = executionService.executePipeline(req);

            assertFalse(result.isSuccess());
            assertEquals("Pipeline YAML invalid", result.getMessage());
        }
    }

    @Test
    void executePipelineShouldFailOnEmptyYaml() throws Exception {
        String yaml = "";

        // 2 notifications:
        //  - run RUNNING
        //  - run FAILED (empty YAML)
        for (int i = 0; i < 2; i++) {
            mockWebServer.enqueue(new MockResponse().setResponseCode(200));
        }

        ExecuteRequest req = new ExecuteRequest(3L, "/tmp/project", yaml, "main", "abc123");

        // Validator will never be called, but we still provide a construction mock
        try (MockedConstruction<PipelineValidator> validatorMock =
                     Mockito.mockConstruction(PipelineValidator.class)) {

            JobResult result = executionService.executePipeline(req);

            assertFalse(result.isSuccess());
            assertEquals("Pipeline YAML invalid", result.getMessage());
        }
    }

    @Test
    void executePipelineShouldFailWhenYamlRootIsNotMap() throws Exception {
        // Root is a YAML list, not a map -> parse error path
        String yaml = "- just\n- a-list\n";

        // 2 notifications:
        //  - run RUNNING
        //  - run FAILED (YAML parsing failed)
        for (int i = 0; i < 2; i++) {
            mockWebServer.enqueue(new MockResponse().setResponseCode(200));
        }

        ExecuteRequest req = new ExecuteRequest(4L, "/tmp/project", yaml, "main", "abc123");

        try (MockedConstruction<PipelineValidator> validatorMock =
                     Mockito.mockConstruction(PipelineValidator.class,
                             (mock, context) -> Mockito.when(
                                     mock.validateYamlContent(Mockito.anyString())
                             ).thenReturn(true))) {

            JobResult result = executionService.executePipeline(req);

            assertFalse(result.isSuccess());
            // High-level message is fixed; internal parsing details are only logged
            assertEquals("Pipeline YAML invalid", result.getMessage());
        }
    }

    @Test
    void executePipelineShouldFailWhenBlockingJobFails() throws Exception {
        // Map-style job, failures flag omitted => blocking
        String yaml = ""
                + "pipeline: demo\n"
                + "stages:\n"
                + "  - build\n"
                + "compile:\n"
                + "  stage: build\n"
                + "  image: gradle:jdk17\n"
                + "  working_dir: cicd-tool\n"
                + "  script:\n"
                + "    - ./gradlew build\n";

        // 4 notifications:
        //  - run RUNNING
        //  - stage RUNNING
        //  - job RUNNING
        //  - job FAILED
        for (int i = 0; i < 4; i++) {
            mockWebServer.enqueue(new MockResponse().setResponseCode(200));
        }

        ExecuteRequest req = new ExecuteRequest(5L, "/tmp/project", yaml, "main", "abc123");

        try (MockedConstruction<PipelineValidator> validatorMock =
                     Mockito.mockConstruction(PipelineValidator.class,
                             (mock, context) -> Mockito.when(
                                     mock.validateYamlContent(Mockito.anyString())
                             ).thenReturn(true));
             MockedStatic<DockerRunner> dockerMock = Mockito.mockStatic(DockerRunner.class)) {

            // Docker always fails
            dockerMock.when(() ->
                    DockerRunner.run(Mockito.anyString(),
                            Mockito.anyString(),
                            Mockito.anyString(),
                            Mockito.anyString()))
                    .thenReturn(false);

            JobResult result = executionService.executePipeline(req);

            assertFalse(result.isSuccess());
            assertEquals("Pipeline finished with blocking job failures", result.getMessage());
        }
    }

    @Test
    void executePipelineShouldSucceedWhenAllowFailureJobFails() throws Exception {
        // No 'stages' key -> default stages [build, test, doc, deploy]
        // Job has failures: true so it is allowed to fail
        String yaml = ""
                + "pipeline: demo\n"
                + "lint:\n"
                + "  stage: build\n"
                + "  image: gradle:jdk17\n"
                + "  working_dir: cicd-tool\n"
                + "  failures: true\n"
                + "  script:\n"
                + "    - ./gradlew check\n";

        // Notifications:
        //  - run RUNNING (1)
        //  - stage RUNNING for each default stage build/test/doc/deploy (4)
        //  - job RUNNING + job FAILED for 'build' stage (2)
        // Total = 7
        for (int i = 0; i < 7; i++) {
            mockWebServer.enqueue(new MockResponse().setResponseCode(200));
        }

        ExecuteRequest req = new ExecuteRequest(6L, "/tmp/project", yaml, "main", "abc123");

        try (MockedConstruction<PipelineValidator> validatorMock =
                     Mockito.mockConstruction(PipelineValidator.class,
                             (mock, context) -> Mockito.when(
                                     mock.validateYamlContent(Mockito.anyString())
                             ).thenReturn(true));
             MockedStatic<DockerRunner> dockerMock = Mockito.mockStatic(DockerRunner.class)) {

            // Docker always fails
            dockerMock.when(() ->
                    DockerRunner.run(Mockito.anyString(),
                            Mockito.anyString(),
                            Mockito.anyString(),
                            Mockito.anyString()))
                    .thenReturn(false);

            JobResult result = executionService.executePipeline(req);

            // Because failures=true, this is treated as non-blocking
            assertTrue(result.isSuccess());
            assertEquals("Pipeline finished; only allowed failures (if any) failed",
                    result.getMessage());
        }
    }

    @Test
    void executePipelineShouldFailOnUnexpectedException() throws Exception {
        // Valid-looking YAML, but DockerRunner mock will throw to hit the catch block.
        String yaml = ""
                + "pipeline: demo\n"
                + "stages:\n"
                + "  - build\n"
                + "compile:\n"
                + "  stage: build\n"
                + "  image: gradle:jdk17\n"
                + "  working_dir: cicd-tool\n"
                + "  script:\n"
                + "    - ./gradlew build\n";

        // Notifications:
        //  - run RUNNING
        //  - stage RUNNING
        //  - job RUNNING
        //  - run FAILED (from exception catch)
        for (int i = 0; i < 4; i++) {
            mockWebServer.enqueue(new MockResponse().setResponseCode(200));
        }

        ExecuteRequest req = new ExecuteRequest(7L, "/tmp/project", yaml, "main", "abc123");

        try (MockedConstruction<PipelineValidator> validatorMock =
                     Mockito.mockConstruction(PipelineValidator.class,
                             (mock, context) -> Mockito.when(
                                     mock.validateYamlContent(Mockito.anyString())
                             ).thenReturn(true));
             MockedStatic<DockerRunner> dockerMock = Mockito.mockStatic(DockerRunner.class)) {

            dockerMock.when(() ->
                    DockerRunner.run(Mockito.anyString(),
                            Mockito.anyString(),
                            Mockito.anyString(),
                            Mockito.anyString()))
                    .thenThrow(new RuntimeException("boom"));

            JobResult result = executionService.executePipeline(req);

            assertFalse(result.isSuccess());
            // message starts with this prefix; exact text includes exception message
            assertTrue(result.getMessage().startsWith("Unexpected error during execution:"));
        }
    }
}
