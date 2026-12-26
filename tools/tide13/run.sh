#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
revision=$(git rev-parse --verify "${1:-HEAD}^{commit}")
work=$(mktemp -d "${TMPDIR:-/tmp}/tide13.XXXXXXXX")
echo "Tide13 $revision in $work"
git archive "$revision" -- build.gradle settings.gradle gradle.properties gradle gradlew src | tar -x -C "$work"
cp tools/tide13/TideCheck.java "$work/src/client/java/dev/beijong/mcblack/"
cd "$work"
jq '.entrypoints["fabric-client-gametest"] = ["dev.beijong.mcblack.TideCheck"]' src/main/resources/fabric.mod.json > check.json
mv check.json src/main/resources/fabric.mod.json
echo 'loom.runs.client.vmArgs("-Dfabric.client.gametest", "-XX:ActiveProcessorCount=2", "-Xmx1500M")' >> build.gradle
./gradlew --offline --console=plain --max-workers=2 runClient -x downloadAssets 2>&1 | tee tide13.log
grep -F '[tide13] PASS' tide13.log
