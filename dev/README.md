# 開發工具 Development tools

模擬測試和打包腳本，不屬於插件本身。這裡是假的伺服器，通過不代表在真的伺服器測過。
Simulated tests and release scripts. They run on a fake server, so passing them is not the same as testing on a real one.

1. `bash dev/setup.sh`：把檔案放到腳本要的位置（`/tmp`、`/root/caravan`）。需要 JDK 21 以上、`pip install opencc`和 `/opt/gradle-8.14.3` 裡的函式庫
2. `bash /tmp/chk.sh`：模擬 Paper，印出 FAIL 和 PASS 數量（307），要幾分鐘
3. `: > /tmp/r.txt; bash /tmp/go.sh /tmp/spig.sh; cat /tmp/r.txt`：模擬 Spigot，沒有 FAIL 就是過
4. 語言檔由 `lang.py` 產生，改文字要改這裡
5. 發布：改 `release/notes.yml`，編譯後跑 `release.sh <repo> /tmp/pc`

## 真伺服器測試 Real server tests

`real/` 是只在測試伺服器用的小插件，會生出假玩家去點商人、買東西、打護衛、吹號角。**不要放進正式伺服器。**

1. 準備一份 Spigot 26.3 資料夾（先開過一次，EULA 要由伺服器主人自己同意），`server-ip=127.0.0.1`、`online-mode=false`
2. `bash dev/real/build.sh <伺服器資料夾>`，再把 `RandomCaravan.jar` 放進 plugins
3. `export S=<伺服器資料夾>; bash dev/real/ctl.sh start`，然後 `bash dev/real/ctl.sh send "t join Amy 100 100" "sleep 3" "t op Amy" "t do Amy caravan come" "t camps" "t count" | bash dev/real/clean.sh`
4. 常用：`t click Amy 0 1` 打開第 0 支的第 1 位商人、`t buy Amy 3 1` 買第 3 格、`t killguards Amy 0`、`t pets 0`、`t mspt 名稱`、`t find Amy`。`ctl.sh kill` 模擬當機

假玩家不會讀回存檔的背包，復活後要重新 `t quit`、`t join` 才能再使用物品。

營地預覽圖：編譯後跑 `me.danny.caravan.PV`，再 `python3 dev/camp_view.py`，圖在 `/tmp/view/camps.png`。改營地造型一定要看過圖。
