#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
mkdir -p build /tmp/opencode assets
find src -name '*.java' > /tmp/opencode/openworld-sources.txt
javac --release 17 -encoding UTF-8 -J-Xmx256m -J-XX:+UseSerialGC -d build @/tmp/opencode/openworld-sources.txt
mkdir -p build/assets
cp assets/banner.png assets/icon-256.png assets/openworld.ico build/assets/
echo "Build complete: build/ (Java 17 bytecode + assets)"
