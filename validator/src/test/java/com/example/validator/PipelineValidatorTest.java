package com.example.validator;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

class PipelineValidatorTest {

    @TempDir
    private Path tempDir;

    @Test
    void shouldValidateCorrectPipeline() throws IOException {
        // Given
        String validYaml = """
            pipeline:
              name: test-pipeline
              description: Test pipeline for validation

            stages:
              - build
              - test

            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build

            unittests:
              stage: test
              image: gradle:jdk21
              script: gradle test
            """;

        File configFile = createTempYamlFile("valid-pipeline.yaml", validYaml);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertTrue(isValid, "Valid pipeline should pass validation");
    }

    @Test
    void shouldFailWithEmptyFile() throws IOException {
        // Given
        File configFile = createTempYamlFile("empty.yaml", "");
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Empty file should fail validation");
    }

    @Test
    void shouldFailWithMissingStages() throws IOException {
        // Given
        String yamlWithoutStages = """
            pipeline:
              name: test-pipeline

            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build
            """;

        File configFile = createTempYamlFile("no-stages.yaml", yamlWithoutStages);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Pipeline without stages should fail validation");
    }

    @Test
    void shouldFailWithEmptyStages() throws IOException {
        // Given
        String yamlWithEmptyStages = """
            pipeline:
              name: test-pipeline

            stages: []

            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build
            """;

        File configFile = createTempYamlFile("empty-stages.yaml", yamlWithEmptyStages);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Pipeline with empty stages should fail validation");
    }

    @Test
    void shouldFailWithDuplicateStageNames() throws IOException {
        // Given
        String yamlWithDuplicateStages = """
            pipeline:
              name: test-pipeline

            stages:
              - build
              - test
              - build  # Duplicate

            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build
            """;

        File configFile = createTempYamlFile("duplicate-stages.yaml", yamlWithDuplicateStages);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Pipeline with duplicate stage names should fail validation");
    }

    @Test
    void shouldFailWithMissingJobs() throws IOException {
        // Given
        String yamlWithoutJobs = """
            pipeline:
              name: test-pipeline

            stages:
              - build
              - test
            """;

        File configFile = createTempYamlFile("no-jobs.yaml", yamlWithoutJobs);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Pipeline without jobs should fail validation");
    }

    

    @Test
    void shouldFailWithNonExistentFile() {
        // Given
        File nonExistentFile = new File("non-existent-file.yaml");
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(nonExistentFile);

        // Then
        assertFalse(isValid, "Non-existent file should fail validation");
    }

    @Test
    void shouldFailWithInvalidYamlSyntax() throws IOException {
        // Given
        String invalidYaml = """
            pipeline:
              name: test-pipeline
            stages:
              - build
            invalid-yaml-syntax-here
            compile:
              stage: build
            """;

        File configFile = createTempYamlFile("invalid-syntax.yaml", invalidYaml);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Invalid YAML syntax should fail validation");
    }

    @Test
    void shouldHandleComplexValidPipeline() throws IOException {
        // Given
        String complexYaml = """
            pipeline:
              name: complex-pipeline
              description: A complex pipeline with multiple stages and jobs

            stages:
              - build
              - test
              - deploy

            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build

            checkstyle:
              stage: test
              image: gradle:jdk21
              script: gradle checkstyleMain

            unittests:
              stage: test
              image: gradle:jdk21
              script: gradle test

            integration-tests:
              stage: test
              image: gradle:jdk21
              script: gradle integrationTest

            deploy-staging:
              stage: deploy
              image: gradle:jdk21
              script: gradle deployToStaging

            deploy-prod:
              stage: deploy
              image: gradle:jdk21
              script: gradle deployToProd
            """;

        File configFile = createTempYamlFile("complex-pipeline.yaml", complexYaml);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertTrue(isValid, "Complex valid pipeline should pass validation");
    }

    @Test
    void shouldValidatePipelineWithListScripts() throws IOException {
        // Given
        String yamlWithListScript = """
            pipeline:
              name: test-pipeline

            stages:
              - build
              - test

            compile:
              stage: build
              image: gradle:jdk21
              script:
                - ./gradlew clean
                - ./gradlew build
                - ./gradlew testClasses

            unittests:
              stage: test
              image: gradle:jdk21
              script:
                - ./gradlew test
                - ./gradlew jacocoTestReport
            """;

        File configFile = createTempYamlFile("list-script.yaml", yamlWithListScript);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertTrue(isValid, "Pipeline with list scripts should pass validation");
    }

