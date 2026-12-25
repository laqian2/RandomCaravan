# 自訂說明

**繁體中文** | [English](CUSTOMIZE.en.md)

改完打 `/caravan reload` 就生效，不用重開伺服器，也不用改程式。

## 我想改…

| 想改什麼 | 去哪裡 |
| --- | --- |
| 開關、價格、多久來一次 | `config.yml` |
| 商人種類和各自賣什麼 | `advanced.yml` → `merchants.types` |
| 哪種商品比較常出現 | `advanced.yml` → `oddities.weights` |
| 某樣物品的稀有度和價格 | `advanced.yml` → `weights`，或 `/caravan price 物品 價格` |
| 第二貨幣：鑽石、獄髓 | `advanced.yml` → `barter` |
| 普通和稀有商品的比例 | `advanced.yml` → `tier-chance` |
| 收購單 | `advanced.yml` → `wanted.items` |
| 幾支商團、隔多遠、人多的加成 | `config.yml` 的 `max-caravans`、`advanced.yml` → `spawn` |
| 召團號角 | `items/horn.yml`、`advanced.yml` → `horn` |
| 特價 | `advanced.yml` → `sale` |
| 護衛人數、血量、傷害 | `advanced.yml` → `guards` |
| 搶劫、通緝、復仇隊 | `advanced.yml` → `raid` |
| 換一批貨的價格 | `advanced.yml` → `reroll` |
| 帳篷、營火、走動，中營和小營的人數、營地樣子 | `advanced.yml` → `camp` |
| 通知範圍和聲音 | `advanced.yml` → `announce` |
| 八卦內容 | `advanced.yml` → `gossip-talk.lines` |
| 藏寶圖地點，含資料包結構 | `advanced.yml` → `treasure-map.list` |
| 詞條裝備的材質、附魔、品質 | `advanced.yml` → `affix` |
| 福袋、紀念品 | `advanced.yml` → `lucky-bag`、`oddities.souvenirs` |
| 挑戰包頭目掉落 | `items/challenge.yml` 裡 `boss` 的 `drops` 和 `chests` |
| 建材箱 | `items/kit.yml`，寫「物品 數量」就好，價格會自動算 |
| 生態域主題 | `advanced.yml` → `themes` |
| 裝備名字 | `advanced.yml` → `affix.names` |
| 隨機藥水的效果、組合、名字 | `items/potion.yml` |
| 盲盒內容 | `items/box.yml` |
| 護身符能力 | `items/charm.yml` 的 `offhand` |
| 動物大小 | `advanced.yml` → `pets` |
| 任何特殊商品 | `items/` 裡同名的檔案 |
| 聊天訊息、新語言 | `lang/xx_xx.json`，只寫要改的那幾行 |

## 加自己的商品

1. **最簡單**：在遊戲裡拿著東西打 `/caravan add 20`。
2. **寫檔案**：在 `items/` 新增 `my_goods.yml`，格式抄 `example.yml`，裡面有九種範例。檔名會自動變成一個新類別。
3. 在 `advanced.yml` 的 `oddities.weights` 加上 `my_goods: 20`，再把 `my_goods` 寫進想賣它的商人的 `oddities`。

壞掉的商品只會被略過，後台會告訴你是哪一個、哪裡錯。

## 加一種商人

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

## 改名字

商品的名字和說明直接寫在 `items/` 的檔案裡，八卦、裝備名字、商人名字在 `advanced.yml`，改字就好。

聊天訊息和詞條名稱要另外放 `plugins/RandomCaravan/lang/zh_tw.json`：

```json
{ "caravan.house.0": "我的商會" }
```

代號可以在原始碼的 `src/main/resources/lang` 找到。改完打 `/caravan reload`，之後進的貨就會用新文字。

## 其他插件加商人

1. 編譯時用 `RandomCaravan.jar` 當函式庫，不要包進你的插件。
2. 在你的 `plugin.yml` 加上 `softdepend: [RandomCaravan]`。
3. 只在有裝商團時才註冊下面這個監聽。

```java
@EventHandler
public void onStock(CaravanStockEvent e) {
    MerchantRecipe r = new MerchantRecipe(CaravanApi.item("box"), 3);
    r.addIngredient(new ItemStack(Material.COD, 8));
    e.addStall("fisher", "漁夫", List.of(r));
}
```

大營最多 3 位，中營 2 位，小營 1 位。商人身上會有 `caravan_guest_fisher` 標籤，可以用來認人。被打、通緝加價、駐點存檔都由商團處理。

`CaravanApi.item` 可以拿：`items/` 的任何類別、`lucky-bag`、`gear rare`（`junk`、`fine`、`rare`、`epic`、`legendary`、`mythic`）。

`CaravanApi.travelers()` 會列出所有趕路的商團：現在位置、目的地、目的地名字、是不是正在紮營。附近沒人時也查得到。

## 還是寫在程式裡的

- 詞條的種類（可以停用、改數值，但不能新增）
- 帳篷和貨車的造型（可以改布料、數量、關掉）
- 旅人日記的集數，內容可用語言檔改
