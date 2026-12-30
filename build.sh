#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build
find src -name '*.java' > /tmp/opencode/openworld-sources.txt
javac -encoding UTF-8 -d build @/tmp/opencode/openworld-sources.txt
echo "Build complete: build/"
