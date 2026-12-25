# 更新紀錄 Changelog

## 2.21.0
- 同一個世界可以同時有好幾支商團。大家分散在不同地方時，每一群各自判定；人多，或有人待超過 20 分鐘的地方機會比較大。`config.yml` 的 `max-caravans` 是上限，預設 3 支，不含長期駐點的那支
- 長期駐點以後，別的地方照樣會有隨機來訪的商團
- 新商品「召團號角」：吹了約 8 秒後商團就會來，每個人 2 小時一次。附近已經有商團時只會指路。拔掉插件就是普通的山羊角
- 特價：每 4 分鐘挑一樣沒人買的東西便宜 20～40%，商人會自己喊，交易畫面會劃掉原價
- 八卦多了 23 句，專門講賣不掉和特價的東西
- `/caravan` 會列出所有商團；`/caravan go` 請走最近的，`go all` 全部請走
- 紮營通知只給 500 格內的人；復仇隊只找附近的搶匪

**English**

- One world can have several caravans at once. Each group of players rolls separately, with better odds for crowds and for places someone has stayed over 20 minutes. `max-caravans` sets the limit, 3 by default
- A settled caravan no longer blocks visitors elsewhere
- New Caravan Horn: a caravan arrives about 8 seconds after you blow it, once every 2 hours per player. It only points the way if one is already near, and is a plain goat horn without the plugin
- Sales: every 4 minutes one unsold item drops 20-40%, with the old price crossed out
- 23 new gossip lines about unsold goods and sales
- `/caravan` lists every caravan, `/caravan go` sends the nearest away, `go all` sends them all
- Camp messages reach players within 500 blocks, and avengers only look for raiders nearby

## 2.20.1
- 駐點時打 `/caravan come` 會馬上換一批新貨，之前只會說已經有商團了
- 下載新版後還沒重開，又有更新的版本時，`/caravan update` 會抓最新的那個
- 手動在設定檔寫 `visits: off` 或 `updates: off` 之後，用指令改得回來
- `stay` 放不下時不會偷改換貨天數，也不能填超過 1000 天
- `price`、`add` 最高 1152 綠寶石；`weight` 亂填會提醒，不再默默略過
- `give gear` 填錯裝備種類會列出可以填的，不再隨便給一件
- `set language` 只收真的有的語言，打 `en` 會當成 `en_us`
- 同一樣東西再 `add` 一次是改價格，不會變成兩份
- 指令說明的欄位改成伺服器的語言

**English**

- `/caravan come` restocks a settled caravan right away
- `/caravan update` picks up a newer version even before the last one is installed
- `visits: off` and `updates: off` written by hand can be changed back with commands
- `stay`, `price`, `add`, `weight`, `give gear` and `set language` check their input properly
- Adding the same item twice changes its price instead of listing it twice
- Command hints use the server language

## 2.20.0
- 第二貨幣重選，以礦石為主：鑽石、鑽石磚、獄髓碎片、獄髓錠、獄髓磚，再加地獄之星
- 不再收唱片、海靈核心、海綿、海洋之心、回聲碎片、回溯羅盤、附魔金蘋果、鞘翅、烽火台、重錘、龍蛋
- 想加回來，`advanced.yml` 的 `barter.items` 有列建議數字

**English**

- New second currency based on ores: diamonds, diamond blocks, netherite scrap, ingots and blocks, plus nether stars
- Discs, sponges, elytra and other items are no longer accepted. `barter.items` lists suggested values if you want them back

## 2.19.3
- 不祥試煉鑰匙不再當第二貨幣，賣價改回原本的約 18 綠寶石

**English**

- Ominous trial keys are no longer a second currency, and cost about 18 emeralds again

## 2.19.2
- 不祥試煉鑰匙折抵從 16 提高到 40 綠寶石，同樣的東西收的鑰匙大約少一半以上
- 商團賣的不祥試煉鑰匙也跟著變貴（約 18 → 44），避免買來轉手就賺

