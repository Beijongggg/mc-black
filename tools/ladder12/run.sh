#!/usr/bin/env bash
# Isolated one-client ladder and rescue check in a copy of this working tree.
set -euo pipefail
cd "$(dirname "$0")"/../..
mkdir -p build
work=$(mktemp -d "$PWD/build/ladder12.XXXXXXXX")
echo "[ladder12] $work"
cp -r build.gradle settings.gradle gradle.properties gradle gradlew src "$work/"
checks="$work/src/client/java/dev/beijong/mcblack/checks"
mkdir -p "$checks"
cp tools/ladder12/LadderCheck.java "$checks/"
cp tools/flight8/ScriptCrew.java "$checks/"
cd "$work"
jq '.entrypoints["fabric-client-gametest"] = ["dev.beijong.mcblack.checks.LadderCheck"]' src/main/resources/fabric.mod.json > check.json
mv check.json src/main/resources/fabric.mod.json
echo 'loom.runs.client.vmArgs("-Dfabric.client.gametest", "-XX:ActiveProcessorCount=3", "-Xmx1500M")' >> build.gradle
./gradlew --console=plain runClient "$@" 2>&1 | tee ladder12.log
grep -F '[ladder12] PASS' ladder12.log
