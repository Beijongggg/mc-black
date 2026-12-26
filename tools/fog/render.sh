#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/../.."
out="${1:-build/rehearsal/black-tide.mp4}"
mkdir -p build/rehearsal/classes "$(dirname "$out")"
javac -encoding UTF-8 -d build/rehearsal/classes \
  src/main/java/dev/beijong/mcblack/{Airframe,Flight,BlackTide,FogField,FogMesh}.java tools/fog/*.java
java -Xmx512m -XX:ActiveProcessorCount=3 -Djava.awt.headless=true \
  -cp build/rehearsal/classes dev.beijong.mcblack.Film |
  ffmpeg -v error -y -f rawvideo -pixel_format rgb24 -video_size 1440x810 -framerate 20 -i - \
    -an -c:v libx264 -threads 3 -preset fast -crf 16 -pix_fmt yuv420p -movflags +faststart "$out"
frames=$(ffprobe -v error -select_streams v:0 -show_entries stream=nb_frames -of csv=p=0 "$out")
[[ "$frames" == 360 ]] || { echo "Expected 360 frames. Got $frames." >&2; exit 1; }
echo "$out"
