#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
./build.sh
mkdir -p build-test
javac -encoding UTF-8 -cp build -d build-test tests/*.java
java -cp build:build-test openworld.test.OpenWorldTest
