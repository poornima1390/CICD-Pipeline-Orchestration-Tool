#!/bin/bash

setup() {
    TEST_DIR="$(cd "$(dirname "$BATS_TEST_FILENAME")" >/dev/null 2>&1 && pwd)"
    PROJECT_ROOT="$(cd "$TEST_DIR/.." && pwd)"
    APP_DIR="$PROJECT_ROOT/app"
    
    JAR_FILE="$APP_DIR/build/libs/app-1.0.0.jar"
    
    if [[ ! -f "$JAR_FILE" ]]; then
        echo "Building application..."
        cd "$APP_DIR"
        ./gradlew clean build
    fi
    
    TEST_TEMP_DIR="$(mktemp -d)"
    cd "$TEST_TEMP_DIR"
}

teardown() {
    if [[ -n "$TEST_TEMP_DIR" && -d "$TEST_TEMP_DIR" ]]; then
        rm -rf "$TEST_TEMP_DIR"
    fi
}

run_cli() {
    local jar_file="$(cd "$(dirname "$BATS_TEST_FILENAME")/.." && pwd)/app/build/libs/app-1.0.0.jar"
    run java -jar "$jar_file" "$@"
}
