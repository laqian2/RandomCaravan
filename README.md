# RandomCaravan 旅行商團

[中文](#中文) | [English](#english)

Minecraft 伺服器插件，支援 Paper、Spigot 26.3｜A Minecraft server plugin for Paper and Spigot 26.3

[下載 Download](https://github.com/laqian2/RandomCaravan/raw/main/release/RandomCaravan.jar) | [回報問題 Report a problem](https://github.com/laqian2/RandomCaravan/issues/new/choose)

作者 Author：qian2

![營地示意圖 Camp](docs/camp.png)

## 中文

在 Minecraft 裡隨機出現的旅行商團：帳篷、營火、一群商人，每次帶來的貨物和價格都不一樣。

全部用原版機制做成，玩家不用裝任何東西。拔掉插件後，買到的東西照樣能用，存檔不受影響。

### 特色

**買賣**

- 用綠寶石交易，越稀有越貴，價格會隨買氣浮動
- 很稀有的東西還要加鑽石、獄髓或地獄之星來換，例如龍蛋
- 每批都有一位收購員，可以把東西賣給他賺綠寶石
- 搭配 [RandomFishing](https://github.com/laqian2/RandomFishing) 隨機釣魚，會多一位魚販，用特別的魚換東西
- 沒人買的東西會特價，商人會自己喊
- 不想要這批貨？買「換一批貨」，當場換掉整架

**商品**

- 406 種特殊商品，加上大部分的原版物品
- 隨機詞條裝備，附魔可以超過原版上限 1～2 級，也有搞笑的廢品
- 護身符：替你死一次，或拿在副手讓你跳更高、變大、變小
- 10% 到 500% 大小的動物、千里馬、空中巴士
- 盲盒、裝飾頭顱、頭顱組合包、建材箱、藏寶圖、旗幟
- 怪物包和有血條的挑戰頭目
- 造型食物、怪聲樂器、砸臉蛋糕

**商團**

- 39 種生態域主題，整團都帶那裡的特產
- 商人會走動、烤火，聊玩家的真實八卦
- 可以隨機來訪，也可以長期駐點、定期換貨
- 大家分散在各地時，不同地方可以同時有商團
- 吹召團號角，商團就會來找你

**搶劫**

- 打商人的話，護衛會整群反擊
- 打贏有一箱貨，但會被通緝：東西變貴、頭上有懸賞，下一趟還有復仇隊來找你
- 付贖金就能和解

### 安裝

需要 Paper 或 Spigot 26.3，不用裝其他插件。

1. [下載 RandomCaravan.jar](https://github.com/laqian2/RandomCaravan/raw/main/release/RandomCaravan.jar)，放進伺服器的 `plugins` 資料夾
2. 重開伺服器，設定檔會自動產生
3. 進遊戲打 `/caravan come`，商團就會來

預設是繁體中文。想換語言就改 `config.yml` 的 `language`，支援繁中、簡中、英文、日文。

### 更新

有新版時會通知管理員。打 `/caravan update` 下載，重開伺服器就會換上。設定檔會自動更新，你改過的地方會保留。

想全自動就打 `/caravan set updates auto`，不想連網檢查就設成 `off`。檢查時只會連到 GitHub，不會傳送伺服器的資料。

### 指令

所有人都能用：

| 指令 | 用途 |
| --- | --- |
| `/caravan` | 商團在哪裡 |
| `/caravan pay` | 付贖金，取消通緝 |
| `/caravan help` | 看指令說明 |

管理員（權限 `caravan.admin`，預設是 OP）：

| 指令 | 用途 |
| --- | --- |
| `/caravan come` | 叫商團過來；在駐點旁邊就是馬上換一批新貨 |
| `/caravan go` | 叫最近的商團離開，駐點也會取消；`go all` 是全部 |
| `/caravan stay [天數]` | 長期住在這裡，每幾天換一批貨 |
| `/caravan give <東西>` | 直接拿特殊商品 |
| `/caravan price <物品> [綠寶石]` | 查價格或改價格 |
| `/caravan add <綠寶石>` | 把手上的東西加進商品 |
| `/caravan set [設定] [新的值]` | 看設定或改設定 |
| `/caravan update` | 檢查並下載新版 |
| `/caravan reload` | 重新載入設定檔 |

### 設定檔

名字、說明、八卦都直接寫在檔案裡，打開就能改。

- `config.yml`：基礎設定，看這個就夠了
- `advanced.yml`：想調更細再看
- `items/`：特殊商品，照 `example.yml` 就能加自己的

常改的幾項，也可以在遊戲裡打 `/caravan set` 改：

| 設定 | 用途 | 預設 |
| --- | --- | --- |
| `language` | 語言 | `zh_tw` |
| `visits` | 多久來一次：`off`、`few`、`normal`、`many` | `normal` |
| `max-caravans` | 同時最多幾支 | 3 |
| `stay-minutes` | 停留幾分鐘 | 12 |
| `price-level` | 價格倍數，0.5 是半價 | 1 |
| `guard-strength` | 護衛多強，0 是沒有護衛 | 1 |
| `bounty`、`revenge` | 通緝、復仇隊 | 開 |

更多說明：[商品總表](docs/ITEMS.md)、[自訂說明](docs/CUSTOMIZE.md)、[更新紀錄](CHANGELOG.md)

### 常見問題

**商團一直沒來？**
每 10 分鐘判定一次，機率 25%，人多的地方更高。只在主世界的天然地面紮營，離建築太近也不會來。想馬上看到就打 `/caravan come`，想常來就打 `/caravan set visits many`。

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

### 給開發者

- 其他插件可以在營地裡加自己的商人，寫法在[自訂說明](docs/CUSTOMIZE.md#其他插件加商人-merchants-from-other-plugins)
- 自己編譯：裝好 JDK 25 和 Maven，打 `mvn package`
- 想幫忙改，先看 [CONTRIBUTING.md](CONTRIBUTING.md)

## English

A travelling caravan that shows up at random in your Minecraft world: tents, a campfire and a group of merchants, with different goods and prices every time.

Everything uses vanilla mechanics. Players install nothing, and items keep working if the plugin is removed. Your world is not affected.

### Features

**Trading**

- Pay in emeralds. Rarer goods cost more, and prices move with demand
- Very rare goods, like the dragon egg, also cost diamonds, netherite or a nether star
- A buyer comes with every visit and pays emeralds for your things
- With [RandomFishing](https://github.com/laqian2/RandomFishing) installed, a fishmonger joins and trades for rare fish
- Goods nobody buys go on sale, and the merchants shout about it
- Don't like the stock? Buy "Fresh Stock" and that merchant swaps the whole shelf

**Goods**

- 406 special items, plus most vanilla items
- Gear with random bonuses, enchantments one or two levels above the vanilla limit, and some hilarious junk
- Charms that die in your place, or make you jump higher, grow or shrink while held in the off hand
- Animals from 10% to 500% size, fast horses and a flying bus
- Blind boxes, decorative heads, head sets, building crates, treasure maps and banners
- Monster sacks and challenge bosses with health bars
- Novelty food, silly instruments and cakes to throw at people

**The caravan**

- 39 biome themes, each with its own local goods
- Merchants stroll around, sit by the fire and gossip about what players really did
- Visits at random, or settles in one spot and restocks regularly
- When players are spread out, several places can have a caravan at once
- Blow the Caravan Horn and one comes to you

**Raiding**

- Hurt a merchant and every guard fights back
- Win and you get a crate of goods, but you become wanted: higher prices, a bounty, and avengers on the next visit
- Pay the ransom to make peace

### Install

You need Paper or Spigot 26.3. No other plugins are required.

1. [Download RandomCaravan.jar](https://github.com/laqian2/RandomCaravan/raw/main/release/RandomCaravan.jar) and put it in your server's `plugins` folder
2. Restart the server. The settings files are created for you
3. Type `/caravan come` in game

The default language is Traditional Chinese. For English, set `language: en_us` in `config.yml` and type `/caravan reload`. Simplified Chinese and Japanese are included too.

### Updating

Admins are told when a new version comes out. Type `/caravan update` to download it, then restart the server. Settings update themselves and keep your changes.

For fully automatic downloads, type `/caravan set updates auto`. Set it to `off` to never check. Checking only contacts GitHub and sends nothing about your server.

### Commands

For everyone:

| Command | What it does |
| --- | --- |
| `/caravan` | Where the caravan is |
| `/caravan pay` | Pay the ransom and clear your name |
| `/caravan help` | List the commands |

For admins (permission `caravan.admin`, ops by default):

| Command | What it does |
| --- | --- |
| `/caravan come` | Call the caravan, or restock it when next to the settled one |
| `/caravan go` | Send the nearest one away, and end its long stay. `go all` for every one |
| `/caravan stay [days]` | Settle here and restock every few days |
| `/caravan give <item>` | Get a special item |
| `/caravan price <item> [emeralds]` | Check or change a price |
| `/caravan add <emeralds>` | Sell the item in your hand |
| `/caravan set [setting] [value]` | See or change settings |
| `/caravan update` | Check for and download a new version |
| `/caravan reload` | Reload the settings files |

### Settings

Names, descriptions and gossip are written right in the files, in your chosen language.

- `config.yml`: the basics, enough for most servers
- `advanced.yml`: finer control
- `items/`: special items. Copy `example.yml` to add your own

The ones people change most. `/caravan set` works too:

| Setting | What it does | Default |
| --- | --- | --- |
| `language` | Language | `zh_tw` |
| `visits` | How often they come: `off`, `few`, `normal`, `many` | `normal` |
| `max-caravans` | Most caravans at once | 3 |
| `stay-minutes` | Minutes they stay | 12 |
| `price-level` | Price multiplier, 0.5 is half price | 1 |
| `guard-strength` | How tough guards are, 0 for no guards | 1 |
| `bounty`, `revenge` | Bounty and avengers | on |

More: [item list](docs/ITEMS.md), [customizing](docs/CUSTOMIZE.md), [changelog](CHANGELOG.md)

### Questions

**No caravan shows up?**
The plugin rolls every 10 minutes with a 25% chance, higher where players gather. Camps need natural ground in the overworld, away from buildings. Type `/caravan come` to see one now, or `/caravan set visits many` for more visits.

**Didn't see the message?**
Only players within 500 blocks get it. Set `announce.distance` to 0 in `advanced.yml` to tell everyone.

**Robbed them and now everything costs more?**
Type `/caravan pay` to pay the ransom, or wait three visits.

**Do monster sacks damage builds?**
The creepers inside do. Turn off `monster-sacks` if you don't want that.

**Removing the plugin?**
Type `/caravan go all`, stop the server, then delete the file. Items people bought keep working.

**Broke a settings file?**
Delete it and type `/caravan reload` to get the defaults back.

### For developers

- Other plugins can add their own merchants. See [customizing](docs/CUSTOMIZE.md#其他插件加商人-merchants-from-other-plugins)
- To build it yourself, install JDK 25 and Maven, then run `mvn package`
- Want to help? Start with [CONTRIBUTING.md](CONTRIBUTING.md)

## 圖片 Pictures

依照遊戲裡的文字畫的，不是遊戲截圖。
Drawn from the in-game text. These are not screenshots.

![有趣的商品 Fun items](docs/fun-items.png)

![詞條裝備的六種品質 Six tiers of gear](docs/gear-tiers.png)

![隨機藥水 Random potions](docs/potion-roll.png)

## 授權 License

Copyright (C) 2026 qian2

以 [GPL v3](LICENSE) 授權：可以自由使用、修改、散布，但散布改過的版本時，要用同樣的授權公開原始碼，並保留作者名稱。

Licensed under the [GNU GPL v3](LICENSE). You may use, change and share it. If you share a changed version, publish its source under the same license and keep the author's name.

頭顱材質不屬於本授權範圍，權利屬於原作者。Head textures are not covered by this license and belong to their creators.

## 素材來源 Credits

裝飾頭顱的材質代碼來自 [Minecraft-Heads.com](https://minecraft-heads.com)，經由 [TheLuca98/MinecraftHeads](https://github.com/TheLuca98/MinecraftHeads) 查詢。

Decorative head textures come from [Minecraft-Heads.com](https://minecraft-heads.com), looked up through [TheLuca98/MinecraftHeads](https://github.com/TheLuca98/MinecraftHeads).
