# 開發工具 Development tools

模擬測試和打包腳本，不屬於插件本身。這裡是假的伺服器，通過不代表在真的伺服器測過。
Simulated tests and release scripts. They run on a fake server, so passing them is not the same as testing on a real one.

1. `bash dev/setup.sh`：把檔案放到腳本要的位置（`/tmp`、`/root/caravan`）。需要 JDK 21 以上和 `/opt/gradle-8.14.3` 裡的函式庫
2. `bash /tmp/chk.sh`：模擬 Paper，印出 FAIL 和 PASS 數量（約 237），要幾分鐘
3. `: > /tmp/r.txt; bash /tmp/go.sh /tmp/spig.sh; cat /tmp/r.txt`：模擬 Spigot，沒有 FAIL 就是過
4. 語言檔由 `lang.py` 產生，改文字要改這裡
5. 發布：改 `release/notes.yml`，編譯後跑 `release.sh <repo> /tmp/pc`
