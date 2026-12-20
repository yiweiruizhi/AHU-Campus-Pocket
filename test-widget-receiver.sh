#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?Set ANDROID_JAR}"
: "${ECJ_JAR:?Set ECJ_JAR}"
# Compile production normally first. Only Android lifecycle/service boundaries are
# doubled at runtime; the test executes the actual compiled CourseWidget class.
mkdir -p build/widget-tests
java -jar "$ECJ_JAR" -8 -warn:none -encoding UTF-8 -cp "$ANDROID_JAR:build/classes" -d build/widget-tests $(rg --files tests/widget-runtime -g '*.java')
java -cp "build/widget-tests:${WIDGET_PRODUCTION_CLASSES:-build/classes}:build/classes:$ANDROID_JAR" cn.campus.pocket.WidgetReceiverTest
