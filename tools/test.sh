#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
dest=$(mktemp -d)
trap 'rm -rf "$dest"' EXIT
javac -encoding UTF-8 -proc:none -d "$dest" common/src/dev/echopantheons/*.java tests/*.java tools/{TrialStudy,FrameStudy,ModelLibrary,ArenaLibrary,NearbyStudy}.java tools/frames/BookStudy.java
failures=()
for file in tests/*Checks.java; do
    name=${file##*/}
    name=${name%.java}
    if ! java -Xmx1g -cp "$dest:common/resources" "dev.echopantheons.$name"; then
        failures+=("$name")
    fi
done
if (( ${#failures[@]} )); then
    printf 'Failed checks: %s\n' "${failures[*]}" >&2
    exit 1
fi
