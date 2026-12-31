#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
./build.sh
mkdir -p build-test /tmp/opencode
find tests -name '*.java' > /tmp/opencode/openworld-test-sources.txt
javac --release 17 -encoding UTF-8 -J-Xmx256m -J-XX:+UseSerialGC -cp build -d build-test @/tmp/opencode/openworld-test-sources.txt
java -Xmx192m -XX:+UseSerialGC -Djava.io.tmpdir=/tmp/opencode -cp build:build-test openworld.test.OpenWorldTest
if [ -f tests/OpenWorldCoreExtrasTest.java ]; then
  java -Xmx192m -XX:+UseSerialGC -Djava.io.tmpdir=/tmp/opencode -cp build:build-test openworld.test.OpenWorldCoreExtrasTest
fi
