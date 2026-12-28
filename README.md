# RandomCaravan 旅行商團

**繁體中文** | [English](README.en.md)

Minecraft 伺服器插件，支援 Paper、Spigot 26.3

[下載](https://github.com/laqian2/RandomCaravan/raw/main/release/RandomCaravan.jar) | [回報問題](https://github.com/laqian2/RandomCaravan/issues/new/choose)

作者：qian2

![示意圖，不是遊戲截圖](docs/cover.png)

在 Minecraft 裡隨機出現的旅行商團：帳篷、營火、一群商人，每次帶來的貨物和價格都不一樣。

全部用原版機制做成，玩家不用裝任何東西。拔掉插件後，買到的東西照樣能用，存檔不受影響。

## 特色

**買賣**

- 用綠寶石交易，越稀有越貴，價格會隨買氣浮動
- 很稀有的東西還要加鑽石、獄髓或地獄之星來換，例如龍蛋
- 每批都有一位收購員，可以把東西賣給他賺綠寶石
- 搭配 [RandomFishing](https://github.com/laqian2/RandomFishing) 隨機釣魚，會多一位魚販，用特別的魚換東西
- 沒人買的東西會特價，商人會自己喊
- 不想要這批貨？買「換一批貨」，當場換掉整架

**商品**

- 406 種特殊商品，加上大部分的原版物品
- 隨機詞條裝備，也有搞笑的廢品；想要鋒利 7 這種超附魔可以自己打開
- 護身符：替你死一次，或拿在副手讓你跳更高、變大、變小
- 10% 到 500% 大小的動物、千里馬、空中巴士
- 盲盒、裝飾頭顱、頭顱組合包、建材箱、藏寶圖、旗幟
- 怪物包和有血條的挑戰頭目，按右鍵就放出來
- 造型食物、怪聲樂器、砸臉蛋糕

**商團**

- 39 種生態域主題，整團都帶那裡的特產
- 商人會走動、烤火，聊玩家的真實八卦
- 路上會遇到趕路的商隊，往村莊或你設的站點走，遇到海就搭船，隨時可以攔下來買東西
- 可以隨機來訪，也可以長期駐點、定期換貨
- 營地分大、中、小，由帳篷、篷車、湯鍋、晾衣繩這些小角落隨機拼成，每座都不一樣，樹林和廣場也能紮營
- 大家分散在各地時，不同地方可以同時有商團
- 吹召團號角，商團就會來找你
- 拿著行商羅盤，指針會指向最近的商團

**搶劫**

- 打商人的話，護衛會整群反擊
- 怪物靠近商隊，護衛會去砍
- 打贏有一箱貨，但會被通緝：東西變貴，下一趟還有復仇隊來找你
- 付贖金就能和解

## 安裝

需要 Paper 或 Spigot 26.3，不用裝其他插件。

1. [下載 RandomCaravan.jar](https://github.com/laqian2/RandomCaravan/raw/main/release/RandomCaravan.jar)，放進伺服器的 `plugins` 資料夾
2. 重開伺服器，設定檔會自動產生
3. 進遊戲打 `/caravan come`，商團就會來

預設是繁體中文。想換語言就改 `config.yml` 的 `language`，支援繁中、簡中、英文、日文。

## 更新

有新版時會通知管理員。打 `/caravan update` 下載，重開伺服器就會換上，其他 Random 系列也會一起更新。伺服器版本太舊時不會下載。設定檔會自動更新，你改過的地方會保留。

想全自動就打 `/caravan set updates auto`，不想連網檢查就設成 `off`。檢查時只會連到 GitHub，不會傳送伺服器的資料。

## 指令

所有人都能用：

| 指令 | 用途 |
| --- | --- |
| `/caravan` | 商團在哪裡 |
| `/caravan pay` | 付贖金，取消通緝 |
| `/caravan help` | 看指令說明 |

管理員（權限 `caravan.admin`，預設是 OP）：

| 指令 | 用途 |
| --- | --- |
| `/caravan come` | 再叫一支商團來，到上限為止；可加大小、樣子和從哪裡來，例如 `come small cart cherry`；`come road` 是趕路經過的 |
| `/caravan refresh` | 最近的商團貨全部換新 |
| `/caravan go` | 叫最近的商團離開，駐點也會取消；`go all` 是全部 |
| `/caravan stay [天數]` | 長期住在這裡，每幾天換一批貨 |
| `/caravan stop add <名字>` | 在腳下設一個站點，趕路的商隊會來；`stop remove <名字>` 拿掉 |
| `/caravan menu [關鍵字]` | 打開測試箱子，全部商品點了就拿 |
| `/caravan give <東西>` | 直接拿特殊商品 |
| `/caravan price <物品> [綠寶石]` | 查價格或改價格 |
| `/caravan add <綠寶石>` | 把手上的東西加進商品 |
| `/caravan set [設定] [新的值]` | 看設定或改設定 |
| `/caravan update` | 檢查並下載新版，其他 Random 系列一起。只更新這個就加 `only` |
| `/caravan reload` | 重新載入設定檔 |

## 設定檔

名字、說明、八卦都直接寫在檔案裡，打開就能改。

- `config.yml`：基礎設定，看這個就夠了
- `advanced.yml`：想調更細再看
- `merchants/`：每種商人賣什麼
- `themes/`：每個生態域的特產
- `items/`：特殊商品
- `gossip.yml`、`gear.yml`：八卦、詞條裝備

三個資料夾都附 `example.yml`，照抄就能加自己的。一個檔案可以寫很多種，也可以開子資料夾整理

常改的幾項，也可以在遊戲裡打 `/caravan set` 改：

| 設定 | 用途 | 預設 |
| --- | --- | --- |
| `language` | 語言 | `zh_tw` |
| `visits` | 多久來一次：`off`、`few`、`normal`、`many` | `normal` |
| `max-caravans` | 同時最多幾支 | 3 |
| `on-the-road` | 趕路經過的商團佔百分之幾 | 50 |
| `stay-minutes` | 停留幾分鐘 | 12 |
| `price-level` | 價格倍數，0.5 是半價 | 1 |
| `guard-strength` | 護衛多強，0 是沒有護衛 | 1 |
| `guard-monsters` | 護衛會不會砍靠近的怪物 | true |
| `over-enchants` | 裝備附魔可以比原版上限高 1～2 級 | 關 |
| `bounty`、`revenge` | 通緝、復仇隊 | 開 |

更多說明：[商品總表](docs/ITEMS.md)、[自訂說明](docs/CUSTOMIZE.md)、[更新紀錄](CHANGELOG.md)

## 常見問題

**商團一直沒來？**
每 10 分鐘判定一次，機率 20%，人多的地方更高；剛來過的話，走了之後至少隔 60 分鐘。只在主世界的天然地面或鋪過的廣場紮營，野外離建築太近也不會來。想馬上看到就打 `/caravan come`，想常來就打 `/caravan set visits many`。

**通知沒看到？**
只有 500 格內的人會收到。把 `advanced.yml` 的 `announce.distance` 改成 0，全世界都會收到。

**搶了商團，東西變貴怎麼辦？**
打 `/caravan pay` 付贖金，或等三趟過去。

**怪物包會炸壞建築嗎？**
裡面的苦力怕會。不想要就把 `monster-sacks` 關掉。

**想移除插件？**
先打 `/caravan go all`，關伺服器，再刪掉檔案。買到的東西照樣能用。

**設定改壞了？**
刪掉那個檔案，打 `/caravan reload`，就會變回預設。

## 給開發者

- 其他插件可以在營地裡加自己的商人，寫法在[自訂說明](docs/CUSTOMIZE.md#其他插件加商人)
- 自己編譯：裝好 JDK 25 和 Maven，打 `mvn package`
- 想幫忙改，先看 [CONTRIBUTING.md](CONTRIBUTING.md)

## 圖片

依照遊戲裡的文字畫的，不是遊戲截圖。

![有趣的商品](docs/fun-items.png)

![詞條裝備的六種品質](docs/gear-tiers.png)

![隨機藥水](docs/potion-roll.png)

## 授權

Copyright (C) 2026 qian2

以 [GPL v3](LICENSE) 授權：可以自由使用、修改、散布，但散布改過的版本時，要用同樣的授權公開原始碼，並保留作者名稱。

頭顱材質不屬於本授權範圍，權利屬於原作者。

## 素材來源

裝飾頭顱的材質代碼來自 [Minecraft-Heads.com](https://minecraft-heads.com)，經由 [TheLuca98/MinecraftHeads](https://github.com/TheLuca98/MinecraftHeads) 查詢。
