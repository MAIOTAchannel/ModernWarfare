#!/bin/bash
# 使い方: tools/servertest/run.sh <段階...>  (reload は auto の後に自動で実行)
#   ground air guns auto dog / arms0〜9 (全銃) / motor0〜7 (全車両) / warc_<地図> warb_<地図> (対戦) / long<c|b><0互角|1青優勢|2赤優勢><地図> (最後まで回して長さを測る。MW_TIMEOUT=580) / chart<地図> (俯瞰図 run/chart_<地図>.png と到達の検査。約40秒) / lobby lobby2 (待機ワールド。lobby2 は on-join: false) / gear (車両の装備) / squad (ロビーの分隊と TAB の成績表) / api (公開API・見本のアドオン・言語ファイル) / lang (プレイヤーごとの言語) / update (以前の版の設定ファイルの置き換え)
# run/spigot-26.3.jar が必要。段階ごとに別フォルダ・別ポートで同時に動かす。 MW_LOBBY=1 で、ほかの段階でも待機ワールドを使う(フォルダを渡すと mw_lobby として写す)。
set -e
cd "$(dirname "$0")/../.."
MW=target/ModernWarfare-$(sed -n "s:^    <version>\(.*\)</version>.*:\1:p" pom.xml | tr -d "\r").jar
JDK=/c/tools/jdk-25.0.4+7/bin
[ -d run/bundle ] || unzip -qo run/spigot-26.3.jar 'META-INF/*' -d run/bundle
CP=$(find run/bundle -name "*.jar" | while read f; do cygpath -w "$f"; done | paste -sd';')
rm -rf build/servertest;  mkdir -p build/servertest
$JDK/javac.exe -nowarn -encoding UTF-8 -d build/servertest -cp "$(cygpath -w target/classes);$CP" tools/servertest/src/mwtest/*.java > build/servertest.log 2>&1 || { iconv -f CP932 -t UTF-8 build/servertest.log 2>/dev/null || cat build/servertest.log; echo "テストのコンパイルに失敗"; exit 1; }
cp tools/servertest/src/plugin.yml build/servertest/ && $JDK/jar.exe cf build/MWTest.jar -C build/servertest .
# 見本のアドオン(examples/addon)。公開 API の jar だけでコンパイルできることも確かめる
if [[ " $* " = *" api "* ]]; then
  rm -rf build/addon && mkdir -p build/addon
  $JDK/javac.exe -nowarn -encoding UTF-8 -d build/addon -cp "$(ls target/ModernWarfare-*-api.jar);$(find run/bundle -name "spigot-api*.jar" | while read f; do cygpath -w "$f"; done);$CP" examples/addon/src/main/java/example/addon/*.java || { echo "見本のアドオンのコンパイルに失敗"; exit 1; }
  cp examples/addon/src/main/resources/*.yml build/addon/ && $JDK/jar.exe cf build/ExampleAddon.jar -C build/addon .
fi
one() {
  local ph=$1 port=$2 d=run/t_$1
  rm -rf "$d" && mkdir -p "$d/plugins/ModernWarfare"
  cp run/eula.txt "$d/"; sed "s/^server-port=.*/server-port=$port/" run/server.properties > "$d/server.properties"
  [[ "$ph" = cam* ]] && sed -i "s/^view-distance=.*/view-distance=24/" "$d/server.properties"
  printf 'resource-pack:\n  send: true\n  required: false\n  url: ""\n  builtin: {enabled: true, bind: 127.0.0.1, port: %s, public-host: ""}\nbreak-blocks: false\nautonomous: {target-players: false}\nremote: {range: 400}\nvehicles: {max-per-player: 0}\nlobby: {enabled: %s, on-join: %s}\n' $((port+1000)) $([[ "$ph" = lobby* || "$ph" = squad || "$ph" = lang || -n "$MW_LOBBY" ]] && echo true || echo false) $([ "$ph" = lobby ] && echo true || echo false) > "$d/plugins/ModernWarfare/config.yml"
  cp "$MW" build/MWTest.jar "$d/plugins/"
  if [ "$ph" = api ]; then
    sed -i '1i language: fr_fr' "$d/plugins/ModernWarfare/config.yml"
    cp build/ExampleAddon.jar "$d/plugins/"
  fi
  if [ "$ph" = update ]; then           # 1.0.0 の設定ファイルを、値を変えて置いておく
    local c="$d/plugins/ModernWarfare" r=src/main/resources/old/1.0.0
    sed '/^assault_rifle:/s/damage: 6,/damage: 9,/' $r/weapons.yml > "$c/weapons.yml"; echo "my_cannon: {name: 'うちの砲: 改', damage: 33, vehicle: 44, modes: [semi], mag: 3}" >> "$c/weapons.yml"
    sed '/^m4a1:/s/damage: 5.8,/damage: 7.7,/; /^hk416:/d' $r/guns.yml > "$c/guns.yml"
    sed '/^medkit:/s/heal: 12,/heal: 20,/; /^medkit:/s/WHITE_WOOL: 2/WHITE_WOOL: 5/' $r/items.yml > "$c/items.yml"
    cp $r/attachments.yml $r/vehicles.yml "$c/"
    git show v1.0.3:src/main/resources/config.yml | sed "s/port: 8163/port: $((port+1000))/; s/bind: 0.0.0.0/bind: 127.0.0.1/; s/^  on-join: true/  on-join: false/; s/^  team-size: 64/  team-size: 40/" > "$c/config.yml"
  fi
  if [ -n "$MW_OLD" ]; then cp "$MW_OLD"/{weapons,guns,attachments,vehicles,items}.yml "$d/plugins/ModernWarfare/"; fi      # 手元の古い設定ファイルで試す
  if [ -n "$MW_LOBBY" ] && [ -d "$MW_LOBBY" ]; then cp -r "$MW_LOBBY" "$d/mw_lobby"; fi
  start "$ph" "$d"
  if [ "$ph" = auto ]; then start reload "$d"; fi
}
start() {
  (cd "$2" && timeout ${MW_TIMEOUT:-230} $JDK/java.exe -Xmx1200M -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dmwtest="$1" -DIReallyKnowWhatIAmDoingISwear=true -jar ../spigot-26.3.jar nogui < /dev/null > "../$1.log" 2>&1) || true
}
[ -f "$MW" ] || { echo "先に build.cmd"; exit 1; }
p=${MW_PORT:-25601}
for ph in "$@"; do one "$ph" $p & p=$((p+1)); done
wait
for ph in "$@" $(echo "$@" | grep -qw auto && echo reload); do
  echo "=== $ph: $(grep -o 'MWT DONE.*' run/$ph.log || echo '完走せず') 例外 $(grep -E 'Exception|Could not pass event' run/$ph.log | grep -vcE 'oshi|jna')"
  grep -hE "MWT FAIL" run/$ph.log | sed 's/.*MWT //' || true
done
