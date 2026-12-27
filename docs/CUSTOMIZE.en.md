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

## Fields for goods

Every one has an example in `items/example.yml`. Names and lore can be one text, or one per language: `{zh_tw: "…", en_us: "…"}`.

| Field | Meaning | If left out |
| --- | --- | --- |
| `enabled` | `false` stops selling it | `true` |
| `weight` | How common it is within its file | 1 |
| `item`, `model` | The real item; look like another one | Needed, same as `item` |
| `name`, `lore` | Name and description | Vanilla |
| `rarity`, `glint`, `max-stack` | Name colour, enchanted glint, stack size | Vanilla |
| `price`, `price-each` | Base price in emeralds, added per extra item | 10 (crates by their contents), 0 |
| `amount`, `stock` | Items per trade `[least, most]`, how many times it sells | 1 |
| `barter`, `needs` | Also costs a rare item; a certain item it costs | No |
| `food`, `effects`, `teleport` | Nutrition `{nutrition, saturation, seconds}`, effects when eaten, random teleport range | Not food |
| `brew`, `tint` | Potion effects as "effect level seconds", colour | Not a potion |
| `attack`, `enchants` | Attack `{damage, speed, reach}`, enchantments | Vanilla |
| `wear`, `offhand`, `death-protection` | Where it is worn, bonuses in the off hand, saves you once | None |
| `head`, `heads` | Texture of a decorative head; a set of heads | Not a head |
| `mobs`, `count`, `nbt` | Monster sacks: which, how many, vanilla mob data | Not a sack |
| `squad`, `tier` | Squad and tier of a challenge sack. A squad takes `mob` `count` `title` `nbt` `drops` `chests` | Not a challenge |
| `box`, `crate`, `color` | Blind box contents with weights, crate contents, colour of the bag or box | None |
| `calls` | Blowing it calls a caravan | No |
| `finds` | Points to the nearest caravan while held. `item` must be `compass` | No |
| `from` | Sells an item from another plugin, written as "plugin item", such as `"RandomEncounters compass"`. Never appears without that plugin. `name`, `lore` and so on are not needed | None |
| `components` | Raw vanilla components, anything `/give` can do | None |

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

| Field | Meaning |
| --- | --- |
| `name` | The name. `lang:id` takes it from the language file |
| `goods` | Which vanilla items, as a regex of item ids |
| `oddities` | Which categories of special goods, the file names in `items/`. Empty means all |
| `gear`, `pieces` | `true` to sell gear with bonuses; how many pieces `[least, most]` |
| `specialty` | Always sells this many of one category, such as `[head 5]` |
| `comes` | % chance to come each visit. The rest share the other places |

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
