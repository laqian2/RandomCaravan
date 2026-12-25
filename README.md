# RandomCaravan 旅行商團

[中文](#中文) | [English](#english)

支援 Paper、Spigot 26.3｜Supports Paper and Spigot 26.3

作者 Author：qian2

![營地示意圖 Camp](docs/camp.png)

## 中文

一支會隨機出現的旅行商團：帳篷、營火、一群商人，每次帶來的貨物和價格都不一樣。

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

1. 把 `release/RandomCaravan.jar` 放進伺服器的 `plugins` 資料夾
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

更多說明：[商品總表](docs/ITEMS.md)、[自訂說明](docs/CUSTOMIZE.md)、[更新紀錄](CHANGELOG.md)

![有趣的商品 Fun items](docs/fun-items.png)

## English

A travelling caravan that shows up at random: tents, a campfire and a group of merchants, with different goods and prices every time.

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

1. Put `release/RandomCaravan.jar` in your server's `plugins` folder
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

More: [item list](docs/ITEMS.md), [customizing](docs/CUSTOMIZE.md), [changelog](CHANGELOG.md)

## 授權 License

Copyright (C) 2026 qian2

以 [GPL v3](LICENSE) 授權：可以自由使用、修改、散布，但散布改過的版本時，要用同樣的授權公開原始碼，並保留作者名稱。

Licensed under the [GNU GPL v3](LICENSE). You may use, change and share it. If you share a changed version, publish its source under the same license and keep the author's name.

頭顱材質不屬於本授權範圍，權利屬於原作者。Head textures are not covered by this license and belong to their creators.

## 素材來源 Credits

裝飾頭顱的材質代碼來自 [Minecraft-Heads.com](https://minecraft-heads.com)，經由 [TheLuca98/MinecraftHeads](https://github.com/TheLuca98/MinecraftHeads) 查詢。

Decorative head textures come from [Minecraft-Heads.com](https://minecraft-heads.com), looked up through [TheLuca98/MinecraftHeads](https://github.com/TheLuca98/MinecraftHeads).
