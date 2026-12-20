#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
: "${ANDROID_JAR:?Set ANDROID_JAR}"
: "${ECJ_JAR:?Set ECJ_JAR}"
: "${JSON_JAR:?Set JSON_JAR}"
mkdir -p build/exam-tests
java -jar "$ECJ_JAR" -8 -warn:none -encoding UTF-8 -cp "$JSON_JAR:$ANDROID_JAR:build/classes" -d build/exam-tests tests/ExamDataTest.java $(rg --files tests/exam-runtime -g '*.java')
java -cp "build/exam-tests:$JSON_JAR:build/classes:$ANDROID_JAR" cn.campus.pocket.ExamDataTest
java -cp "build/exam-tests:$JSON_JAR:build/classes:$ANDROID_JAR" cn.campus.pocket.ExamCalendarTest
java -cp "build/exam-tests:$JSON_JAR:build/classes:$ANDROID_JAR" cn.campus.pocket.AppearanceUpgradeTest
