#!/bin/bash
# 使い方: tools/servertest/run.sh <段階...>  (reload は auto の後に自動で実行)
#   ground air guns auto dog / arms0〜9 (全銃) / motor0〜7 (全車両) / warc_<地図> warb_<地図> (対戦) / long<c|b><0互角|1青優勢|2赤優勢><地図> (最後まで回して長さを測る。MW_TIMEOUT=580) / chart<地図> (俯瞰図 run/chart_<地図>.png と到達の検査。約40秒) / flow<地図> (NPC の歩き方を模擬し、進めなくなる場所を探す) / lobby lobby2 (待機ワールド。lobby2 は on-join: false) / gear (車両の装備) / squad (ロビーの分隊と TAB の成績表) / api (公開API・見本のアドオン・言語ファイル) / lang (プレイヤーごとの言語) / newyear (年越し) / ww2 (アドオン ModernWarfareWW2 の銃座と乗員。アドオンのリポジトリは隣の ../ModernWarfareWW2 か、環境変数 MW_WW2_DIR で指定し、先に mvn package しておく。war・chart なども、地図の名前が ww2_ ならアドオンを入れる。ほかの段階でも入れるなら MW_WW2=1) / update (以前の版の設定ファイルの置き換え)
# MW_SERVER=1.21.11 で、ほかの版の run/spigot-<版>.jar を使う(結果は run/<版>/)。同時に動かすのは MW_JOBS 個まで(既定 4)。1.21 系は JDK 21 で動かす(MW_JDK で変えられる)
# MW_JAR=<jar> で、target の代わりに別の本体を試す(直す前との比較用)。run/spigot-26.3.jar が必要。段階ごとに別フォルダ・別ポートで同時に動かす。 MW_LOBBY=1 で、ほかの段階でも待機ワールドを使う(フォルダを渡すと mw_lobby として写す)。
set -e
cd "$(dirname "$0")/../.."
MW=${MW_JAR:-target/ModernWarfare-$(sed -n "s:^    <version>\(.*\)</version>.*:\1:p" pom.xml | tr -d "\r").jar}
VER=${MW_SERVER:-26.3}; R=run; [ "$VER" = 26.3 ] || R=run/$VER
JDK=/c/tools/jdk-25.0.4+7/bin; RUNJDK=$JDK; [[ "$VER" = 1.21* ]] && RUNJDK="/c/Program Files/Java/jdk-21.0.10/bin"
[ -n "$MW_JDK" ] && RUNJDK="$MW_JDK/bin"
B=build/servertest_$VER; SERVER=$(cygpath -w "$PWD/run/spigot-$VER.jar"); mkdir -p $R
PAPER=; case $VER in paper-*) PAPER=$PWD/$R/base; SERVER=$(cygpath -w "$(ls $PAPER/paper-*.jar)");; esac      # Paper は run/paper-<版>/base/ に、一度起動した物(jar、cache、versions、libraries)を置き、検査は同じ版の Spigot でコンパイルする(先に MW_SERVER=<版> で一度流しておく)
[ -n "$PAPER" ] || [ -d $R/bundle ] || unzip -qo "run/spigot-$VER.jar" -d $R/bundle
case ${VER#paper-} in 1.21*) COMPAT=1.21.11;; 26.1*|26.2*) COMPAT=26.1;; *) COMPAT=26.3;; esac
CP=$(find $([ -n "$PAPER" ] && echo run/${VER#paper-}/bundle || echo $R/bundle) -name "*.jar" $([ $COMPAT = 1.21.11 ] && echo '-not -name spigot-1*') | while read f; do cygpath -w "$f"; done | paste -sd';')
rm -rf $B ${B}_src;  mkdir -p $B ${B}_src
cp tools/servertest/src/mwtest/*.java tools/servertest/compat/$COMPAT/*.java ${B}_src/
if [ $COMPAT = 1.21.11 ]; then       # サーバー内部の名前が違うので、元の名前に直した jar でコンパイルし、できたクラスの名前を Spigot のものへ戻す(BuildTools で作った ~/.m2 の対応表を使う)
  M=~/.m2/repository/org/spigotmc/minecraft-server/1.21.11-R0.2-SNAPSHOT/minecraft-server-1.21.11-R0.2-SNAPSHOT; X=$R/remap
  [ -f $X/ss.jar ] || { echo "$X/ss.jar が無い。BuildTools の BuildData/bin/SpecialSource.jar を写す"; exit 1; }
  if [ ! -f $X/mojang.jar ]; then
    cp $M-maps-mojang.txt $X/mojang.txt; cp $M-maps-spigot.csrg $X/spigot.csrg
    $JDK/java -jar $X/ss.jar -i $R/bundle/META-INF/versions/*.jar -m $X/spigot.csrg -o $X/obf.jar --reverse > $B.log 2>&1
    $JDK/java -jar $X/ss.jar -i $X/obf.jar -m $X/mojang.txt -o $X/mojang.jar >> $B.log 2>&1
  fi
  CP="$(cygpath -w $X/mojang.jar);$CP"
  sed -i 's/org\.bukkit\.craftbukkit\./org.bukkit.craftbukkit.v1_21_R7./g' ${B}_src/*.java
fi
$JDK/javac.exe --release 21 -nowarn -encoding UTF-8 -d $B -cp "$(cygpath -w target/classes);$CP" ${B}_src/*.java > $B.log 2>&1 || { iconv -f CP932 -t UTF-8 $B.log 2>/dev/null || cat $B.log; echo "テストのコンパイルに失敗"; exit 1; }
cp tools/servertest/src/plugin.yml $B/ && $JDK/jar.exe cf $B.jar -C $B .
if [ $COMPAT = 1.21.11 ]; then
  $JDK/java -cp "$(cygpath -w $X/ss.jar);$CP" net.md_5.specialsource.SpecialSource --live -i $B.jar -o ${B}_obf.jar -m $X/mojang.txt --reverse >> $B.log 2>&1
  $JDK/java -cp "$(cygpath -w $X/ss.jar);$(cygpath -w $X/obf.jar);$CP" net.md_5.specialsource.SpecialSource --live -i ${B}_obf.jar -o $B.jar -m $X/spigot.csrg >> $B.log 2>&1
fi
# 見本のアドオン(examples/addon)。公開 API の jar だけでコンパイルできることも確かめる
if [[ " $* " = *" api "* ]]; then
  rm -rf ${B}_addon && mkdir -p ${B}_addon
  $JDK/javac.exe --release 21 -nowarn -encoding UTF-8 -d ${B}_addon -cp "$(ls target/ModernWarfare-*-api.jar);$(find run/1.21.11/bundle run/bundle -name "spigot-api*.jar" | head -1 | while read f; do cygpath -w "$f"; done);$CP" examples/addon/src/main/java/example/addon/*.java || { echo "見本のアドオンのコンパイルに失敗"; exit 1; }
  cp examples/addon/src/main/resources/*.yml ${B}_addon/ && $JDK/jar.exe cf ${B}_addon.jar -C ${B}_addon .
fi
one() {
  local ph=$1 port=$2 d=$R/t_$1
  rm -rf "$d" && mkdir -p "$d/plugins/ModernWarfare"
  cp run/eula.txt "$d/"; sed "s/^server-port=.*/server-port=$port/" run/server.properties > "$d/server.properties"
  [[ "$ph" = cam* ]] && sed -i "s/^view-distance=.*/view-distance=24/" "$d/server.properties"
  printf 'resource-pack:\n  send: true\n  required: false\n  url: ""\n  builtin: {enabled: true, bind: 127.0.0.1, port: %s, public-host: ""}\nbreak-blocks: false\nautonomous: {target-players: false}\nremote: {range: 400}\nvehicles: {max-per-player: 0}\nlobby: {enabled: %s, on-join: %s}\n' $((port+1000)) $([[ "$ph" = lobby* || "$ph" = squad || "$ph" = lang || -n "$MW_LOBBY" ]] && echo true || echo false) $([ "$ph" = lobby ] && echo true || echo false) > "$d/plugins/ModernWarfare/config.yml"
  cp "$MW" "$d/plugins/"; cp $B.jar "$d/plugins/MWTest.jar"
  if [ "$ph" = api ]; then
    sed -i '1i language: fr_fr' "$d/plugins/ModernWarfare/config.yml"
    cp ${B}_addon.jar "$d/plugins/"
  fi
  if [[ "$ph" = *ww2* || -n "$MW_WW2" ]]; then cp "${MW_WW2_DIR:-../ModernWarfareWW2}"/target/ModernWarfareWW2-*.jar "$d/plugins/"; fi       # 第二次大戦のアドオン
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
  (cd "$2" && timeout ${MW_TIMEOUT:-230} "$RUNJDK/java.exe" -Xmx1200M -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dmwtest="$1" -DIReallyKnowWhatIAmDoingISwear=true ${PAPER:+"-DbundlerRepoDir=$(cygpath -w "$PAPER")"} -jar "$SERVER" nogui < /dev/null > "../$1.log" 2>&1) || true
}
[ -f "$MW" ] || { echo "先に build.cmd"; exit 1; }
p=${MW_PORT:-25601}
for ph in "$@"; do
  while [ "$(jobs -rp | wc -l)" -ge "${MW_JOBS:-4}" ]; do wait -n || true; done
  one "$ph" $p & p=$((p+1))
done
wait
for ph in "$@" $(echo "$@" | grep -qw auto && echo reload); do
  echo "=== $VER $ph: $(grep -o 'MWT DONE.*' $R/$ph.log || echo '完走せず') 例外 $(grep -E 'Exception|Could not pass event' $R/$ph.log | grep -vcE 'oshi|jna')"
  grep -hE "MWT FAIL" $R/$ph.log | sed 's/.*MWT //' || true
done
