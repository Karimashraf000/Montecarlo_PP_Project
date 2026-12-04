#!/usr/bin/env bash
# Builds and runs all tests. Exit code 0 = all passed.
set -euo pipefail
cd "$(dirname "$0")/.."
bash ./scripts/build.sh
java -cp out/main:out/test pi.TestRunner
