#!/usr/bin/env bash
# Isolated one-client and six-player End gate and dragon flight in a copy of this working tree.
set -euo pipefail
cd "$(dirname "$0")"/../..
mkdir -p build
work=$(mktemp -d "$PWD/build/end16.XXXXXXXX")
echo "[end16] $work"
cp -r build.gradle settings.gradle gradle.properties gradle gradlew src "$work/"
checks="$work/src/client/java/dev/beijong/mcblack"
mkdir -p "$checks"
cp tools/end16/EndCheck.java tools/gates/GateBoarding.java "$checks/"
sed 's/package dev.beijong.mcblack.checks;/package dev.beijong.mcblack;/' tools/flight8/ScriptCrew.java > "$checks/ScriptCrew.java"
cd "$work"
jq '.entrypoints["fabric-client-gametest"] = ["dev.beijong.mcblack.EndCheck"]' src/main/resources/fabric.mod.json > check.json
mv check.json src/main/resources/fabric.mod.json
echo 'loom.runs.client.vmArg("-Dfabric.client.gametest")' >> build.gradle
./gradlew --console=plain runClient "$@" 2>&1 | tee end16.log
grep -F '[end16] PASS' end16.log
