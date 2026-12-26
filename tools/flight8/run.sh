#!/usr/bin/env bash
# Run the client test against one committed mod revision, outside the working tree.
set -euo pipefail
here=$(cd "$(dirname "$0")" && pwd)
cd "$here/../.."
# This branch also carries independent checks. Pin the corresponding integrated gameplay by default.
target=38d2fef4a83af2770aef84a5a9074b813caecfcb
if (( $# )) && [[ $1 != -* ]]; then target=$1; shift; fi
revision=$(git rev-parse --verify "$target^{commit}")
git cat-file -e "$revision:gradlew"
work=$(mktemp -d "${TMPDIR:-/tmp}/flight8.XXXXXXXX")
printf 'Flight8: %s in %s\n' "$revision" "$work"
git archive "$revision" -- build.gradle settings.gradle gradle.properties gradle gradlew src | tar -x -C "$work"
cd "$work"
mkdir -p src/client/java/dev/beijong/mcblack/checks
cp "$here"/*.java src/client/java/dev/beijong/mcblack/checks/
jq '.entrypoints["fabric-client-gametest"] = ["dev.beijong.mcblack.checks.FlightCheck"]' src/main/resources/fabric.mod.json > check.json
mv check.json src/main/resources/fabric.mod.json
echo 'loom.runs.client.vmArg("-Dfabric.client.gametest")' >> build.gradle
./gradlew --console=plain runClient "$@" 2>&1 | tee flight8.log
grep -F '[flight8] PASS' flight8.log
if grep -E 'moved too quickly|moved wrongly' flight8.log; then
    echo 'Unexpected player movement correction' >&2
    exit 1
fi
