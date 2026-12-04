#!/usr/bin/env bash
# Builds (if needed) and starts the program. All arguments are passed to pi.Main.
#   ./scripts/run.sh --help
set -euo pipefail
cd "$(dirname "$0")/.."
[ -d out/main ] || bash ./scripts/build.sh
java -cp out/main pi.Main "$@"
