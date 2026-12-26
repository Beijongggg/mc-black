#!/usr/bin/env bash
# Isolated one-client and six-player Nether transit in a copy of this working tree.
set -euo pipefail
cd "$(dirname "$0")"/../..
mkdir -p build
work=$(mktemp -d "$PWD/build/gate10.XXXXXXXX")
echo "[gate10] $work"
cp -r build.gradle settings.gradle gradle.properties gradle gradlew src "$work/"
checks="$work/src/client/java/dev/beijong/mcblack"
mkdir -p "$checks"
cp tools/gate10/TransitCheck.java "$checks/"
sed 's/package dev.beijong.mcblack.checks;/package dev.beijong.mcblack;/' tools/flight8/ScriptCrew.java > "$checks/ScriptCrew.java"
cd "$work"
jq '.entrypoints["fabric-client-gametest"] = ["dev.beijong.mcblack.TransitCheck"]' src/main/resources/fabric.mod.json > check.json
mv check.json src/main/resources/fabric.mod.json
echo 'loom.runs.client.vmArg("-Dfabric.client.gametest")' >> build.gradle
./gradlew --console=plain runClient "$@" 2>&1 | tee gate10.log
grep -F '[gate10] PASS' gate10.log
