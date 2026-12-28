#!/usr/bin/env bash
# CPU-only comparison. Run with the selected JDK at the front of PATH.
set -eu
cd "$(dirname "$0")/../.."
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
javac -encoding UTF-8 -proc:none -d "$classes" common/src/dev/echopantheons/*.java tools/frames/BookStudy.java
java -Djava.awt.headless=true -Xms512m -Xmx512m -cp "$classes:common/resources" dev.echopantheons.BookStudy
