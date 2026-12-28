#!/usr/bin/env bash
set -eu
cd "$(dirname "$0")/.."
dest=$(mktemp -d)
trap 'rm -rf "$dest"' EXIT
javac -encoding UTF-8 -d "$dest" common/src/dev/echopantheons/*.java tests/*.java tools/{TrialStudy,FrameStudy,ModelLibrary}.java
java -cp "$dest:common/resources" dev.echopantheons.CombatChecks
java -cp "$dest:common/resources" dev.echopantheons.AtlasChecks
java -cp "$dest:common/resources" dev.echopantheons.RestartChecks
java -cp "$dest:common/resources" dev.echopantheons.ChoreographyChecks
java -cp "$dest:common/resources" dev.echopantheons.NorthChecks
java -cp "$dest:common/resources" dev.echopantheons.SlavicChecks
java -cp "$dest:common/resources" dev.echopantheons.JapanChecks
java -cp "$dest:common/resources" dev.echopantheons.EgyptChecks
java -cp "$dest:common/resources" dev.echopantheons.GreekChecks
java -cp "$dest:common/resources" dev.echopantheons.ContentChecks
java -cp "$dest:common/resources" dev.echopantheons.RitualChecks
java -cp "$dest:common/resources" dev.echopantheons.EncounterChecks
java -cp "$dest:common/resources" dev.echopantheons.PartyChecks
java -cp "$dest:common/resources" dev.echopantheons.InterworldChecks
java -cp "$dest:common/resources" dev.echopantheons.RecoveryChecks
java -cp "$dest:common/resources" dev.echopantheons.FinaleChecks
java -cp "$dest:common/resources" dev.echopantheons.WaystoneChecks
java -cp "$dest:common/resources" dev.echopantheons.JournalChecks
java -cp "$dest:common/resources" dev.echopantheons.LanguageChecks
java -cp "$dest:common/resources" dev.echopantheons.SuppliesChecks
java -cp "$dest:common/resources" dev.echopantheons.BuildingChecks
java -cp "$dest:common/resources" dev.echopantheons.DenChecks
java -cp "$dest:common/resources" dev.echopantheons.FlightChecks
java -cp "$dest:common/resources" dev.echopantheons.SwimChecks
java -cp "$dest:common/resources" dev.echopantheons.FootworkChecks
java -cp "$dest:common/resources" dev.echopantheons.DefenseChecks
java -cp "$dest:common/resources" dev.echopantheons.PowerChecks
java -cp "$dest:common/resources" dev.echopantheons.AudioChecks
java -cp "$dest:common/resources" dev.echopantheons.GaugeChecks
java -cp "$dest:common/resources" dev.echopantheons.SettingChecks
java -cp "$dest:common/resources" dev.echopantheons.ClarityChecks
java -cp "$dest:common/resources" dev.echopantheons.TerrainChecks
java -cp "$dest:common/resources" dev.echopantheons.AreaChecks
