#!/usr/bin/env bash
# Compile and run the launcher's pure-Java tests.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")" && pwd)"

if [ -n "${JAVA_HOME:-}" ] && [ -x "$JAVA_HOME/bin/javac" ]; then
    JAVAC="$JAVA_HOME/bin/javac"
    JAVA="$JAVA_HOME/bin/java"
else
    JAVAC="javac"
    JAVA="java"
fi
command -v "$JAVAC" >/dev/null 2>&1 || { echo "javac not found; set JAVA_HOME to a JDK 17+" >&2; exit 2; }

PKG="io/github/endafk/tvlauncher"
CLASS_PKG="io.github.endafk.tvlauncher"

rm -rf "$ROOT/build/test-classes"
mkdir -p "$ROOT/build/test-classes"

"$JAVAC" -encoding UTF-8 -d "$ROOT/build/test-classes" \
    "$ROOT/src/$PKG/TimeGreeting.java" \
    "$ROOT/src/$PKG/WheelIndex.java" \
    "$ROOT/src/$PKG/Palette.java" \
    "$ROOT/test/$PKG/TimeGreetingTest.java" \
    "$ROOT/test/$PKG/WheelIndexTest.java" \
    "$ROOT/test/$PKG/PaletteTest.java"

"$JAVA" -cp "$ROOT/build/test-classes" "$CLASS_PKG.TimeGreetingTest"
"$JAVA" -cp "$ROOT/build/test-classes" "$CLASS_PKG.WheelIndexTest"
"$JAVA" -cp "$ROOT/build/test-classes" "$CLASS_PKG.PaletteTest"