**English**

- Ominous trial keys count for 40 emeralds instead of 16, and cost more to buy

## 2.19.1
- 修正：Spigot 上打 `/caravan stay`，如果貨架上有會隨機傳送的商品（例如替身紙人），會跳出錯誤，駐點也存不起來
- 存不起來的單一商品不會再影響整個商團
- 補上 `guests` 設定的說明文字

**English**

- Fixed `/caravan stay` failing on Spigot when a teleporting item was for sale
- One item that cannot be saved no longer affects the rest
- Added the missing explanation for `guests`

## 2.19.0
- 其他插件的商人可以進營地了。裝了隨機釣魚（RandomFishing），就會多一位魚販，用特別的魚換東西
- 被通緝的人，魚販也會多收
- `config.yml` 新增 `guests` 開關
- 給開發者：`CaravanStockEvent` 可以加商人，`CaravanApi.item` 可以拿商團的商品，寫法在 `docs/CUSTOMIZE.md`

**English**

- Other plugins can add merchants. RandomFishing brings a fishmonger who trades for rare fish
- Wanted players pay the fishmonger more too
- New `guests` switch in `config.yml`
- For developers: `CaravanStockEvent` and `CaravanApi.item`, see `docs/CUSTOMIZE.md`

## 2.18.0
- 自動更新：開機和每天檢查一次 GitHub，有新版會通知管理員，打 `/caravan update` 就下載，重開伺服器換上
- `config.yml` 新增 `updates`：`notify` 只通知（預設）、`auto` 自動下載、`off` 不檢查
- 採用 GPL v3 授權

**English**

- Update checks at startup and once a day. `/caravan update` downloads, and a restart installs it
- New `updates` setting: `notify`, `auto` or `off`
- Licensed under the GPL v3

## 2.17.0
- 護身符 1 → 14 種：四種替你死一次，九種拿在副手有用（跳更高、手更長、變大、變小……）
- 盲盒 1 → 10 種：寶石、陶片、紋飾、神秘蛋、便當、花苗、怪物頭、旗幟圖案、垃圾桶
- 坐騎 4 → 12 種：空中巴士、巨人馬、口袋馬、夜行馬、熔岩計程車、賽車豬……
- 旗幟 7 → 16 種，舊的星夜旗、王室旗、深林旗重新設計
- 裝飾頭顱 50 → 90 種，頭顱組合包 16 → 30 組
- 動物大小從 10% 到 500%，越極端越少見
- 附魔有機會超過原版上限 2 級，品質越高機會越大
- 設定檔直接寫名字和說明，不再是代號；換語言時會跟著換，你改過的保留
- 說明文件改成中英對照

**English**

- Charms 1 to 14, blind boxes 1 to 10, mounts 4 to 12, banners 7 to 16
- Decorative heads 50 to 90, head sets 16 to 30
- Animals from 10% to 500% size
- Enchantments can go two levels above the vanilla limit
- Settings files show real names and text instead of codes
- Bilingual docs

## 2.16.0
- 搶貨車：護衛全滅，商人丟下一箱貨逃走，大約是這批一般商品總價的 20%，不含龍蛋和要用稀有物換的商品
- 通緝：搶過的人接下來三趟買東西貴 50%，也會被懸賞。付贖金就一筆勾銷：對隊長蹲下右鍵，或 `/caravan pay`
- 別的玩家打倒通緝犯，可以領贖金的一半
- 復仇隊：下一趟護衛更多更硬，隊長有血條，看到搶匪會先給 15 秒付贖金。每多搶一次更強，最高 3 級，打贏掉更多貨
- 商人會聊誰搶過他們，搶了幾次
- `config.yml` 新增 `bounty`、`revenge` 開關，細節在 `advanced.yml` 的 `raid`

**English**

