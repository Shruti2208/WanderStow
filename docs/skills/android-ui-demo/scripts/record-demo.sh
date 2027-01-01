#!/usr/bin/env bash
set -euo pipefail

if (( $# < 2 )); then
    echo "Usage: bash $0 EMULATOR_SERIAL OUTPUT.mp4 [WALKTHROUGH_COMMAND [ARG ...]]" >&2
    exit 2
fi

serial=$1
output=$2
shift 2

if [[ $serial != emulator-* || $output != *.mp4 || -e $output || -L $output ]]; then
    echo "Select an emulator and an unused .mp4 output path." >&2
    exit 2
fi

command -v adb >/dev/null
command -v ffmpeg >/dev/null
device=(adb -s "$serial")
"${device[@]}" get-state >/dev/null

work_dir=$(mktemp -d "$(dirname -- "$output")/.wanderstow-demo.XXXXXX")
remote_dir=
recorder=

stop_recorder() {
    if [[ -n $recorder ]]; then
        "${device[@]}" shell "if [ -s '$remote_dir/pid' ]; then kill -INT \$(cat '$remote_dir/pid') 2>/dev/null || true; fi" || true
        wait "$recorder"
        recorder=
    fi
}

cleanup() {
    stop_recorder || true
    if [[ -n $remote_dir ]]; then
        "${device[@]}" shell rm -rf "$remote_dir" >/dev/null || true
    fi
    rm -rf -- "$work_dir"
}

trap cleanup EXIT
trap 'exit 130' INT
trap 'exit 143' TERM

remote_dir=$("${device[@]}" shell mktemp -d /data/local/tmp/wanderstow-demo.XXXXXX)
"${device[@]}" shell -T "echo \$\$ > '$remote_dir/pid'; exec screenrecord --bit-rate 6000000 --time-limit 180 '$remote_dir/take.mp4'" &
recorder=$!
sleep 1
if ! kill -0 "$recorder" 2>/dev/null; then
    echo "Android screen recording failed to start." >&2
    exit 1
fi

if (( $# > 0 )); then
    ANDROID_SERIAL=$serial "$@"
    if ! kill -0 "$recorder" 2>/dev/null; then
        echo "Android stopped recording before the walkthrough finished." >&2
        exit 1
    fi
else
    echo "Recording for up to 3 minutes. Press Enter to finish this take."
    read -r -t 180 || true
fi

stop_recorder
"${device[@]}" pull "$remote_dir/take.mp4" "$work_dir/raw.mp4"
ffmpeg -nostdin -v error -i "$work_dir/raw.mp4" -map 0:v:0 -an \
    -vf 'scale=720:1600:force_original_aspect_ratio=decrease:force_divisible_by=2,pad=720:1600:(ow-iw)/2:(oh-ih)/2,setsar=1,fps=24' \
    -c:v libx264 -crf 19 -pix_fmt yuv420p -movflags +faststart "$work_dir/take.mp4"
ln -- "$work_dir/take.mp4" "$output"
echo "Recorded $output"
