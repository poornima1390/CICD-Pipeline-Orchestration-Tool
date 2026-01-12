#!/bin/bash

set -e

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
PROJECT_ROOT="$(cd "$SCRIPT_DIR/.." && pwd)"

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo -e "${YELLOW}Running BATS integration tests...${NC}"

# Build the application first
echo -e "${YELLOW}Building application...${NC}"
cd "$PROJECT_ROOT"
./gradlew clean build

if [[ $? -ne 0 ]]; then
    echo -e "${RED}Build failed!${NC}"
    exit 1
fi

# Verify JAR exists
JAR_FILE="$PROJECT_ROOT/app/build/libs/app-1.0.0.jar"
if [[ ! -f "$JAR_FILE" ]]; then
    echo -e "${RED}ERROR: JAR file not found at $JAR_FILE${NC}"
    exit 1
fi

echo -e "${GREEN}JAR file found: $JAR_FILE${NC}"

# Run BATS tests
cd "$SCRIPT_DIR"

if ! command -v bats >/dev/null 2>&1; then
    echo -e "${RED}BATS not found. Please install bats-core:${NC}"
    echo "  brew install bats-core"
    echo "  or"
    echo "  npm install -g bats"
    exit 1
fi

# Test files to run
TEST_FILES=(
    "test_verify_command.bats"
    "test_dryrun_command.bats"
)

# Track overall success
ALL_TESTS_PASSED=true

for test_file in "${TEST_FILES[@]}"; do
    if [[ ! -f "$test_file" ]]; then
        echo -e "${YELLOW}Warning: Test file $test_file not found, skipping...${NC}"
        continue
    fi
    
    echo -e "\n${YELLOW}=== Running $test_file ===${NC}"
    if bats "$test_file"; then
        echo -e "${GREEN}✓ $test_file passed${NC}"
    else
        echo -e "${RED}✗ $test_file failed${NC}"
        ALL_TESTS_PASSED=false
    fi
done

# Final summary
echo -e "\n${YELLOW}=== Test Summary ===${NC}"
if $ALL_TESTS_PASSED; then
    echo -e "${GREEN}All BATS tests passed! ✅${NC}"
    exit 0
else
    echo -e "${RED}Some tests failed! ❌${NC}"
    exit 1
fi