- Beat every guard and the merchants drop a crate worth about 20% of the regular goods
- Raiders pay 50% more for three visits and have a bounty on them. Pay the ransom to clear it
- Beat a wanted player to collect half the ransom
- Avengers come with the next visit, stronger after each raid
- Merchants talk about who robbed them
- New `bounty` and `revenge` switches

## 2.15.0
- 每批都有一位收購員，一次收 8 樣東西，商隊長不再兼收購
- 新商人：裝備商，65% 機率會來，帶 4～6 件詞條裝備
- 閒聊多 6 種話題：玩家現況、兩人互比、貨架與行情、天氣、39 個主題的旅途見聞、怪談與商人日常
- 每種話題多常出現可以在 `advanced.yml` 的 `gossip-talk.kinds` 調

**English**

- A buyer comes with every visit and takes 8 kinds of items
- New merchant: the armorer
- Six more kinds of gossip, adjustable in `gossip-talk.kinds`

## 2.14.1
- 裝備名稱不用間隔號了，改成「恆久的隕星」

**English**

- Removed the separator dot from gear names

## 2.14.0
- 頭目有血條：用原版血條，靠近才顯示，顏色照難度
- 每位商人多賣「換一批貨」，買了當場換掉整架商品，同一位商人越換越貴
- 魔王和史萊姆王怪物包也有名字和血條，魔王改掉戰利品箱
- 不再需要語言資源包，文字統一由 `config.yml` 的 `language` 決定；移除 `/caravan pack` 和 `resource-pack` 設定

**English**

- Bosses have health bars
- Every merchant sells Fresh Stock, which swaps the whole shelf
- The language resource pack is gone. `language` in `config.yml` decides everything

## 2.13.0
- 挑戰怪物包的頭目改掉一個戰利品箱，內容照難度重新配過，價值大約是買價的 2～4 倍
- 箱子裡附幾個沒開過的寶箱，放下打開才決定內容
- 袋子的說明會寫頭目可能帶著什麼
- 新增好寫的 `drops` 和 `chests` 設定，不用再改原版資料

**English**

- Challenge bosses drop a loot crate worth about 2-4 times the price
- Simple `drops` and `chests` settings

## 2.12.1
- 裝備的詞條一律寫在名字前面，例如「恆久・隕星」，介紹只留品質
- 修正：玩家在營地裡站著不動時，商人會一直停在他旁邊，整個營地慢慢停擺
- 修正：打架時偶爾有一位商人沒地方躲
- 新增 `docs/ITEMS.md` 完整商品表

**English**

- Gear bonuses come before the name
- Fixed merchants freezing around a player who stands still
- Fixed a merchant sometimes having nowhere to hide in a fight
- Added `docs/ITEMS.md`

## 2.12.0
- 商人會牽著這批要賣的動物，買走就跟著消失（`camp.animals`）
- 建材箱 20 種：和風町家、朱紅神社、歐式莊園、精靈森林……放下就能打開，建築師專賣
- 頭顱組合包多 6 種
- 怪物包多 10 種，挑戰怪物包多 5 種
- 八卦多 35 種，商人聚在一起時也會聊，另一位會接話
- 終界之眼、終界珍珠、鐘、命名牌、終界箱、漏斗等重新訂價

**English**

- Merchants lead the animals they sell
- 20 building crates, 6 head sets, 10 monster sacks, 5 challenge sacks and 35 gossip lines
- New prices for ender eyes, bells, name tags and more

## 2.11.1
- 龍蛋底價從 300 提高到 1000 綠寶石，一樣要搭配稀有物品
- 獄髓錠、獄髓磚、獄髓裝備、海靈核心、凋零骷髏頭、鐵砧、金蘋果照材料成本重新訂價
- 超過 700 綠寶石的商品不會再因為放不下而少收錢

**English**

- Dragon egg base price 300 to 1000 emeralds
- New prices for netherite, conduits, anvils and golden apples based on materials
- Items above 700 emeralds are no longer undercharged

