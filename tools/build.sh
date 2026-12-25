#!/usr/bin/env bash
# Build and test with the JDK alone. No Gradle, no Maven, no downloads.
# JAVA_HOME may point at the JetBrains Runtime that ships with IntelliJ IDEA CE.
set -euo pipefail
cd "$(dirname "$0")/.."

# macOS ships a /usr/bin/javac stub that exists but fails, so each candidate is
# tried rather than trusted.
BIN=""
for cand in "${JAVA_HOME:-}/bin" \
            "$(command -v javac >/dev/null 2>&1 && dirname "$(command -v javac)")" \
            "/Applications/IntelliJ IDEA CE.app/Contents/jbr/Contents/Home/bin"; do
  [ -n "$cand" ] || continue
  if [ -x "$cand/javac" ] && "$cand/javac" -version >/dev/null 2>&1; then BIN="$cand"; break; fi
done
if [ -z "$BIN" ]; then
  echo "No working JDK found. Set JAVA_HOME, or install IntelliJ IDEA CE." >&2; exit 1
fi
echo "using $("$BIN/javac" -version 2>&1) at $BIN"

rm -rf out && mkdir -p out/classes out/test
"$BIN/javac" -Xlint:all -d out/classes $(find src/main/java -name '*.java')
"$BIN/javac" -Xlint:all -cp out/classes -d out/test $(find src/test/java -name '*.java')

echo "== tests =="
"$BIN/java" -cp out/classes:out/test rotationrush.SimTest

# The JetBrains Runtime ships javac but no jar tool, and a jar is just a zip
# with a manifest, so build it with zip rather than demand a second JDK.
mkdir -p out/classes/META-INF
printf 'Manifest-Version: 1.0\nMain-Class: rotationrush.RotationRush\n\n' \
  > out/classes/META-INF/MANIFEST.MF
(cd out/classes && zip -q -r -X ../rotation-rush.jar META-INF rotationrush)
echo "== built out/rotation-rush.jar =="
echo "run it with:  java -jar out/rotation-rush.jar"
