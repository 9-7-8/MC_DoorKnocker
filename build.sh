#!/usr/bin/env bash
# Build the unofficial NeoForge 26.1.2 port of Door Knocker the magistufix /
# voidpouch way: plain javac against the server's own libraries/, no Gradle.
# 26.x is unobfuscated, so compiling against the patched server jar is enough;
# every class in this mod is common code (no client classes).
#
#   bash build.sh                 compile and jar -> build/door_knocker-<v>.jar
#   bash build.sh --compile-only
set -eu

HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SRV="/c/Users/Isabel/26.1.2-neoforge-server"
NEO="26.1.2.109"
SERVER_JAR="$SRV/libraries/net/neoforged/minecraft-server-patched/$NEO/minecraft-server-patched-$NEO.jar"
OUT="$HERE/build/classes"

VERSION="$(sed -n 's/^version *= *"\(.*\)"/\1/p' "$HERE/src/main/resources/META-INF/neoforge.mods.toml" | head -1)"
[ -n "$VERSION" ] || { echo "cannot read version from neoforge.mods.toml"; exit 1; }
JAR="$HERE/build/door_knocker-neoforge-26.1.2-$VERSION.jar"
echo "door_knocker $VERSION"

[ -f "$SERVER_JAR" ] || { echo "MISSING patched server jar: $SERVER_JAR"; exit 1; }

# Only the NeoForge build the server runs: libraries/ also holds 26.1.2.106,
# and javac takes the first match on the classpath (sorted order puts .106 first).
CP=""
while IFS= read -r j; do
  CP="$CP$(cygpath -w "$j");"
done < <(find "$SRV/libraries" -name '*.jar' | grep -v '26\.1\.2\.106' | grep -v 'minecraft-server-patched' | sort)
CP="$CP$(cygpath -w "$SERVER_JAR");"

rm -rf "$OUT"; mkdir -p "$OUT"
: > "$HERE/build/sources.txt"
while IFS= read -r src; do cygpath -w "$src" >> "$HERE/build/sources.txt"; done \
  < <(find "$HERE/src/main/java" -name '*.java' | sort)
echo "compiling $(wc -l < "$HERE/build/sources.txt") source file(s)"
javac -classpath "$CP" --release 25 -d "$(cygpath -w "$OUT")" -nowarn -Xlint:-options \
  @"$(cygpath -w "$HERE/build/sources.txt")"
echo "compiled OK"
[ "${1:-}" = "--compile-only" ] && exit 0

( cd "$HERE/src/main/resources" && find . -type f -print0 | while IFS= read -r -d '' f; do
    mkdir -p "$OUT/$(dirname "$f")"; cp "$f" "$OUT/$f"
  done )
rm -f "$JAR"
( cd "$OUT" && jar --create --file "$(cygpath -w "$JAR")" . )
for m in META-INF/neoforge.mods.toml META-INF/LICENSE-door_knocker.txt assets/door_knocker/sounds.json; do
  unzip -l "$JAR" | grep -q "$m" || { echo "MISSING $m in jar"; exit 1; }
done
echo "wrote $JAR  ($(du -h "$JAR" | cut -f1))"
