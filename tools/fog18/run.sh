#!/usr/bin/env bash
# Run in a disposable Loom project. No local world or game entry point is modified.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
cd "$here/../.."
revision=$(git rev-parse --verify "${1:-HEAD}^{commit}")
work=$(mktemp -d "${TMPDIR:-/tmp}/fog18.XXXXXXXX")
printf 'Fog18 %s in %s\n' "$revision" "$work"
git archive "$revision" -- build.gradle settings.gradle gradle.properties gradle gradlew src | tar -x -C "$work"
if [[ -n "${SITE_REV:-}" ]]; then
    git archive "$SITE_REV" -- src/main/java/dev/beijong/mcblack/SupplySite.java | tar -x -C "$work"
    git rev-parse --verify "${SITE_REV}^{commit}" > "$work/site-revision"
fi
cd "$work"
mkdir -p src/client/java/dev/beijong/mcblack/checks
cp "$here"/FogCheck.java src/client/java/dev/beijong/mcblack/checks/
if [[ -e src/main/java/dev/beijong/mcblack/SupplySite.java ]]; then
    cp "$here"/SiteCheck.java src/client/java/dev/beijong/mcblack/checks/
    jq '.entrypoints["fabric-client-gametest"] = ["dev.beijong.mcblack.checks.SiteCheck", "dev.beijong.mcblack.checks.FogCheck"]' src/main/resources/fabric.mod.json > check.json
else
    jq '.entrypoints["fabric-client-gametest"] = ["dev.beijong.mcblack.checks.FogCheck"]' src/main/resources/fabric.mod.json > check.json
fi
mv check.json src/main/resources/fabric.mod.json
echo 'loom.runs.client.vmArgs("-Dfabric.client.gametest", "-XX:ActiveProcessorCount=3", "-Xmx2G")' >> build.gradle
./gradlew --console=plain --offline --max-workers=2 runClient -x downloadAssets 2>&1 | tee fog18.log
grep -F '[fog18] PASS' fog18.log
