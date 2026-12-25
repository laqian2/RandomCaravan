# Customizing

[繁體中文](CUSTOMIZE.md) | **English**

Edit, then run `/caravan reload`. No restart and no code needed.

## I want to change…

| What | Where |
| --- | --- |
| Switches, prices, visits | `config.yml` |
| Merchants and what they sell | `advanced.yml` → `merchants.types` |
| How often each category shows up | `advanced.yml` → `oddities.weights` |
| Rarity and price of an item | `advanced.yml` → `weights`, or `/caravan price <item> <price>` |
| Second currency | `advanced.yml` → `barter` |
| Common to rare ratio | `advanced.yml` → `tier-chance` |
| Buy orders | `advanced.yml` → `wanted.items` |
| How many caravans, spacing, crowd bonus | `max-caravans` in `config.yml`, `advanced.yml` → `spawn` |
| Caravan Horn | `items/horn.yml`, `advanced.yml` → `horn` |
| Sales | `advanced.yml` → `sale` |
| Guards | `advanced.yml` → `guards` |
| Raids, wanted prices, avengers | `advanced.yml` → `raid` |
| Price of Fresh Stock | `advanced.yml` → `reroll` |
| Tents, campfire, strolling, people in smaller camps, camp looks | `advanced.yml` → `camp` |
| Who hears about them | `advanced.yml` → `announce` |
| Gossip | `advanced.yml` → `gossip-talk.lines` |
| Treasure maps, datapack structures too | `advanced.yml` → `treasure-map.list` |
| Gear material, enchantments, quality | `advanced.yml` → `affix` |
| Lucky bags, souvenirs | `advanced.yml` → `lucky-bag`, `oddities.souvenirs` |
| Boss drops | `drops` and `chests` under `boss` in `items/challenge.yml` |
| Building crates | `items/kit.yml`, just write "item count" and the price is worked out for you |
| Biome themes | `advanced.yml` → `themes` |
| Gear names | `advanced.yml` → `affix.names` |
| Random potion effects, combos, names | `items/potion.yml` |
| Blind box contents | `items/box.yml` |
| Charm powers | `offhand` in `items/charm.yml` |
| Animal sizes | `advanced.yml` → `pets` |
| Any special item | The file with the same name in `items/` |
| Chat messages, or a new language | `lang/xx_xx.json`, only the lines you change |

## Adding goods

1. **Easiest**: hold the item in game and type `/caravan add 20`.
2. **In a file**: add `my_goods.yml` to `items/`. Copy from `example.yml`, which has nine samples. The file name becomes a new category.
3. In `advanced.yml`, add `my_goods: 20` under `oddities.weights`, then list `my_goods` in the `oddities` of the merchants who should sell it.

A broken item is skipped, and the console says which one and why.

## Adding a merchant

```yaml
merchants:
  types:
    fisher:
      name: "Fisher"
      goods: '.*FISH|COD|SALMON|FISHING_ROD|KELP'
      oddities: [food, toss]
      gear: false
```

The whole `merchants.types` section is used as written, so merchants you delete stay gone.

## Renaming things

Item names and descriptions are right there in `items/`. Gossip, gear names and merchant names are in `advanced.yml`. Just edit the words.

Chat messages and affix names go in a language file instead, e.g. `lang/en_us.json`:

```json
{ "caravan.house.0": "My Trading House" }
```

Keys are listed in `src/main/resources/lang`. Run `/caravan reload` afterwards. New goods use the new text.

## Merchants from other plugins

1. Compile against `RandomCaravan.jar`. Do not bundle it.
2. Add `softdepend: [RandomCaravan]` to your `plugin.yml`.
3. Register this listener only when the caravan is installed.

```java
@EventHandler
public void onStock(CaravanStockEvent e) {
    MerchantRecipe r = new MerchantRecipe(CaravanApi.item("box"), 3);
    r.addIngredient(new ItemStack(Material.COD, 8));
    e.addStall("fisher", "Fisher", List.of(r));
}
```

Up to 3 in a full camp, 2 in a medium one, 1 in a small one. The merchant carries the tag `caravan_guest_fisher`. The caravan handles protection, wanted prices and saving.

`CaravanApi.item` accepts any category in `items/`, `lucky-bag`, or `gear` with a tier.

`CaravanApi.travelers()` lists every caravan on the road: position, destination, its name, and whether it is camping. It works even when nobody is near them.

## Still in code

- Affix types: can be disabled or retuned, not added
- The shape of tents and the wagon (fabric and number can be changed, or turned off)
- The number of diaries, though the text can be changed in the language files
