# RandomCaravan 旅行商團

Paper 和 Spigot 26.3 都能用的插件，作者 qian2。

會隨機出現的旅行商團：帳篷、營火、一群商人，貨物和價格每次都不一樣。全部用原版機制做成，拔掉插件後買到的東西照樣能用，存檔不受影響。

![營地示意圖](docs/camp.png)

> 目前只在模擬環境測過，還沒在正式伺服器完整驗證，請先用測試服試。

## 特色

- 用綠寶石交易，越稀有越貴，價格會隨買氣浮動
- 很稀有的東西要拿別的稀有物品加綠寶石換，例如龍蛋
- 隨機詞條裝備，也有搞笑的爛詞條
- 建築師賣裝飾頭顱、整套組合包和主題建材箱
- 商人會牽著要賣的動物，買走就消失
- 藏寶圖、千里馬、造型盔甲座、唱片盲盒
- 怪聲樂器、造型食物、怪物包、迷你和巨大寵物、福袋
- 商人會在營地裡走動、烤火、聊天，護衛會巡邏
- 打商人的話，護衛會整群反擊。搶得贏就有一箱貨，但會被通緝，下次還有復仇隊
- 每批都有一位收購員，可以把東西賣給他賺綠寶石
- 商人會閒聊：玩家的真實八卦、今天的好貨、旅途見聞、怪談
- 每趟來自不同的生態域，整團都帶那裡的特產，地獄、終界、深海都有
- 可以隨機來訪，也可以長期駐點、定期換貨
- 不想要這批貨？跟商人買「換一批貨」，當場換一整架
- 繁中、簡中、英文、日文，在設定檔選一種

## 安裝

1. 把 `release/RandomCaravan.jar` 放進 `plugins` 資料夾
2. 重開伺服器，設定檔會自動產生
3. 預設是繁體中文，想換就改 `config.yml` 的 `language`

更新時換掉 jar 就好。沒改過的設定檔會自動換新，改過的會保留你改的地方。

## 指令

| 指令 | 用途 |
| --- | --- |
| `/caravan where` | 商團在哪裡（所有人可用） |
| `/caravan help` | 看所有指令（所有人可用） |
| `/caravan pay` | 付贖金，取消通緝（所有人可用） |
| `/caravan come` | 叫商團過來 |
| `/caravan stay [天數]` | 長期住在這裡，每幾天換一批貨 |
| `/caravan go` | 叫商團離開，也會取消駐點 |
| `/caravan give <東西>` | 拿特殊商品 |
| `/caravan price <物品> [綠寶石]` | 查價格或改價格 |
| `/caravan add <綠寶石>` | 把手上的東西加進商品 |
| `/caravan set [設定] [新的值]` | 看設定或改設定 |
| `/caravan reload` | 重新載入設定檔 |

管理指令需要權限 `caravan.admin`，預設只有 OP 有。

![有趣的商品](docs/fun-items.png)

## 設定檔

全部特殊商品看 [商品總表](docs/ITEMS.md)。想自己改商品、商人、八卦或文字，看 [自訂說明](docs/CUSTOMIZE.md)。

- `config.yml`：基礎設定，看這個就夠了
- `advanced.yml`：想調更細再看
- `items/`：特殊商品，照 `example.yml` 就能加自己的

## English

A travelling merchant caravan for Paper 26.3, made by qian2. It shows up at random with random goods and weight-based emerald prices, or settles in one spot with `/caravan stay`. Everything uses vanilla mechanics, so items keep working if the plugin is removed. Drop the jar in `plugins`, restart, and type `/caravan help`.

So far it has only been tested in a simulated environment. Please try it on a test server first.

## 素材來源 Credits

裝飾頭顱的材質代碼來自 [Minecraft-Heads.com](https://minecraft-heads.com)，經由 [TheLuca98/MinecraftHeads](https://github.com/TheLuca98/MinecraftHeads) 查詢。
