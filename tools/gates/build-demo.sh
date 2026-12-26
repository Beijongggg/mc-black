#!/usr/bin/env bash
# Build the isolated singleplayer fixture. Do not add its commands to the production mod.
set -euo pipefail
cd "$(dirname "$0")/../.."
root=$PWD
base=${GATE_BUILD_REF:-HEAD}
if [[ -z ${GATE_BUILD_REF:-} ]] && ! git cat-file -e HEAD:build.gradle 2>/dev/null; then
    base=ticket/8
fi
work=$(mktemp -d "${TMPDIR:-/tmp}/mcblack-gates.XXXXXXXX")
echo "Gate demo workspace: $work"
git archive "$base" -- build.gradle settings.gradle gradle.properties gradle gradlew src/main/resources/fabric.mod.json |
    tar -x -C "$work"
cd "$work"
pkg=dev/beijong/mcblack
mkdir -p "src/main/java/$pkg" "src/test/java/$pkg"
cp "$root/src/main/java/$pkg"/Gate{Scene,Show,Sync,Vista}.java "$root/tools/gates/GateDemo.java" "src/main/java/$pkg/"
cp "$root/src/test/java/$pkg/"Gate{Scene,Vista}Test.java "src/test/java/$pkg/"
# Keep the fixture independent of the flight mod's entrypoints, mixins and client classes.
manifest=src/main/resources/fabric.mod.json
jq '{schemaVersion,id,version,environment,depends, name:"黑雾逃生 · 巨门单人预演",
    entrypoints:{main:["dev.beijong.mcblack.GateSync","dev.beijong.mcblack.GateDemo"],
                 client:["dev.beijong.mcblack.GateClient"]}}' "$manifest" > demo.json
mv demo.json "$manifest"
mkdir -p "src/client/java/$pkg"
cp "$root/src/client/java/$pkg/GateClient.java" "src/client/java/$pkg/"
if [[ ${1:-} == capture ]]; then
    shift
    cp "$root/tools/gates/GateCapture.java" "src/client/java/$pkg/"
    jq '.entrypoints["fabric-client-gametest"] = ["dev.beijong.mcblack.GateCapture"]' "$manifest" > capture.json
    mv capture.json "$manifest"
    echo 'loom.runs.client.vmArg("-Dfabric.client.gametest")' >> build.gradle
    ./gradlew --console=plain runClient "$@"
else
    ./gradlew --console=plain build "$@"
    echo "Demo jars: $work/build/libs/"
fi