## 2.11.0
- 營地活起來了：商人會烤火、餵羊駝、翻貨車、找同伴聊天，護衛會巡邏
- 客人靠近或看著商人時，他會停下來轉身招呼，交易中不會走開
- 護衛反擊時，商人會躲到帳篷後面
- 可以用 `config.yml` 的 `lively` 關掉，速度和人數在 `advanced.yml` 的 `camp`

**English**

- Merchants stroll and chat, guards patrol
- Merchants greet nearby customers and hide during fights
- `lively` turns it off

## 2.10.1
- 修正：Spigot 上抽到詞條護甲時，商團整個出不來（`Modifier is already applied`）
- 有商品做不出來時只跳過那一件，不影響整團

**English**

- Fixed bonus armor stopping the caravan from appearing on Spigot
- A broken item is skipped instead of stopping everything

## 2.10.0
- 支援 Spigot：之前在 Spigot 上會出現 `NoClassDefFoundError: net/kyori/adventure` 而載入失敗
- Spigot 上的小差別：商人名牌用設定檔的語言，不會依玩家語言切換；藏寶圖沒有地形預覽

**English**

- Spigot support

## 2.9.1
- 修正：詞條重錘和三叉戟賣得比普通的還便宜，現在從普通版的價格往上加（`affix.plus-plain-price`）
- 特產不再賣按鈕、門、半磚這類零件（`themes.skip`）
- 貨太少的主題補了更多特產

**English**

- Fixed maces and tridents with bonuses being cheaper than plain ones
- Small parts such as buttons are no longer specialties

## 2.9.0
- 生態域主題：每趟從 39 個主題中抽一個，涵蓋所有生態域（含地獄、終界、海洋、洞窟），整團商人都帶那裡的特產，帳篷顏色也跟著變
- 商團只在主世界的地面紮營，移除地獄、終界、海底營地和三位專屬商人
- 裝備有自己的名字了，共 144 個，可以在 `advanced.yml` 的 `affix.names` 改
- 詞條不死圖騰大幅降價，而且只收綠寶石；盾牌和小飾品漲價
- 小飾品移除終界之眼，因為右鍵會用掉

**English**

- 39 biome themes with local goods and tent colors
- Camps only appear on land in the overworld
- 144 gear names
- Cheaper totems, dearer shields and trinkets

## 2.8.0
- 商團會去地獄、終界和海底紮營，帳篷和營火會換樣子，可以在 `config.yml` 的 `visit` 關掉
- 新商人：地獄行商、終界行商、深海行商，偶爾也會來主世界
- 地獄五種生態域和終界的特產
- 副手詞條裝備：不死圖騰、盾牌、小飾品

**English**

- Camps in the Nether, the End and underwater, with their own merchants (removed in 2.9.0)
- Totems, shields and trinkets with bonuses

## 2.7.1
- 詞條裝備的材質和底子附魔跟著品質走，不再每件都是滿附魔獄髓
- 新增詞條矛，和「突刺」詞條
- 怪物頭顱不再當通用貨幣，特殊商品照舊
- 便宜的詞條裝備只收綠寶石

**English**

- Gear material and enchantments follow its quality
- Spears with bonuses
- Monster heads are no longer a general currency

## 2.7.0
- 特製藥水 10 種：飛天、石像、跳蚤……
- 丟丟樂 9 種：砸臉蛋糕、河豚手榴彈……
- 管理員點心 11 種：可以吃的指令方塊、基岩……
- 挑戰怪物包 5 級，給滿裝的玩家打
- 隨機藥水會超等級，13 種好組合有自己的名字
- 對商團丟藥水等於動手，而且無效
- 八卦、藏寶圖、裝備底子、藥水名字等全部可以在設定檔改，說明在 `docs/CUSTOMIZE.md`
- 修正：放出來的寵物不會再叫「某某生怪蛋」

