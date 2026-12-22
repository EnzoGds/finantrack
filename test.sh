#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
build=$(mktemp -d)
trap 'rm -rf "$build"' EXIT
javac --release 21 -encoding UTF-8 -d "$build" $(find src/main/java src/test/java ! -path '*/web/*' -name '*.java')
java -cp "$build" com.fintrack.FinanTrackTest
