#!/usr/bin/env bash
# 打包並更新 release/version.yml。用法：release.sh <repo 資料夾> <編譯好的 class 資料夾>；更新重點寫在 notes.yml
set -euo pipefail; unset JAVA_TOOL_OPTIONS _JAVA_OPTIONS
S=$(cd "$(dirname "$0")" && pwd); R=$(realpath "$1"); C=$(realpath "$2"); T=$(mktemp -d)
for c in CaravanPlugin PaperServer SpigotServer; do [ -f "$C/me/danny/caravan/$c.class" ] || { echo "沒編譯成功，少了 $c｜Not compiled: $c" >&2; exit 1; }; done
mkdir -p "$T/source"; cp -r "$C/." "$S/src/main/resources/." "$T/"; cp -r "$S/src/main/java/me" "$T/source/"; cp "$S/LICENSE" "$T/LICENSE"
printf 'paperweight-mappings-namespace: mojang\n' > "$T.mf"; jar cfm "$R/release/RandomCaravan.jar" "$T.mf" -C "$T" .
V=$(grep '^version:' "$S/src/main/resources/plugin.yml" | sed "s/.*'\(.*\)'.*/\1/")
{ echo "# 插件靠這個檔案知道有沒有新版｜The plugin reads this to find new versions"; echo "version: '$V'"; echo "needs: '26.3'"; echo "sha256: $(sha256sum "$R/release/RandomCaravan.jar" | cut -d' ' -f1)"; cat "$S/notes.yml"; } > "$R/release/version.yml"
[ -f "$R/pom.xml" ] && sed -i "0,/<version>.*<\/version>/s//<version>$V<\/version>/" "$R/pom.xml"
rm -rf "$T" "$T.mf"; echo "$V"
