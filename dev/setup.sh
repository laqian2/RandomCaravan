#!/usr/bin/env bash
# 新環境先跑這個：bash dev/setup.sh [主分支的資料夾]，之後 bash /tmp/chk.sh 跑測試
set -euo pipefail
R=$(cd "$(dirname "$0")/.." && pwd); M=$(realpath "${1:-$R}")
cp "$R"/dev/tests/*.yml /tmp/
rm -rf /tmp/merchants-2.29; cp -r "$R/dev/tests/merchants-2.29" /tmp/
cp "$R"/dev/tests/*.java "$R"/dev/*.py "$R"/dev/*.sh "$R"/dev/Chk.java /tmp/
cp "$R/dev/pairs.txt" "$R/dev/items.json" /tmp/
mkdir -p /root/caravan; rm -rf /root/caravan/src
cp -r "$M/src" "$M/LICENSE" "$R"/dev/release/* /root/caravan/
# 測試要的舊版設定檔、原版語言資料、函式庫位置
printf 'spawn:\n  chance: 25\n' > /tmp/oldcfg.yml
[ -d /tmp/mcd/package ] || (mkdir -p /tmp/mcd; cd /tmp/mcd; npm pack minecraft-data@3.120.0 >/dev/null 2>&1; tar xzf minecraft-data-*.tgz)
[ -d /opt/gradle-8.14.3 ] || ln -s "$(ls -d /opt/gradle-8.*/ | head -1)" /opt/gradle-8.14.3
[ -f /opt/gradle-8.14.3/lib/guava-33.4.6-jre.jar ] || ln -s "$(basename /opt/gradle-8.14.3/lib/guava-*.jar)" /opt/gradle-8.14.3/lib/guava-33.4.6-jre.jar
