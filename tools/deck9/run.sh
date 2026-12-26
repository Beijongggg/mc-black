#!/usr/bin/env bash
# Isolated one-client deck and cargo check in a copy of this working tree.
set -euo pipefail
cd "$(dirname "$0")"/../..
work=$(mktemp -d "$PWD/build/deck9.XXXXXXXX")
echo "[deck9] $work"
cp -r build.gradle settings.gradle gradle.properties gradle gradlew src "$work/"
checks="$work/src/client/java/dev/beijong/mcblack/checks"
mkdir -p "$checks"
cp tools/deck9/DeckCheck.java "$checks/"
if test -f tools/flight8/ScriptCrew.java; then
    cp tools/flight8/ScriptCrew.java "$checks/"
else
    git show 99944f8:tools/flight8/ScriptCrew.java > "$checks/ScriptCrew.java"
fi
cd "$work"
jq '.entrypoints["fabric-client-gametest"] = ["dev.beijong.mcblack.checks.DeckCheck"]' src/main/resources/fabric.mod.json > check.json
mv check.json src/main/resources/fabric.mod.json
echo 'loom.runs.client.vmArg("-Dfabric.client.gametest")' >> build.gradle
./gradlew --console=plain runClient "$@" 2>&1 | tee deck9.log
grep -F '[deck9] PASS' deck9.log
