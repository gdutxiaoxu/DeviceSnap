#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")"
source scripts/ide-home.sh
export JAVA_HOME=${JAVA_HOME:-"$IDE_HOME/jbr/Contents/Home"}
export PATH="$JAVA_HOME/bin:$PATH"
compiler="${KOTLINC:-$IDE_HOME/plugins/Kotlin/kotlinc/bin/kotlinc}"
cp=$(printf '%s:' "$IDE_HOME"/lib/*.jar)
mkdir -p build
out=$(mktemp -d "$PWD/build/run.XXXXXX")
version=$(sed -n 's|.*<version>\(.*\)</version>.*|\1|p' src/main/resources/META-INF/plugin.xml)
archive="DeviceSnap-${version:?Missing plugin version}.zip"
plugin="$out/DeviceSnap/lib"
mkdir -p "$plugin"
"$compiler" -jvm-target 17 -jvm-default=no-compatibility -classpath "$cp" src/main/kotlin -d "$out/classes"
mkdir -p "$out/classes/META-INF"
cp LICENSE LICENSE_ZH.md NOTICE PRIVACY.md COMMERCIAL_LICENSE.md "$out/classes/META-INF/"
jar cf "$plugin/device-snap.jar" -C "$out/classes" . -C src/main/resources .
(cd "$out" && zip -q -r "$archive" DeviceSnap)
cp "$out/$archive" build/
printf '%s\n' "$archive" > build/plugin-archive.txt
if [[ ${1:-} == test ]]; then
  "$compiler" -jvm-target 17 -Xfriend-paths="$out/classes" -classpath "$out/classes:$cp" src/test/kotlin -d "$out/tests"
  java -ea -cp "$plugin/device-snap.jar:$out/tests:$cp" capture.TestsKt "${@:2}"
fi
