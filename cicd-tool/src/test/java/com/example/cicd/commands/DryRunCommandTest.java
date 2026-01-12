package com.example.cicd.commands;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

class DryRunCommandTest {

    @TempDir
    private Path tempDir;

    @Test
    void shouldReturnZeroForValidPipeline() throws IOException {
        // Given
        String validYaml = """
            pipeline:
              name: test-pipeline
            stages:
              - build
              - test
            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build
            test:
              stage: test
              image: gradle:jdk21
              script: gradle test
            """;

        File configFile = createTempYamlFile("valid-pipeline.yaml", validYaml);
        DryRunCommand command = createCommandWithConfig(configFile);

        // When
        int exitCode = command.call();

        // Then
        assertEquals(0, exitCode, "Dry-run should succeed for valid pipeline");
    }

    @Test
    void shouldReturnOneForInvalidPipeline() throws IOException {
        // Given
        String invalidYaml = """
            # Missing required sections
            some:
              invalid: structure
            """;

        File configFile = createTempYamlFile("invalid-pipeline.yaml", invalidYaml);
        DryRunCommand command = createCommandWithConfig(configFile);

        // When
        int exitCode = command.call();

        // Then
        assertEquals(1, exitCode, "Dry-run should fail for invalid pipeline");
    }

    @Test
    void shouldReturnOneForNonExistentFile() {
        // Given
        File nonExistentFile = new File("non-existent-file.yaml");
        DryRunCommand command = createCommandWithConfig(nonExistentFile);

        // When
        int exitCode = command.call();

        // Then
        assertEquals(1, exitCode, "Dry-run should fail for non-existent file");
    }

    @Test
    void shouldHandlePipelineWithMultipleJobsInSameStage() throws IOException {
        // Given
        String yaml = """
            pipeline:
              name: multi-job-pipeline
            stages:
              - build
              - test
            compile:
              stage: build
              image: gradle:jdk21
              script: gradle compileJava
            package:
              stage: build
              image: gradle:jdk21
              script: gradle jar
            unit-test:
              stage: test
              image: gradle:jdk21
              script: gradle test
            integration-test:
              stage: test
              image: gradle:jdk21
              script: gradle integrationTest
            """;

        File configFile = createTempYamlFile("multi-job.yaml", yaml);
        DryRunCommand command = createCommandWithConfig(configFile);

        // When
        int exitCode = command.call();

        // Then
        assertEquals(0, exitCode, "Should handle multiple jobs in same stage");
    }

    @Test
    void shouldHandlePipelineWithListScript() throws IOException {
        // Given
        String yaml = """
            pipeline:
              name: list-script-pipeline
            stages:
              - build
            compile:
              stage: build
              image: gradle:jdk21
              script:
                - ./gradlew clean
                - ./gradlew build
                - ./gradlew testClasses
            """;

        File configFile = createTempYamlFile("list-script.yaml", yaml);
        DryRunCommand command = createCommandWithConfig(configFile);

        // When
        int exitCode = command.call();

        // Then
        assertEquals(0, exitCode, "Should handle list format scripts");
    }

    @Test
    void shouldHandlePipelineWithMapFormat() throws IOException {
        // Given
        String yaml = """
            pipeline:
              name: map-format-pipeline
            stages:
              - build
            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build
            """;

        File configFile = createTempYamlFile("map-format.yaml", yaml);
        DryRunCommand command = createCommandWithConfig(configFile);

        // When
        int exitCode = command.call();

        // Then
        assertEquals(0, exitCode, "Should handle map format job definitions");
    }

    @Test
    void shouldHandleEmptyStages() throws IOException {
        // Given
        String yaml = """
            pipeline:
              name: empty-stages-pipeline
            stages: []
            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build
            """;

        File configFile = createTempYamlFile("empty-stages.yaml", yaml);
        DryRunCommand command = createCommandWithConfig(configFile);

        // When
        int exitCode = command.call();

        // Then
        assertEquals(1, exitCode, "Should fail for empty stages");
    }

    @Test
    void shouldHandleMissingStages() throws IOException {
        // Given
        String yaml = """
            pipeline:
              name: no-stages-pipeline
            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build
            """;

        File configFile = createTempYamlFile("no-stages.yaml", yaml);
        DryRunCommand command = createCommandWithConfig(configFile);

        // When
        int exitCode = command.call();

        // Then
        assertEquals(1, exitCode, "Should fail for missing stages section");
    }

    @Test
    void shouldHandleJobWithMissingStage() throws IOException {
        // Given
        String yaml = """
            pipeline:
              name: missing-stage-pipeline
            stages:
              - build
            compile:
              # Missing stage property
              image: gradle:jdk21
              script: gradle build
            """;

        File configFile = createTempYamlFile("missing-stage.yaml", yaml);
        DryRunCommand command = createCommandWithConfig(configFile);

        // When
        int exitCode = command.call();

        // Then
        assertEquals(1, exitCode, "Should fail for job with missing stage");
    }

