#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
classes=$(mktemp -d)
trap 'rm -rf "$classes"' EXIT
cases=(WonderRouteTest WonderListTest HandoffTest NpcTest PolicyTest RoutineTest LearningTest LoopTest SimpleUiTest FlowTest Regression6 CycleTest ScreenGeometryTest)
src=app/src/main/java/de/gizmo/tcg
files=(tests/Generate.java)
for name in "${cases[@]}"; do files+=("tests/$name.java"); done
for file in "$src"/*.java; do
  if ! grep -q 'import android\.' "$file"; then files+=("$file"); fi
done
javac -encoding UTF-8 --release 17 -d "$classes" "${files[@]}"
for name in "${cases[@]}"; do java -ea -cp "$classes" "de.gizmo.tcg.$name"; done
