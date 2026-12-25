#!/usr/bin/env bash
# 新環境先跑這個：bash dev/setup.sh，之後 bash /tmp/chk.sh 跑測試
set -euo pipefail
R=$(cd "$(dirname "$0")/.." && pwd)
cp "$R"/dev/tests/*.java "$R"/dev/*.py "$R"/dev/*.sh "$R"/dev/Chk.java /tmp/
cp "$R/dev/pairs.txt" "$R/dev/items.json" /tmp/
mkdir -p /root/caravan
git -C "$R" rev-parse --abbrev-ref HEAD
cp -r "$R/src" "$R/LICENSE" "$R"/dev/release/* /root/caravan/
ls /opt/gradle-8.14.3/lib/guava-33.4.6-jre.jar
