#!/usr/bin/env bash
# Exercise a committed mod build in a disposable integrated world.
set -euo pipefail
cd "$(dirname "$0")/../.."
revision=$(git rev-parse --verify "${1:-HEAD}^{commit}")
case "${2:-campaign}" in
    campaign) retreat=false ;;
    retreat) retreat=true ;;
    *) echo "usage: $0 [commit] [campaign|retreat]" >&2; exit 2 ;;
esac
mkdir -p build
work=$(mktemp -d "$PWD/build/campaign21.XXXXXXXX")
echo "[campaign21] $revision $work"
git archive "$revision" -- build.gradle settings.gradle gradle.properties gradle gradlew src | tar -x -C "$work"
checks="$work/src/client/java/dev/beijong/mcblack"
cp tools/campaign21/CampaignCheck.java tools/gates/GateBoarding.java "$checks/"
sed 's/package dev.beijong.mcblack.checks;/package dev.beijong.mcblack;/' tools/flight8/ScriptCrew.java > "$checks/ScriptCrew.java"
cd "$work"
jq '.entrypoints["fabric-client-gametest"] = ["dev.beijong.mcblack.CampaignCheck"]' src/main/resources/fabric.mod.json > check.json
mv check.json src/main/resources/fabric.mod.json
echo 'loom.runs.client.vmArgs("-Dfabric.client.gametest", "-Dmcblack.retreat='"$retreat"'", "-XX:ActiveProcessorCount=2", "-Xmx1500M")' >> build.gradle
./gradlew --offline --max-workers=2 --console=plain runClient -x downloadAssets 2>&1 | tee campaign21.log
grep -F '[campaign21] PASS' campaign21.log
