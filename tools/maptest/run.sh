#!/bin/bash
# 使い方: tools/maptest/run.sh [地図ID...]   サーバーを立てずに、地図の俯瞰図 build/maps/<ID>.png と到達の検査を出す(1枚数秒、メモリ約0.6GB)
set -e
cd "$(dirname "$0")/../.."
JDK=/c/tools/jdk-25.0.4+7/bin
[ -d run/bundle ] || unzip -qo run/spigot-26.3.jar 'META-INF/*' -d run/bundle
CP=$(find run/bundle -name "*.jar" | while read f; do cygpath -wa "$f"; done | paste -sd';')
rm -rf build/maptest; mkdir -p build/maptest
$JDK/javac.exe -nowarn -encoding UTF-8 -d build/maptest -cp "$CP" src/main/java/work/maiotanet/modernwarfare/maps/*.java tools/maptest/MapCheck.java 2>&1 | grep -v "^Note\|^注意\|^ノート\|^警告" || true
cd build/maptest
$JDK/java.exe -Xmx600M -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -cp ".;$CP" work.maiotanet.modernwarfare.maps.MapCheck ../maps "$@" 2>&1 | grep -v "WARN\|INFO\|SLF4J\|setServer\|running MapCheck"
