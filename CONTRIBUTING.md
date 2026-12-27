# 一起改

**繁體中文** | [English](CONTRIBUTING.en.md)

## 回報問題

到 [Issues](https://github.com/laqian2/RandomCaravan/issues/new/choose) 照表單填。有錯誤訊息的話，請附上 `logs/latest.log` 裡的那一段。

## 自己編譯

需要 JDK 25 和 Maven。

```
mvn package
```

做好的檔案在 `target/RandomCaravan.jar`。

## 檔案在哪

| 位置 | 內容 |
| --- | --- |
| `src/main/java/me/qian2/caravan/` | 程式 |
| `src/main/java/me/qian2/caravan/api/` | 給其他插件用的 |
| `src/main/java/me/qian2/shared/` | 四個 Random 插件共用的，正本在 [RandomEvents](https://github.com/laqian2/RandomEvents)，這裡不要改，跑 `bash .github/shared.sh` 拿最新的 |
| `src/main/resources/` | 預設的設定檔 |
| `src/main/resources/items/` | 特殊商品 |
| `src/main/resources/merchants/` | 商人 |
| `src/main/resources/themes/` | 生態域特產。新的檔案要加進 `Folders` 的清單 |
| `src/main/resources/lang/` | 四種語言的文字 |
| `release/` | 自動更新讀這裡，請不要手動改 |

## 改之前

- Paper 專用的功能只寫在 `PaperServer.java`，Spigot 的寫在 `SpigotServer.java`，其他檔案兩邊都要能跑。
- 商品要用原版的東西做，拔掉插件後還能用。
- 新文字四種語言都要加。
- 送出的內容會採用 [GPL v3](LICENSE)。
- 說明文件中英分頁，例如 `README.md` 和 `README.en.md`，改了一邊，另一邊也要改。
