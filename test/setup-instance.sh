#!/usr/bin/env bash
# Build the test helper and lay out a THROWAWAY server instance for the port.
# Never the live server: own folder, port 25599, flat world, offline mode.
# Libraries come from a junction to phc-server/libraries (the horse test
# server, same NeoForge 26.1.2.109), not from the live server.
#
#   bash test/setup-instance.sh <instance-dir> [--full-pack]
#   --full-pack also copies every jar in the live server's mods/ (read-only copy)
set -eu
HERE="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
INST="$1"; FULL="${2:-}"
SRV="/c/Users/Isabel/26.1.2-neoforge-server"
LIBS="/c/Users/Isabel/phc-server/libraries"
NEO="26.1.2.109"
PORT_JAR="$(ls "$HERE"/build/door_knocker-neoforge-26.1.2-*.jar | head -1)"

# helper jar
HB="$HERE/test/helper/build"; rm -rf "$HB"; mkdir -p "$HB/classes"
CP=""
while IFS= read -r j; do CP="$CP$(cygpath -w "$j");"; done \
  < <(find "$SRV/libraries" -name '*.jar' | grep -v '26\.1\.2\.106' | grep -v 'minecraft-server-patched' | sort)
CP="$CP$(cygpath -w "$SRV/libraries/net/neoforged/minecraft-server-patched/$NEO/minecraft-server-patched-$NEO.jar");"
javac -classpath "$CP" --release 25 -nowarn -d "$(cygpath -w "$HB/classes")" "$(cygpath -w "$HERE/test/helper/src/main/java/dktest/DkTest.java")"
cp -r "$HERE/test/helper/src/main/resources/META-INF" "$HB/classes/"
( cd "$HB/classes" && jar --create --file "$(cygpath -w "$HB/dktest.jar")" . )

mkdir -p "$INST/mods" "$INST/config"
[ -e "$INST/libraries" ] || powershell -NoProfile -Command "New-Item -ItemType Junction -Path '$(cygpath -w "$INST/libraries")' -Target '$(cygpath -w "$LIBS")'" > /dev/null
echo "eula=true" > "$INST/eula.txt"
cat > "$INST/server.properties" <<'EOF'
server-port=25599
query.port=25599
enable-query=false
enable-rcon=false
management-server-port=0
online-mode=false
level-type=minecraft\:flat
spawn-monsters=false
simulation-distance=4
view-distance=4
max-tick-time=-1
pause-when-empty-seconds=0
motd=door knocker port test (throwaway)
EOF
printf -- '-Xms1G\n-Xmx3G\n' > "$INST/user_jvm_args.txt"
: > "$INST/cmd.in"
rm -f "$INST"/mods/*.jar
if [ "$FULL" = "--full-pack" ]; then
  cp "$SRV"/mods/*.jar "$INST/mods/"
  rm -f "$INST"/mods/door_knocker*.jar
fi
cp "$PORT_JAR" "$INST/mods/"
cp "$HB/dktest.jar" "$INST/mods/"
echo "instance ready: $INST ($(ls "$INST/mods" | wc -l) jars)"
