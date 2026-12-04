#!/usr/bin/env bash
# Compiles main and test sources into ./out (needs a JDK, version 17 or newer).
set -euo pipefail
cd "$(dirname "$0")/.."

if ! command -v javac >/dev/null 2>&1; then
  echo "ERROR: javac not found. Install a JDK 17 or 21 (a JRE is not enough)." >&2
  exit 1
fi

rm -rf out
mkdir -p out/main out/test
javac --release 17 -Xlint:all -d out/main $(find src/main/java -name '*.java')
javac --release 17 -Xlint:all -cp out/main -d out/test $(find src/test/java -name '*.java')
echo "Build OK -> out/"
