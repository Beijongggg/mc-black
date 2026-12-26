#!/usr/bin/env bash
# Isolated one-client fuel and supply check in a copy of this working tree.
set -euo pipefail
cd "$(dirname "$0")"/../..
mkdir -p build
work=$(mktemp -d "$PWD/build/fuel11.XXXXXXXX")
echo "[fuel11] $work"
cp -r build.gradle settings.gradle gradle.properties gradle gradlew src "$work/"
checks="$work/src/client/java/dev/beijong/mcblack"
mkdir -p "$checks"
cp tools/fuel11/FuelCheck.java "$checks/"
cd "$work"
jq '.entrypoints["fabric-client-gametest"] = ["dev.beijong.mcblack.FuelCheck"]' src/main/resources/fabric.mod.json > check.json
mv check.json src/main/resources/fabric.mod.json
echo 'loom.runs.client.vmArgs("-Dfabric.client.gametest", "-XX:ActiveProcessorCount=2", "-Xmx1500M")' >> build.gradle
./gradlew --offline --max-workers=2 --console=plain runClient -x downloadAssets "$@" 2>&1 | tee fuel11.log
grep -F '[fuel11] PASS' fuel11.log
