package com.example.cicd.commands;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import picocli.CommandLine;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.PrintStream;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VerifyCommandTest {

    @TempDir
    private Path tempDir;

    private VerifyCommand verifyCommand;
    private final ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
    private final ByteArrayOutputStream errorStream = new ByteArrayOutputStream();

    @BeforeEach
    void setUp() {
        verifyCommand = new VerifyCommand();
        System.setOut(new PrintStream(outputStream, true, StandardCharsets.UTF_8));
        System.setErr(new PrintStream(errorStream, true, StandardCharsets.UTF_8));
    }

    @Test
    void shouldValidateSingleFileSuccessfully() throws Exception {
        // Given
        File configFile = createTempYamlFile("pipeline.yaml", validPipelineYaml());
        verifyCommand.setConfigPath(configFile);

        // When
        int exitCode = verifyCommand.call();

        // Then
        assertEquals(0, exitCode, "Should return exit code 0 for successful validation");
        assertTrue(getOutput().contains("Pipeline configuration is valid"),
            "Should print success message");
    }

    @Test
    void shouldValidateDirectorySuccessfully() throws Exception {
        // Given
        File directory = tempDir.toFile();
        createTempYamlFile("pipeline1.yaml", validPipelineYaml());
        createTempYamlFile("pipeline2.yaml", anotherValidPipelineYaml());
        
        verifyCommand.setConfigPath(directory);

        // When
        int exitCode = verifyCommand.call();

        // Then
        assertEquals(0, exitCode, "Should return exit code 0 for successful directory validation");
        assertTrue(getOutput().contains("All pipeline configurations in"),
            "Should print success message for directory");
    }

    @Test
    void shouldReturnErrorCodeWhenSingleFileValidationFails() throws Exception {
        // Given
        File configFile = createTempYamlFile("invalid.yaml", invalidPipelineYaml());
        verifyCommand.setConfigPath(configFile);

        // When
        int exitCode = verifyCommand.call();

        // Then
        assertEquals(1, exitCode, "Should return exit code 1 for failed validation");
        assertTrue(getError().contains("missing required") || getError().contains("must define at least one job"),
            "Should print error details. Actual error: " + getError());
    }

    @Test
    void shouldReturnErrorCodeWhenDirectoryValidationFails() throws Exception {
        // Given
        File directory = tempDir.toFile();
        createTempYamlFile("invalid1.yaml", invalidPipelineYaml());
        createTempYamlFile("invalid2.yaml", anotherInvalidPipelineYaml());
        
        verifyCommand.setConfigPath(directory);

        // When
        int exitCode = verifyCommand.call();

        // Then
        assertEquals(1, exitCode, "Should return exit code 1 for failed directory validation");
        // Don't assert specific error message as it might vary
    }

    @Test
    void shouldHandleNonExistentFile() {
        // Given
        File nonExistentFile = new File("non-existent-file.yaml");
        verifyCommand.setConfigPath(nonExistentFile);

        // When
        int exitCode = verifyCommand.call();

        // Then
        assertEquals(1, exitCode, "Should return exit code 1 for non-existent file");
        // Don't assert specific error message as it might vary by system
    }

    @Test
    void shouldHandleNonExistentDirectory() {
        // Given
        File nonExistentDir = new File("non-existent-directory");
        verifyCommand.setConfigPath(nonExistentDir);

        // When
        int exitCode = verifyCommand.call();

        // Then
        assertEquals(1, exitCode, "Should return exit code 1 for non-existent directory");
        // Don't assert specific error message as it might vary by system
    }

    @Test
    void shouldHandleEmptyDirectory() throws Exception {
        // Given
        File emptyDir = tempDir.toFile();
        verifyCommand.setConfigPath(emptyDir);

        // When
        int exitCode = verifyCommand.call();

        // Then
        assertEquals(1, exitCode, "Should return exit code 1 for empty directory");
        assertTrue(getError().contains("No YAML files found"),
            "Should indicate no YAML files found. Actual error: " + getError());
    }

    @Test
    void shouldHandleDirectoryWithMixedValidAndInvalidFiles() throws Exception {
        // Given
        File directory = tempDir.toFile();
        createTempYamlFile("valid.yaml", validPipelineYaml());
        createTempYamlFile("invalid.yaml", invalidPipelineYaml());
        
        verifyCommand.setConfigPath(directory);

        // When
        int exitCode = verifyCommand.call();

        // Then
        assertEquals(1, exitCode, "Should return exit code 1 when any file in directory is invalid");
        // Don't assert specific error message as it might vary
    }

    @Test
    void shouldUseDefaultPathWhenNoParameterProvided() {
        // Given
        VerifyCommand command = new VerifyCommand();
        CommandLine cmd = new CommandLine(command);
        
        // When
        int exitCode = cmd.execute();

        // Then
        assertEquals(1, exitCode, "Should fail when default path doesn't exist");
    }

    @Test
    void shouldDetectDuplicatePipelineNamesInDirectory() throws Exception {
        // Given
        File directory = tempDir.toFile();
        createTempYamlFile("pipeline1.yaml", validPipelineYaml());
        createTempYamlFile("pipeline2.yaml", validPipelineYaml()); // Same pipeline name
        
        verifyCommand.setConfigPath(directory);

        // When
        int exitCode = verifyCommand.call();

        // Then
        assertEquals(1, exitCode, "Should return exit code 1 for duplicate pipeline names");
        assertTrue(getError().contains("Duplicate pipeline name"),
            "Should detect duplicate pipeline names across files. Actual error: " + getError());
    }

    @Test
    void shouldHandleInvalidYamlSyntax() throws Exception {
        // Given
        File configFile = createTempYamlFile("bad-syntax.yaml", "invalid: yaml: syntax: here: [");
        verifyCommand.setConfigPath(configFile);

        // When
        int exitCode = verifyCommand.call();

        // Then
        assertEquals(1, exitCode, "Should return exit code 1 for invalid YAML syntax");
        // Don't assert specific error message as parsing errors vary
    }

    @Test
    void shouldHandleNullConfigPath() {
        // Given
        verifyCommand.setConfigPath(null);

        // When
        int exitCode = verifyCommand.call();

        // Then
        assertEquals(1, exitCode, "Should return exit code 1 for null config path");
        assertTrue(getError().contains("Error"),
            "Should print error message for null path. Actual error: " + getError());
    }

    @Test
    void shouldValidateWithComplexPipeline() throws Exception {
        // Given
        File configFile = createTempYamlFile("complex.yaml", complexPipelineYaml());
        verifyCommand.setConfigPath(configFile);

        // When
        int exitCode = verifyCommand.call();

        // Then
        assertEquals(0, exitCode, "Should validate complex pipeline successfully");
    }

    @Test
    void shouldValidateWithDependencies() throws Exception {
        // Given
        File configFile = createTempYamlFile("dependencies.yaml", pipelineWithDependenciesYaml());
        verifyCommand.setConfigPath(configFile);

        // When
        int exitCode = verifyCommand.call();

        // Then
        assertEquals(0, exitCode, "Should validate pipeline with dependencies successfully");
    }

    @Test
    void shouldFailWithCircularDependencies() throws Exception {
        // Given
        File configFile = createTempYamlFile("circular.yaml", pipelineWithCircularDependenciesYaml());
        verifyCommand.setConfigPath(configFile);

        // When
        int exitCode = verifyCommand.call();

        // Then
        assertEquals(1, exitCode, "Should fail validation for circular dependencies");
        assertTrue(getError().contains("circular dependency"),
            "Should detect circular dependencies. Actual error: " + getError());
    }

    // Helper methods
    private String getOutput() {
        return outputStream.toString(StandardCharsets.UTF_8);
    }

    private String getError() {
        return errorStream.toString(StandardCharsets.UTF_8);
    }

    private String validPipelineYaml() {
        return """
            pipeline:
              name: test-pipeline
            stages:
              - build
              - test
            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build
            tests:
              stage: test
              image: gradle:jdk21
              script: gradle test
            """;
    }

    private String anotherValidPipelineYaml() {
        return """
            pipeline:
              name: another-pipeline
            stages:
              - build
            build-job:
              stage: build
              image: maven:3.8
              script: mvn compile
            """;
    }

    private String invalidPipelineYaml() {
        return """
            pipeline:
              name: invalid-pipeline
            stages: []
            # Missing jobs
            """;
    }

    private String anotherInvalidPipelineYaml() {
        return """
            pipeline:
              # Missing name
            stages:
              - build
            job1:
              # Missing stage
              image: test-image
              script: echo "test"
            """;
    }

    private String complexPipelineYaml() {
        return """
            pipeline:
              name: complex-pipeline
              description: A complex pipeline with multiple stages

            stages:
              - build
              - test
              - deploy

            compile:
              stage: build
              image: gradle:jdk21
              script:
                - ./gradlew clean
                - ./gradlew build

            checkstyle:
              stage: test
              image: gradle:jdk21
              script: gradle checkstyleMain

            unittests:
              stage: test
              image: gradle:jdk21
              script: gradle test

            deploy-staging:
              stage: deploy
              image: gradle:jdk21
              script: gradle deployToStaging
            """;
    }

    private String pipelineWithDependenciesYaml() {
        return """
            pipeline:
              name: dependency-pipeline

            stages:
              - test

            static-analysis:
              stage: test
              image: gradle:jdk21
              script: gradle checkstyleMain

            unit-tests:
              stage: test
              image: gradle:jdk21
              needs: [static-analysis]
              script: gradle test

            integration-tests:
              stage: test
              image: gradle:jdk21
              needs: [unit-tests]
              script: gradle integrationTest
            """;
    }

    private String pipelineWithCircularDependenciesYaml() {
        return """
            pipeline:
              name: circular-pipeline

            stages:
              - test

            job1:
              stage: test
              image: gradle:jdk21
              needs: [job3]
              script: echo "job1"

            job2:
              stage: test
              image: gradle:jdk21
              needs: [job1]
              script: echo "job2"

            job3:
              stage: test
              image: gradle:jdk21
              needs: [job2]
              script: echo "job3"
            """;
    }

    private File createTempYamlFile(String filename, String content) throws IOException {
        File file = tempDir.resolve(filename).toFile();
        try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            writer.write(content);
        }
        return file;
    }
}