**English**

- 10 special brews, 9 throwables, 11 admin snacks and 5 challenge sacks
- Random potions can go above normal levels
- Nearly everything can be edited in the settings files
- Throwing potions at the caravan counts as an attack

## 2.6.1
- 便宜雜物大幅減少，稀有商品更常出現
- 同一批裡不同商人不會賣一樣的東西
- 鐵磚、金磚、金屬粒的價格跟錠一致，不會拆開比較划算
- 不再賣空白的煙火星和吹不出聲音的山羊角

**English**

- Less cheap clutter, more rare goods, no duplicates between merchants
- Fixed prices of metal blocks and nuggets

## 2.6.0
- 每個商人賣的東西變多，大約多一半
- 藏寶圖：遠古城市、試煉密室、林地府邸、海底神殿
- 坐騎：千里馬、跳跳馬、千里驢、耐操騾子
- 8 套造型盔甲座，放下就穿好整套
- 唱片盲盒
- 修正：望遠鏡收購價過高

**English**

- Merchants carry about half as many goods again
- Treasure maps, mounts, dressed armor stands and mystery discs
- Fixed the buying price of spyglasses

## 2.5.0
- 收購單：每批貨高價收一樣東西，玩家可以賣給商人賺綠寶石
- 商人會講在線玩家的八卦，全部來自遊戲統計

**English**

- Merchants buy one item per visit at a good price
- Gossip about online players from game statistics

## 2.4.2
- `config.yml` 補上三個開關：裝飾頭顱、線上玩家的頭顱、極致雞尾酒

**English**

- Switches for decorative heads, player heads and the furious cocktail

## 2.4.1
- 修正：福袋和怪物包在新版可能會先被看到內容
- 打錯指令或設定名稱時，會提示最接近的
- 設定填超出範圍的數字會被擋下來，並告訴你能填多少
- 物品名稱依玩家的遊戲語言顯示，`/caravan set` 每項都有說明
- 修正剩餘時間多算 1 分鐘

**English**

- Fixed lucky bags and monster sacks showing their contents
- Typos in commands get a suggestion, and out-of-range settings are refused
- Fixed the remaining time being a minute too long

## 2.4.0
- `/caravan stay`：讓商團長期駐點，每過幾天換一批貨
- 更新插件時自動換新設定檔，改過的地方會保留

**English**

- `/caravan stay` for a long stay with regular restocks
- New settings are added on update and your changes are kept

## 2.3.1
- 線上玩家的頭顱改由古物商和珍奇商賣，至少兩人在線才會出現

**English**

- Player heads moved to the antique and curio merchants, and need two players online

## 2.3.0
- 50 種裝飾頭顱和 10 種頭顱組合包，由建築師專賣
- 極致雞尾酒：一次給齊所有藥水效果

**English**

- 50 decorative heads, 10 head sets and the furious cocktail

## 2.2.0
- 樂器分四種稀有度，要用相關的東西加綠寶石換

**English**

- Instruments come in four rarities and need a related item to trade

## 2.1.0
- 新商人：建築師
- 隱形展示框、盔甲座小物、異國旗幟、怪聲樂器、長不大的動物
- `/caravan add`：把手上的東西加進商品

**English**

- New merchant: the builder
- Invisible frames, armor stands, banners, silly instruments and animals that never grow up
- `/caravan add`

## 2.0.0
- 設定檔改成簡單版，細項移到 `advanced.yml`
- 指令改得更直覺

**English**

- Simpler settings, with details moved to `advanced.yml`
- Easier commands

2.0.0 以前的原始碼沒有保留。2.0.0、2.1.0、2.3.0 是由當時的修改腳本還原的，可能和當時發出的檔案有極小差異。

Source code from before 2.0.0 was not kept. 2.0.0, 2.1.0 and 2.3.0 were rebuilt from the edit scripts of the time and may differ slightly from what was released.
