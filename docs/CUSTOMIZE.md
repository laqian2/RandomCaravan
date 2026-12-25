# 自訂說明 Customizing

改完打 `/caravan reload` 就生效，不用重開伺服器，也不用改程式。
Edit, then run `/caravan reload`. No restart and no code needed.

## 我想改… / I want to change…

| 想改什麼 What | 去哪裡 Where |
| --- | --- |
| 開關、價格、多久來一次 Switches, prices, visits | `config.yml` |
| 商人種類和各自賣什麼 Merchants and what they sell | `advanced.yml` → `merchants.types` |
| 哪種商品比較常出現 How often each category shows up | `advanced.yml` → `oddities.weights` |
| 某樣物品的稀有度和價格 Rarity and price of an item | `advanced.yml` → `weights`，或 `/caravan price 物品 價格` |
| 第二貨幣：鑽石、獄髓 Second currency | `advanced.yml` → `barter` |
| 普通和稀有商品的比例 Common to rare ratio | `advanced.yml` → `tier-chance` |
| 收購單 Buy orders | `advanced.yml` → `wanted.items` |
| 幾支商團、隔多遠、人多的加成 How many caravans, spacing, crowd bonus | `config.yml` 的 `max-caravans`、`advanced.yml` → `spawn` |
| 召團號角 Caravan Horn | `items/horn.yml`、`advanced.yml` → `horn` |
| 特價 Sales | `advanced.yml` → `sale` |
| 護衛人數、血量、傷害 Guards | `advanced.yml` → `guards` |
| 搶劫、通緝、復仇隊 Raids, bounty, avengers | `advanced.yml` → `raid` |
| 換一批貨的價格 Price of Fresh Stock | `advanced.yml` → `reroll` |
| 帳篷、營火、走動 Tents, campfire, strolling | `advanced.yml` → `camp` |
| 通知範圍和聲音 Who hears about them | `advanced.yml` → `announce` |
| 八卦內容 Gossip | `advanced.yml` → `gossip-talk.lines` |
| 藏寶圖地點，含資料包結構 Treasure maps, datapack structures too | `advanced.yml` → `treasure-map.list` |
| 詞條裝備的材質、附魔、品質 Gear material, enchantments, quality | `advanced.yml` → `affix` |
| 福袋、紀念品 Lucky bags, souvenirs | `advanced.yml` → `lucky-bag`、`oddities.souvenirs` |
| 挑戰包頭目掉落 Boss drops | `items/challenge.yml` 裡 `boss` 的 `drops` 和 `chests` |
| 建材箱 Building crates | `items/kit.yml`，寫「物品 數量」就好，價格會自動算 |
| 生態域主題 Biome themes | `advanced.yml` → `themes` |
| 裝備名字 Gear names | `advanced.yml` → `affix.names` |
| 隨機藥水的效果、組合、名字 Random potion effects, combos, names | `items/potion.yml` |
| 盲盒內容 Blind box contents | `items/box.yml` |
| 護身符能力 Charm powers | `items/charm.yml` 的 `offhand` |
| 動物大小 Animal sizes | `advanced.yml` → `pets` |
| 任何特殊商品 Any special item | `items/` 裡同名的檔案 |
| 聊天訊息、新語言 Chat messages, or a new language | `lang/xx_xx.json`，只寫要改的那幾行 only the lines you change |

## 加自己的商品 Adding goods

1. **最簡單 Easiest**：在遊戲裡拿著東西打 `/caravan add 20`。
   Hold the item in game and type `/caravan add 20`.
2. **寫檔案 In a file**：在 `items/` 新增 `my_goods.yml`，格式抄 `example.yml`，裡面有九種範例。檔名會自動變成一個新類別。
   Add `my_goods.yml` to `items/`. Copy from `example.yml`, which has nine samples. The file name becomes a new category.
3. 在 `advanced.yml` 的 `oddities.weights` 加上 `my_goods: 20`，再把 `my_goods` 寫進想賣它的商人的 `oddities`。
   In `advanced.yml`, add `my_goods: 20` under `oddities.weights`, then list `my_goods` in the `oddities` of the merchants who should sell it.

壞掉的商品只會被略過，後台會告訴你是哪一個、哪裡錯。
A broken item is skipped, and the console says which one and why.

## 加一種商人 Adding a merchant

```yaml
merchants:
  types:
    fisher:
      name: "漁夫"
      goods: '.*FISH|COD|SALMON|FISHING_ROD|KELP'
      oddities: [food, toss]
      gear: false
```

`advanced.yml` 裡的 `merchants.types` 是整段採用，刪掉的商人不會再出現。
The whole `merchants.types` section is used as written, so merchants you delete stay gone.

## 改名字 Renaming things

商品的名字和說明直接寫在 `items/` 的檔案裡，八卦、裝備名字、商人名字在 `advanced.yml`，改字就好。
Item names and descriptions are right there in `items/`. Gossip, gear names and merchant names are in `advanced.yml`. Just edit the words.

聊天訊息和詞條名稱要另外放 `plugins/RandomCaravan/lang/zh_tw.json`：
Chat messages and affix names go in a language file instead, e.g. `lang/en_us.json`:

```json
{ "caravan.house.0": "我的商會" }
```

代號可以在原始碼的 `src/main/resources/lang` 找到。改完打 `/caravan reload`，之後進的貨就會用新文字。
Keys are listed in `src/main/resources/lang`. Run `/caravan reload` afterwards. New goods use the new text.

## 其他插件加商人 Merchants from other plugins

1. 編譯時用 `RandomCaravan.jar` 當函式庫，不要包進你的插件。
   Compile against `RandomCaravan.jar`. Do not bundle it.
2. 在你的 `plugin.yml` 加上 `softdepend: [RandomCaravan]`。
   Add `softdepend: [RandomCaravan]` to your `plugin.yml`.
3. 只在有裝商團時才註冊下面這個監聽。
   Register this listener only when the caravan is installed.

```java
@EventHandler
public void onStock(CaravanStockEvent e) {
    MerchantRecipe r = new MerchantRecipe(CaravanApi.item("box"), 3);
    r.addIngredient(new ItemStack(Material.COD, 8));
    e.addStall("fisher", "漁夫", List.of(r));
}
```

一趟最多 3 位。商人身上會有 `caravan_guest_fisher` 標籤，可以用來認人。被打、通緝加價、駐點存檔都由商團處理。
Up to 3 per visit. The merchant carries the tag `caravan_guest_fisher`. The caravan handles protection, bounty prices and saving.

`CaravanApi.item` 可以拿：`items/` 的任何類別、`lucky-bag`、`gear rare`（`junk`、`fine`、`rare`、`epic`、`legendary`、`mythic`）。
`CaravanApi.item` accepts any category in `items/`, `lucky-bag`, or `gear` with a tier.

## 還是寫在程式裡的 Still in code

- 詞條的種類（可以停用、改數值，但不能新增）Affix types: can be disabled or retuned, not added
- 帳篷和貨車的造型（可以改布料、數量、關掉）Shape of tents and wagon
- 旅人日記的集數，內容可用語言檔改 Number of diaries, though the text can be changed
