# 一起改 Contributing

## 回報問題 Reporting a problem

到 [Issues](https://github.com/laqian2/RandomCaravan/issues/new/choose) 照表單填。有錯誤訊息的話，請附上 `logs/latest.log` 裡的那一段。
Fill in the form under [Issues](https://github.com/laqian2/RandomCaravan/issues/new/choose). If there was an error, include that part of `logs/latest.log`.

## 自己編譯 Building

需要 JDK 25 和 Maven。
You need JDK 25 and Maven.

```
mvn package
```

做好的檔案在 `target/RandomCaravan.jar`。
The result is `target/RandomCaravan.jar`.

## 檔案在哪 Where things are

| 位置 Path | 內容 Contents |
| --- | --- |
| `src/main/java/me/danny/caravan/` | 程式 Code |
| `src/main/java/me/danny/caravan/api/` | 給其他插件用的 For other plugins |
| `src/main/resources/` | 預設的設定檔 Default settings |
| `src/main/resources/items/` | 特殊商品 Special items |
| `src/main/resources/lang/` | 四種語言的文字 Text in four languages |
| `release/` | 自動更新讀這裡，請不要手動改 Read by the automatic update. Please leave it alone |

## 改之前 Before you change things

- Paper 專用的功能只寫在 `PaperServer.java`，Spigot 的寫在 `SpigotServer.java`，其他檔案兩邊都要能跑。
  Paper-only code belongs in `PaperServer.java` and Spigot code in `SpigotServer.java`. Everything else must run on both.
- 商品要用原版的東西做，拔掉插件後還能用。
  Items are built from vanilla parts, so they keep working without the plugin.
- 新文字四種語言都要加。
  Add new text in all four languages.
- 送出的內容會採用 [GPL v3](LICENSE)。
  Contributions are licensed under the [GPL v3](LICENSE).
