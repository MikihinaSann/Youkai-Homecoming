#!/bin/bash
# Fast standalone compile check that does not take the Gradle lock (safe to run from several shells at once).
# usage: tools/javac-check.sh [outdir]      (run `./gradlew writeJavacArgs` once first)
# Prints javac output; filter it to your own files with grep.
cd "$(dirname "$0")/.." || exit 1
OUT=${1:-build/javac-out}
rm -rf "$OUT"; mkdir -p "$OUT"
find src/main/java -name '*.java' > "$OUT/sources.txt"
javac @build/javac.args -d "$OUT" @"$OUT/sources.txt" 2>&1
