#!/bin/bash

# Do NOT load setup again — already loaded in the .bats file.

setup_git_repo() {
    git init --initial-branch=main --quiet
    git config user.email "test@example.com"
    git config user.name "Test User"
    mkdir -p .pipelines

    git add .
    git commit -m "Initial commit" --allow-empty --quiet
}

create_pipeline_file() {
    local file_path="$1"
    local content="$2"
    mkdir -p "$(dirname "$file_path")"
    cat > "$file_path" << EOF
$content
EOF
}

assert_success() {
    [ "$status" -eq 0 ]
}

assert_failure() {
    [ "$status" -ne 0 ]
}

assert_output_contains() {
    local expected="$1"
    [[ "$output" == *"$expected"* ]]
}

assert_stderr_contains() {
    local expected="$1"
    [[ "$stderr" == *"$expected"* ]]
}