    @Test
    void shouldFailWithNullPipelineConfig() throws IOException {
        // Given
        String yamlWithNullPipeline = """
            # This YAML doesn't have the expected structure
            some:
              other: structure
            that:
              - doesnt
              - match
            """;

        File configFile = createTempYamlFile("null-pipeline.yaml", yamlWithNullPipeline);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "YAML that doesn't match pipeline structure should fail validation");
    }

    @Test
    void shouldFailWithDuplicateJobNames() throws IOException {
        // Given
        String yamlWithDuplicateJobs = """
            pipeline:
              name: test-pipeline

            stages:
              - build
              - test

            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build

            compile:  # Duplicate job name
              stage: test
              image: gradle:jdk21
              script: gradle test
            """;

        File configFile = createTempYamlFile("duplicate-jobs.yaml", yamlWithDuplicateJobs);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Pipeline with duplicate job names should fail validation");
    }

    @Test
    void shouldFailWithEmptyStagesNoJobs() throws IOException {
        // Given
        String yamlWithEmptyStage = """
            pipeline:
              name: test-pipeline

            stages:
              - build
              - test  # No jobs assigned to test stage
              - deploy

            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build

            deploy-job:
              stage: deploy
              image: gradle:jdk21
              script: gradle deploy
            """;

        File configFile = createTempYamlFile("empty-stage.yaml", yamlWithEmptyStage);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Pipeline with empty stage should fail validation");
    }

    @Test
    void shouldFailWithUndefinedStageInJob() throws IOException {
        // Given
        String yamlWithUndefinedStage = """
            pipeline:
              name: test-pipeline

            stages:
              - build
              - test

            compile:
              stage: undefined_stage  # Stage not in stages list
              image: gradle:jdk21
              script: gradle build
            """;

        File configFile = createTempYamlFile("undefined-stage.yaml", yamlWithUndefinedStage);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Job with undefined stage should fail validation");
    }

    @Test
    void shouldFailWithUndefinedNeedsJob() throws IOException {
        // Given
        String yamlWithUndefinedNeeds = """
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
              needs: [compile, undefined_job]  # undefined_job doesn't exist
              script: gradle test
            """;

        File configFile = createTempYamlFile("undefined-needs.yaml", yamlWithUndefinedNeeds);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Job with undefined needs dependency should fail validation");
    }

    @Test
    void shouldFailWithCrossStageDependency() throws IOException {
        // Given
        String yamlWithCrossStageDependency = """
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
              needs: [compile]  # Valid - same stage dependency
              script: gradle test

            integration-tests:
              stage: test
              image: gradle:jdk21
              needs: [deploy]  # Invalid - deploy is in different stage
              script: gradle integrationTest

            deploy:
              stage: deploy  # Stage not defined in stages list
              image: gradle:jdk21
              script: gradle deploy
            """;

        File configFile = createTempYamlFile("cross-stage-dependency.yaml", yamlWithCrossStageDependency);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Cross-stage dependency should fail validation");
    }

    @Test
    void shouldFailWithCircularDependency() throws IOException {
        // Given
        String yamlWithCircularDependency = """
            pipeline:
              name: test-pipeline

            stages:
              - test

            job1:
              stage: test
              image: gradle:jdk21
              needs: [job3]  # Circular: job1 -> job3 -> job2 -> job1
              script: echo "job1"

            job2:
              stage: test
              image: gradle:jdk21
              needs: [job1]  # job2 needs job1
              script: echo "job2"

            job3:
              stage: test
              image: gradle:jdk21
              needs: [job2]  # job3 needs job2
              script: echo "job3"
            """;

        File configFile = createTempYamlFile("circular-dependency.yaml", yamlWithCircularDependency);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Pipeline with circular dependency should fail validation");
    }

    @Test
    void shouldValidateWithValidDependencies() throws IOException {
        // Given
        String yamlWithValidDependencies = """
            pipeline:
              name: test-pipeline

            stages:
              - test

            static-analysis:
              stage: test
              image: gradle:jdk21
              script: gradle checkstyleMain

            unit-tests:
              stage: test
              image: gradle:jdk21
              needs: [static-analysis]  # Valid dependency
              script: gradle test

            integration-tests:
              stage: test
              image: gradle:jdk21
              needs: [unit-tests]  # Valid dependency
              script: gradle integrationTest
            """;

        File configFile = createTempYamlFile("valid-dependencies.yaml", yamlWithValidDependencies);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertTrue(isValid, "Pipeline with valid dependencies should pass validation");
    }

    @Test
    void shouldFailWithUnknownJobField() throws IOException {
        // Given
        String yamlWithUnknownField = """
            pipeline:
              name: test-pipeline

            stages:
              - build

            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build
              unknown_field: some_value  # Unknown field
            """;

        File configFile = createTempYamlFile("unknown-field.yaml", yamlWithUnknownField);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Job with unknown field should fail validation");
    }

    @Test
    void shouldValidateDirectoryWithMultipleFiles() throws IOException {
        // Given
        String yaml1 = """
            pipeline:
              name: pipeline-one

            stages:
              - build

            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build
            """;

        String yaml2 = """
            pipeline:
              name: pipeline-two

            stages:
              - test

            tests:
              stage: test
              image: gradle:jdk21
              script: gradle test
            """;

        File dir = tempDir.toFile();
        createTempYamlFile("pipeline1.yaml", yaml1);
        createTempYamlFile("pipeline2.yaml", yaml2);
        
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validateDirectory(dir, true);

        // Then
        assertTrue(isValid, "Directory with valid pipeline files should pass validation");
    }

    @Test
    void shouldFailDirectoryWithDuplicatePipelineNames() throws IOException {
        // Given
        String yaml1 = """
            pipeline:
              name: duplicate-name

            stages:
              - build

            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build
            """;

        String yaml2 = """
            pipeline:
              name: duplicate-name  # Same name as first pipeline

            stages:
              - test

            tests:
              stage: test
              image: gradle:jdk21
              script: gradle test
            """;

        File dir = tempDir.toFile();
        createTempYamlFile("pipeline1.yaml", yaml1);
        createTempYamlFile("pipeline2.yaml", yaml2);
        
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validateDirectory(dir, true);

        // Then
        assertFalse(isValid, "Directory with duplicate pipeline names should fail validation");
    }

    @Test
    void shouldValidateWithDefaultStages() throws IOException {
        // Given
        String yamlWithoutStages = """
            pipeline:
              name: test-pipeline

            compile:
              stage: build  # Uses default stage
              image: gradle:jdk21
              script: gradle build

            tests:
              stage: test  # Uses default stage
              image: gradle:jdk21
              script: gradle test

            docs:
              stage: docs  # Uses default stage
              image: gradle:jdk21
              script: gradle javadoc
            """;

        File configFile = createTempYamlFile("default-stages.yaml", yamlWithoutStages);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertTrue(isValid, "Pipeline using default stages should pass validation");
    }

    @Test
    void shouldFailWithJobMissingRequiredFields() throws IOException {
        // Given
        String yamlMissingFields = """
            pipeline:
              name: test-pipeline

            stages:
              - build

            compile:
              # Missing stage field
              image: gradle:jdk21
              script: gradle build

            tests:
              stage: test
              # Missing image field
              script: gradle test

            deploy:
              stage: deploy
              image: gradle:jdk21
              # Missing script field
            """;

        File configFile = createTempYamlFile("missing-fields.yaml", yamlMissingFields);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Jobs missing required fields should fail validation");
    }

    @Test
    void shouldValidateWithEmptyNeedsList() throws IOException {
        // Given
        String yamlWithEmptyNeeds = """
            pipeline:
              name: test-pipeline

            stages:
              - test

            job1:
              stage: test
              image: gradle:jdk21
              needs: []  # Empty needs list
              script: echo "job1"

            job2:
              stage: test
              image: gradle:jdk21
              script: echo "job2"
            """;

        File configFile = createTempYamlFile("empty-needs.yaml", yamlWithEmptyNeeds);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertTrue(isValid, "Pipeline with empty needs list should pass validation");
    }

    @Test
    void shouldFailWithSelfReferenceInNeeds() throws IOException {
        // Given
        String yamlWithSelfReference = """
            pipeline:
              name: test-pipeline

            stages:
              - test

            job1:
              stage: test
              image: gradle:jdk21
              needs: [job1]  # Job cannot depend on itself
              script: echo "job1"
            """;

        File configFile = createTempYamlFile("self-reference.yaml", yamlWithSelfReference);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertFalse(isValid, "Job with self-reference in needs should fail validation");
    }

    @Test
    void shouldValidateWithMapFormatJobs() throws IOException {
        // Given
        String yamlWithMapFormat = """
            pipeline:
              name: test-pipeline

            stages:
              - build

            compile:
              stage: build
              image: gradle:jdk21
              script: gradle build
              needs: [dependency-job]

            dependency-job:
              stage: build
              image: gradle:jdk21
              script: gradle compileJava
            """;

        File configFile = createTempYamlFile("map-format.yaml", yamlWithMapFormat);
        PipelineValidator validator = new PipelineValidator();

        // When
        boolean isValid = validator.validate(configFile);

        // Then
        assertTrue(isValid, "Pipeline with map format jobs should pass validation");
    }

    // Helper method to create temporary YAML files for testing
    private File createTempYamlFile(String filename, String content) throws IOException {
        File file = tempDir.resolve(filename).toFile();
        try (Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            writer.write(content);
        }
        return file;
    }
}