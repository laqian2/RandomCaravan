# Customizing

[繁體中文](CUSTOMIZE.md) | **English**

Edit, then run `/caravan reload`. No restart and no code needed.

## I want to change…

| What | Where |
| --- | --- |
| Switches, prices, visits | `config.yml` |
| Merchants and what they sell | `merchants/` |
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
| Gossip and how often it comes up | `gossip.yml` |
| Treasure maps, datapack structures too | `advanced.yml` → `treasure-map.list` |
| Gear material, enchantments, quality, names | `gear.yml` |
| Lucky bags, souvenirs | `advanced.yml` → `lucky-bag`, `oddities.souvenirs` |
| Boss drops | `drops` and `chests` under `boss` in `items/challenge.yml` |
| Building crates | `items/kit.yml`, just write "item count" and the price is worked out for you |
| Biome goods | `themes/`. How many and the discount are in `advanced.yml` → `themes` |
| Random potion effects, combos, names | `items/potion.yml` |
| Blind box contents | `items/box.yml` |
| Charm powers | `offhand` in `items/charm.yml` |
| Animal sizes | `advanced.yml` → `pets` |
| Any special item | The file with the same name in `items/` |
| Chat messages, or a new language | `lang/xx_xx.json`, only the lines you change |

## Adding goods

1. **Easiest**: hold the item in game and type `/caravan add 20`.
2. **In a file**: add `my_goods.yml` to `items/`. Copy from `example.yml`, which has nine samples. The file name becomes a new category.
3. Type `/caravan reload` and it is on sale, no other file to edit. To tune it, put these lines at the top of `my_goods.yml`:

```yaml
chance: 20                 # how often, built-in ones are mostly 5-25, 10 if left out
sold-by: [spice, leader]   # only these merchants, leader is the caravan leader; left out, everyone sells it
```

If `oddities.weights` in `advanced.yml` has the same name, that number wins. If you list it in the `oddities` of a merchant, only that merchant and the leader sell it.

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

## How the files work

`merchants/`, `themes/` and `items/` follow the same rules, much like MythicMobs:

- The outermost name is the id. No two of the same kind may share one
- A file can hold one entry or many. Name files as you like
- Use subfolders if it helps, such as `merchants/mine/harbour.yml`
- Built-in files can be deleted, moved or renamed and will not come back. Delete the whole folder and run `/caravan reload` to get them all back
- Use the id of a built-in one and yours wins. The console mentions it
- A mistake only loses that one entry, and the console names the file and the entry

One more for `items/`: the file name is the category. Files with the same name in subfolders join that category.

## Adding a merchant

Make a file in `merchants/`, such as `mine.yml`. Put as many below each other as you like:

```yaml
fisher:
  name: "Fisher"
  goods:
    - "*fish"
    - "cod"
    - "salmon"
    - "fishing_rod"
    - "kelp"
  oddities: [food, toss]
  specialty: [toss 2]
  gear: false
```

| Field | Meaning | If left out |
| --- | --- | --- |
| `enabled` | `false` keeps them away | `true` |
| `name` | The name, or one per language `{zh_tw: "…", en_us: "…"}` | The id |
| `goods` | Vanilla items, one per line. `*` stands for anything, and `"*"` alone sells everything | Required |
| `oddities` | Categories of special goods they may carry, the file names in `items/` | All of them |
| `specialty` | Always sold: category and how many, such as `[head 5]` | None |
| `gear` | `true` brings one piece of gear with bonuses now and then | `false` |
| `pieces` | Pieces of gear every visit `[least, most]` | None |
| `comes` | % chance to come each visit | Shares the other places |

- To drop a merchant, delete the block or write `enabled: false`
- How many goods each sells, the lowest price and llamas are under `merchants` in `advanced.yml`

## Adding a biome

Each visit comes from a random place, and everyone carries its goods. Make a file in `themes/`:

```yaml
volcano:
  name: "volcanic island"
  tents: [black_terracotta, red_terracotta, orange_terracotta]
  goods:
    - "magma_block"
    - "obsidian"
    - "*basalt"
  talk:
    - "I melted two pairs of soles. Good thing I sell shoes."
```

Try it right away with `/caravan come volcano`.

| Field | Meaning | If left out |
| --- | --- | --- |
| `name` | The name, or one per language | The id |
| `goods` | Its goods, written like a merchant's | Required |
| `tents` | Blocks for the tents | `camp.tent-cloth` in `advanced.yml` |
| `talk` | What merchants say about the trip | Nothing |
| `weight` | How often | 10 |
| `also` | Special goods the leader always sells, by file name in `items/` | None |
| `enabled` | `false` and nobody comes from there | `true` |

Merchants, biomes, gossip and gear from an older `advanced.yml` move over by themselves with your changes. The old file is in `backup/before-split`.

## Renaming things

Item names and descriptions are right there in `items/`. Merchant names are in `merchants/`, gossip in `gossip.yml`, gear names in `gear.yml`. Just edit the words.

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
