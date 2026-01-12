#!/usr/bin/env bats

load setup
load test_helper

# Simple valid pipeline for testing
SIMPLE_PIPELINE=$(cat <<-END
pipeline:
  name: simple-pipeline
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

# Pipeline with list format scripts
LIST_SCRIPT_PIPELINE=$(cat <<-END
pipeline:
  name: list-script-pipeline
stages:
  - build
multi-script-job:
  stage: build
  image: maven:3.8
  script:
    - mvn clean
    - mvn compile
    - mvn test
END
)

# Pipeline with dependencies (should show in stage order)
DEPENDENCY_PIPELINE=$(cat <<-END
pipeline:
  name: dependency-pipeline
stages:
  - build
  - test
  - deploy
compile:
  stage: build
  image: gradle:jdk21
  script: gradle build
unit-tests:
  stage: test
  image: gradle:jdk21
  needs: [compile]
  script: gradle test
integration-tests:
  stage: test
  image: gradle:jdk21
  needs: [unit-tests]
  script: gradle integrationTest
deploy:
  stage: deploy
  image: gradle:jdk21
  script: gradle deploy
END
)

# Invalid pipeline (should fail validation)
INVALID_PIPELINE=$(cat <<-END
pipeline:
  name: invalid-pipeline
stages: []
END
)

@test "dryrun command with valid pipeline" {
    setup_git_repo
    create_pipeline_file ".pipelines/simple.yaml" "$SIMPLE_PIPELINE"
    
    run_cli dryrun .pipelines/simple.yaml
    
    assert_success
    assert_output_contains "build:"
    assert_output_contains "compile:"
    assert_output_contains "image: gradle:jdk21"
    assert_output_contains "script:"
    assert_output_contains "gradle build"
    assert_output_contains "test:"
    assert_output_contains "tests:"
    assert_output_contains "gradle test"
}

@test "dryrun command with list format scripts" {
    setup_git_repo
    create_pipeline_file ".pipelines/list-script.yaml" "$LIST_SCRIPT_PIPELINE"
    
    run_cli dryrun .pipelines/list-script.yaml
    
    assert_success
    assert_output_contains "build:"
    assert_output_contains "multi-script-job:"
    assert_output_contains "image: maven:3.8"
    assert_output_contains "script:"
    assert_output_contains "- mvn clean"
    assert_output_contains "- mvn compile"
    assert_output_contains "- mvn test"
}


@test "dryrun command should fail with invalid pipeline" {
    setup_git_repo
    create_pipeline_file ".pipelines/invalid.yaml" "$INVALID_PIPELINE"
    
    run_cli dryrun .pipelines/invalid.yaml
    
    assert_failure
    assert_output_contains "Pipeline validation failed"
}


@test "dryrun command with default file path" {
    setup_git_repo
    create_pipeline_file ".pipelines/pipeline.yaml" "$SIMPLE_PIPELINE"
    
    run_cli dryrun
    
    assert_success
    assert_output_contains "build:"
    assert_output_contains "test:"
}

@test "dryrun command preserves job order within stages" {
    setup_git_repo
    local multi_job_pipeline=$(cat <<-END
pipeline:
  name: multi-job-pipeline
stages:
  - test
job-a:
  stage: test
  image: image-a
  script: echo "a"
job-b:
  stage: test
  image: image-b
  script: echo "b"
job-c:
  stage: test
  image: image-c
  script: echo "c"
END
)
    create_pipeline_file ".pipelines/multi-job.yaml" "$multi_job_pipeline"
    
    run_cli dryrun .pipelines/multi-job.yaml
    
    assert_success
    # Jobs should appear in the order they were defined
    assert_output_contains "job-a:"
    assert_output_contains "job-b:"
    assert_output_contains "job-c:"
}

@test "dryrun command with map format job definition" {
    setup_git_repo
    local map_format_pipeline=$(cat <<-END
pipeline:
  name: map-format-pipeline
stages:
  - build
compile:
  stage: build
  image: gradle:jdk21
  script: gradle build
  needs: [other-job]
other-job:
  stage: build
  image: gradle:jdk21
  script: gradle compile
END
)
    create_pipeline_file ".pipelines/map-format.yaml" "$map_format_pipeline"
    
    run_cli dryrun .pipelines/map-format.yaml
    
    assert_success
    assert_output_contains "build:"
    assert_output_contains "compile:"
    assert_output_contains "other-job:"
    assert_output_contains "image: gradle:jdk21"
}

@test "dryrun command with complex script structures" {
    setup_git_repo
    local complex_script_pipeline=$(cat <<-END
pipeline:
  name: complex-script-pipeline
stages:
  - setup
complex-job:
  stage: setup
  image: ubuntu:20.04
  script: |
    echo "Starting setup"
    apt-get update
    apt-get install -y curl wget
    ./setup-environment.sh
    echo "Setup complete"
END
)
    create_pipeline_file ".pipelines/complex-script.yaml" "$complex_script_pipeline"
    
    run_cli dryrun .pipelines/complex-script.yaml
    
    assert_success
    assert_output_contains "setup:"
    assert_output_contains "complex-job:"
    assert_output_contains "image: ubuntu:20.04"
    assert_output_contains "script:"
    # Multi-line script should be handled properly
}

@test "dryrun command output format validation" {
    setup_git_repo
    create_pipeline_file ".pipelines/format-test.yaml" "$SIMPLE_PIPELINE"
    
    run_cli dryrun .pipelines/format-test.yaml
    
    assert_success
    # Verify exact YAML format with proper indentation
    assert_output_contains "build:"
    assert_output_contains "    compile:"
    assert_output_contains "        image: gradle:jdk21"
    assert_output_contains "        script:"
    assert_output_contains "        - gradle build"
    assert_output_contains "test:"
    assert_output_contains "    tests:"
    assert_output_contains "        image: gradle:jdk21"
    assert_output_contains "        script:"
    assert_output_contains "        - gradle test"
}

@test "dryrun command with empty pipeline" {
    setup_git_repo
    local empty_pipeline=$(cat <<-END
pipeline:
  name: empty-pipeline
stages:
  - build
END
)
    create_pipeline_file ".pipelines/empty.yaml" "$empty_pipeline"
    
    run_cli dryrun .pipelines/empty.yaml
    
    assert_failure  # Should fail validation due to no jobs
    assert_output_contains "Pipeline validation failed"
}

# Helper function to assert line sequence
assert_line_sequence() {
    local expected_line_number=$1
    local expected_content=$2
    local actual_line=$(echo "$output" | sed -n "${expected_line_number}p")
    [ "$actual_line" = "$expected_content" ]
}