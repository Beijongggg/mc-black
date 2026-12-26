#!/usr/bin/env bash
# Isolated one-client and six-player End battle in a copy of this working tree.
set -euo pipefail
cd "$(dirname "$0")"/../..
mkdir -p "${DRAGON_BUILD:-$PWD/build}"
work=$(mktemp -d "${DRAGON_BUILD:-$PWD/build}/dragon21.XXXXXXXX")
echo "[dragon21] $work"
cp -r build.gradle settings.gradle gradle.properties gradle gradlew src "$work/"
checks="$work/src/client/java/dev/beijong/mcblack"
mkdir -p "$checks"
cp tools/dragon21/DragonCheck.java "$checks/"
sed 's/package dev.beijong.mcblack.checks;/package dev.beijong.mcblack;/' tools/flight8/ScriptCrew.java > "$checks/ScriptCrew.java"
cd "$work"
jq '.entrypoints["fabric-client-gametest"] = ["dev.beijong.mcblack.DragonCheck"]' src/main/resources/fabric.mod.json > check.json
mv check.json src/main/resources/fabric.mod.json
echo 'loom.runs.client.vmArg("-Dfabric.client.gametest")' >> build.gradle
./gradlew --console=plain runClient "$@" 2>&1 | tee dragon21.log
grep -F '[dragon21] PASS' dragon21.log
