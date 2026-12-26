#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"/../..
out=${1:-build/preview/airframe}
mkdir -p "$out"
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
src=src/main/java/dev/beijong/mcblack
javac -sourcepath src/main/java -encoding UTF-8 -d "$classes" "$src"/{Airframe,Flight,Instruments}.java tools/airframe/*.java
java -Djava.awt.headless=true -cp "$classes" preview.Plan "$out/assembly.png"
java -Djava.awt.headless=true -cp "$classes" preview.Preview film |
    ffmpeg -nostdin -hide_banner -loglevel error -y -f rawvideo -pixel_format rgb24 \
        -video_size 1280x720 -framerate 30 -i pipe:0 -an -c:v libx264 -preset veryfast \
        -threads 3 -crf 18 -pix_fmt yuv420p -movflags +faststart "$out/airframe.mp4"
ffmpeg -nostdin -hide_banner -loglevel error -y -i "$out/airframe.mp4" \
    -vf "select='eq(n,54)+eq(n,141)+eq(n,240)+eq(n,303)+eq(n,361)+eq(n,417)+eq(n,480)+eq(n,540)+eq(n,600)',scale=640:360,tile=3x3" \
    -frames:v 1 -update 1 "$out/views.png"