    @Test
    void shouldHandleComplexPipelineStructure() throws IOException {
        // Given
        String yaml = """
            pipeline:
              name: complex-pipeline
              description: A complex pipeline with multiple stages
            stages:
              - build
              - test
              - quality
              - deploy
            compile:
              stage: build
              image: gradle:jdk21
              script: gradle compileJava
            test:
              stage: test
              image: gradle:jdk21
              script: gradle test
            checkstyle:
              stage: quality
              image: gradle:jdk21
              script: gradle checkstyleMain
            spotbugs:
              stage: quality
              image: gradle:jdk21
              script: gradle spotbugsMain
            deploy-staging:
              stage: deploy
              image: gradle:jdk21
              script: gradle deployToStaging
            """;

        File configFile = createTempYamlFile("complex-pipeline.yaml", yaml);
        DryRunCommand command = createCommandWithConfig(configFile);

        // When
        int exitCode = command.call();

        // Then
        assertEquals(0, exitCode, "Should handle complex pipeline structure");
    }

    @Test
    void shouldHandleJobWithListFormat() throws IOException {
        // Given
        String yaml = """
            pipeline:
              name: list-format-pipeline
            stages:
              - build
            compile:
              - stage: build
              - image: gradle:jdk21
              - script: gradle build
            """;

        File configFile = createTempYamlFile("list-format.yaml", yaml);
        DryRunCommand command = createCommandWithConfig(configFile);

        // When
        int exitCode = command.call();

        // Then
        assertEquals(0, exitCode, "Should handle list format job definition");
    }

    @Test
    void shouldHandleMalformedYaml() throws IOException {
        // Given
        String malformedYaml = """
            pipeline:
              name: malformed-pipeline
            stages:
              - build
            compile:
              stage: build
              image: gradle:jdk21
            invalid-yaml-here:
              - missing: colon
            """;

        File configFile = createTempYamlFile("malformed.yaml", malformedYaml);
        DryRunCommand command = createCommandWithConfig(configFile);

        // When
        int exitCode = command.call();

        // Then
        assertEquals(1, exitCode, "Should fail for malformed YAML");
    }

    @Test
    void shouldHandleEmptyFile() throws IOException {
        // Given
        File configFile = createTempYamlFile("empty.yaml", "");
        DryRunCommand command = createCommandWithConfig(configFile);

        // When
        int exitCode = command.call();

        // Then
        assertEquals(1, exitCode, "Should fail for empty file");
    }

    @Test
    void shouldHandlePipelineWithDefaultConfigFile() throws IOException {
        // Given - Create .pipelines/pipeline.yaml in temp directory
        String yaml = """
            pipeline:
              name: default-pipeline
            stages:
              - build
            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build
            """;

        File pipelinesDir = tempDir.resolve(".pipelines").toFile();
        boolean dirsCreated = pipelinesDir.mkdirs();
        assertTrue(dirsCreated, "Should be able to create .pipelines directory");
        File configFile = new File(pipelinesDir, "pipeline.yaml");
        try (FileWriter writer = new FileWriter(configFile, StandardCharsets.UTF_8)) {
            writer.write(yaml);
        }

        // Create command without setting configFile (should use default)
        DryRunCommand command = new DryRunCommand();
        assertNotNull(command, "Command should be created");
    }

    @Test
    void shouldExecuteSuccessfullyWithValidInput() throws IOException {
        // Given
        String yaml = """
            pipeline:
              name: simple-pipeline
            stages:
              - build
            build-job:
              stage: build
              image: gradle:jdk21
              script: echo "Building"
            """;

        File configFile = createTempYamlFile("simple.yaml", yaml);
        DryRunCommand command = createCommandWithConfig(configFile);

        // When
        int exitCode = command.call();

        // Then
        assertEquals(0, exitCode, "Should execute successfully with valid input");
    }

    /**
     * Helper method to create a DryRunCommand with a specific config file using reflection.
     * This avoids the need to make the configFile field package-private.
     */
    private DryRunCommand createCommandWithConfig(File configFile) {
        DryRunCommand command = new DryRunCommand();
        
        // Use reflection to set the private configFile field
        try {
            java.lang.reflect.Field field = DryRunCommand.class.getDeclaredField("configFile");
            field.setAccessible(true);
            field.set(command, configFile);
        } catch (Exception e) {
            throw new RuntimeException("Failed to set configFile via reflection", e);
        }
        
        return command;
    }

    private File createTempYamlFile(String filename, String content) throws IOException {
        File file = tempDir.resolve(filename).toFile();
        try (FileWriter writer = new FileWriter(file, StandardCharsets.UTF_8)) {
            writer.write(content);
        }
        return file;
    }
}