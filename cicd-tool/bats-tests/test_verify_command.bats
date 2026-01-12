#!/usr/bin/env bats

load setup
load test_helper

# Valid pipeline YAML content
VALID_PIPELINE=$(cat <<-END
pipeline:
  name: test-pipeline
  description: Test pipeline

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
END
)

# Invalid pipeline YAML content (missing jobs)
INVALID_PIPELINE=$(cat <<-END
pipeline:
  name: invalid-pipeline

stages: []
END
)

# Pipeline with circular dependencies
CIRCULAR_PIPELINE=$(cat <<-END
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
END
)

@test "verify command with valid pipeline file" {
    setup_git_repo
    create_pipeline_file ".pipelines/pipeline.yaml" "$VALID_PIPELINE"
    
    run_cli verify .pipelines/pipeline.yaml
    
    assert_success
    assert_output_contains "Pipeline configuration is valid"
}

@test "verify command with invalid pipeline file" {
    setup_git_repo
    create_pipeline_file ".pipelines/invalid.yaml" "$INVALID_PIPELINE"
    
    run_cli verify .pipelines/invalid.yaml
    
    assert_failure
    assert_output_contains "must define at least one job"
}

@test "verify command with circular dependencies" {
    setup_git_repo
    create_pipeline_file ".pipelines/circular.yaml" "$CIRCULAR_PIPELINE"
    
    run_cli verify .pipelines/circular.yaml
    
    assert_failure
    assert_output_contains "circular dependency"
}

@test "verify command with default file path" {
    setup_git_repo
    create_pipeline_file ".pipelines/pipeline.yaml" "$VALID_PIPELINE"
    
    run_cli verify
    
    assert_success
    assert_output_contains "Pipeline configuration is valid"
}



@test "verify command with directory containing duplicate pipeline names" {
    setup_git_repo
    create_pipeline_file ".pipelines/pipeline1.yaml" "$VALID_PIPELINE"
    create_pipeline_file ".pipelines/pipeline2.yaml" "$VALID_PIPELINE"  # Same name
    
    run_cli verify .pipelines/
    
    assert_failure
    assert_output_contains "Duplicate pipeline name"
}

@test "verify command with directory containing mixed valid and invalid files" {
    setup_git_repo
    create_pipeline_file ".pipelines/valid.yaml" "$VALID_PIPELINE"
    create_pipeline_file ".pipelines/invalid.yaml" "$INVALID_PIPELINE"
    
    run_cli verify .pipelines/
    
    assert_failure
}

@test "verify command with non-existent file" {
    setup_git_repo
    
    run_cli verify .pipelines/nonexistent.yaml
    
    assert_failure
}

@test "verify command with non-existent directory" {
    setup_git_repo
    
    run_cli verify .nonexistent-directory/
    
    assert_failure
}

@test "verify command outside git repository" {
    # Create a non-git directory
    mkdir -p non-git-dir
    cd non-git-dir
    create_pipeline_file "pipeline.yaml" "$VALID_PIPELINE"
    
    run_cli verify pipeline.yaml
    
    # This should work even outside git repo according to requirements
    assert_success
}

@test "verify command with malformed YAML" {
    setup_git_repo
    create_pipeline_file ".pipelines/bad.yaml" "invalid: yaml: ["
    
    run_cli verify .pipelines/bad.yaml
    
    assert_failure
}

@test "verify command with job using list format" {
    setup_git_repo
    local list_format_pipeline=$(cat <<-END
pipeline:
  name: list-format-pipeline

stages:
  - build

compile:
  - stage: build
  - image: gradle:jdk21
  - script:
    - gradle clean
    - gradle build
END
)
    create_pipeline_file ".pipelines/list-format.yaml" "$list_format_pipeline"
    
    run_cli verify .pipelines/list-format.yaml
    
    assert_success
    assert_output_contains "Pipeline configuration is valid"
}

@test "verify command detects empty stages" {
    setup_git_repo
    local empty_stage_pipeline=$(cat <<-END
pipeline:
  name: empty-stage-pipeline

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
END
)
    create_pipeline_file ".pipelines/empty-stage.yaml" "$empty_stage_pipeline"
    
    run_cli verify .pipelines/empty-stage.yaml
    
    assert_failure
    assert_output_contains "has no jobs assigned"
}

@test "verify command validates job dependencies" {
    setup_git_repo
    local invalid_deps_pipeline=$(cat <<-END
pipeline:
  name: invalid-deps-pipeline

stages:
  - test

test-job:
  stage: test
  image: gradle:jdk21
  needs: [nonexistent-job]  # Job doesn't exist
  script: echo "test"
END
)
    create_pipeline_file ".pipelines/invalid-deps.yaml" "$invalid_deps_pipeline"
    
    run_cli verify .pipelines/invalid-deps.yaml
    
    assert_failure
    assert_output_contains "needs undefined job"
}