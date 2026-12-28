# RandomCaravan

[繁體中文](README.md) | **English**

A Minecraft server plugin for Paper and Spigot 26.3

[Download](https://github.com/laqian2/RandomCaravan/raw/main/release/RandomCaravan.jar) | [Report a problem](https://github.com/laqian2/RandomCaravan/issues/new/choose)

Author: qian2

![Illustration, not a screenshot](docs/cover.png)

A travelling caravan that shows up at random in your Minecraft world: tents, a campfire and a group of merchants, with different goods and prices every time.

Everything uses vanilla mechanics. Players install nothing, and items keep working if the plugin is removed. Your world is not affected.

## Features

**Trading**

- Pay in emeralds. Rarer goods cost more, and prices move with demand
- Very rare goods, like the dragon egg, also cost diamonds, netherite or a nether star
- A buyer comes with every visit and pays emeralds for your things
- With [RandomFishing](https://github.com/laqian2/RandomFishing) installed, a fishmonger joins and trades for rare fish
- Goods nobody buys go on sale, and the merchants shout about it
- Don't like the stock? Buy "Fresh Stock" and that merchant swaps the whole shelf

**Goods**

- 406 special items, plus most vanilla items
- Gear with random bonuses and some hilarious junk. Enchantments above the vanilla limit, such as Sharpness 7, can be switched on
- Charms that die in your place, or make you jump higher, grow or shrink while held in the off hand
- Animals from 10% to 500% size, fast horses and a flying bus
- Blind boxes, decorative heads, head sets, building crates, treasure maps and banners
- Monster sacks and challenge bosses with health bars, released with a right-click
- Novelty food, silly instruments and cakes to throw at people

**The caravan**

- 39 biome themes, each with its own local goods
- Merchants stroll around, sit by the fire and gossip about what players really did
- Meet caravans on the road, bound for villages or stops you set. They cross water by boat, and you can flag them down to trade
- Visits at random, or settles in one spot and restocks regularly
- Three camp sizes, each put together at random from small corners with tents, wagons, a stew pot or a clothesline, even in forests and on paved squares
- When players are spread out, several places can have a caravan at once
- Blow the Caravan Horn and one comes to you
- Hold a caravan compass and the needle points to the nearest one

**Raiding**

- Hurt a merchant and every guard fights back
- Guards take on monsters that come near the caravan
- Win and you get a crate of goods, but you become wanted: higher prices, and avengers on the next visit
- Pay the ransom to make peace

## Install

You need Paper or Spigot 26.3. No other plugins are required.

1. [Download RandomCaravan.jar](https://github.com/laqian2/RandomCaravan/raw/main/release/RandomCaravan.jar) and put it in your server's `plugins` folder
2. Restart the server. The settings files are created for you
3. Type `/caravan come` in game

The default language is Traditional Chinese. For English, set `language: en_us` in `config.yml` and type `/caravan reload`. Simplified Chinese and Japanese are included too.

## Updating

Admins are told when a new version comes out. Type `/caravan update` to download it, then restart the server. Your other Random plugins are updated too, and nothing is downloaded that this server is too old to run. Settings update themselves and keep your changes.

For fully automatic downloads, type `/caravan set updates auto`. Set it to `off` to never check. Checking only contacts GitHub and sends nothing about your server.

## Commands

For everyone:

| Command | What it does |
| --- | --- |
| `/caravan` | Where the caravan is |
| `/caravan pay` | Pay the ransom and clear your name |
| `/caravan help` | List the commands |

For admins (permission `caravan.admin`, ops by default):

| Command | What it does |
| --- | --- |
| `/caravan come` | Calls one more caravan, up to the limit. Add a size, a look and a biome, e.g. `come small cart cherry`. `come road` brings one that is passing by |
| `/caravan refresh` | Gives the nearest caravan all new goods |
| `/caravan go` | Send the nearest one away, and end its long stay. `go all` for every one |
| `/caravan stay [days]` | Settle here and restock every few days |
| `/caravan stop add <name>` | Set a stop where you stand for caravans on the road. `stop remove <name>` drops it |
| `/caravan menu [word]` | Open the test chest and click any item to take it |
| `/caravan give <item>` | Get a special item |
| `/caravan price <item> [emeralds]` | Check or change a price |
| `/caravan add <emeralds>` | Sell the item in your hand |
| `/caravan set [setting] [value]` | See or change settings |
| `/caravan update` | Check for and download new versions of every Random plugin. Add `only` for just this one |
| `/caravan reload` | Reload the settings files |

## Settings

Names, descriptions and gossip are written right in the files, in your chosen language.

- `config.yml`: the basics, enough for most servers
- `advanced.yml`: finer control
- `merchants/`: what each merchant sells
- `themes/`: the goods of each biome
- `items/`: special items
- `gossip.yml`, `gear.yml`: gossip and gear with bonuses

All three folders come with an `example.yml` to copy. A file can hold many entries, and subfolders work too

The ones people change most. `/caravan set` works too:

| Setting | What it does | Default |
| --- | --- | --- |
| `language` | Language | `zh_tw` |
| `visits` | How often they come: `off`, `few`, `normal`, `many` | `normal` |
| `max-caravans` | Most caravans at once | 3 |
| `on-the-road` | Percent of caravans that pass by on the road | 50 |
| `stay-minutes` | Minutes they stay | 12 |
| `price-level` | Price multiplier, 0.5 is half price | 1 |
| `guard-strength` | How tough guards are, 0 for no guards | 1 |
| `guard-monsters` | Whether guards fight monsters that come near | true |
| `over-enchants` | Gear enchantments one or two levels above the vanilla limit | off |
| `bounty`, `revenge` | Wanted prices and avengers | on |

More: [item list](docs/ITEMS.en.md), [customizing](docs/CUSTOMIZE.en.md), [changelog](CHANGELOG.en.md)

## Questions

**No caravan shows up?**
The plugin rolls every 10 minutes with a 20% chance, higher where players gather. After one leaves, the next is at least 60 minutes away. Camps need natural ground away from buildings, or an open paved square, in the overworld. Type `/caravan come` to see one now, or `/caravan set visits many` for more visits.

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

## For developers

- Other plugins can add their own merchants. See [customizing](docs/CUSTOMIZE.en.md#merchants-from-other-plugins)
- To build it yourself, install JDK 25 and Maven, then run `mvn package`
- Want to help? Start with [CONTRIBUTING.md](CONTRIBUTING.en.md)

## Pictures

Drawn from the in-game text. These are not screenshots, and they show the Traditional Chinese version.

![Fun items](docs/fun-items.png)

![Six tiers of gear](docs/gear-tiers.png)

![Random potions](docs/potion-roll.png)

## License

Copyright (C) 2026 qian2

Licensed under the [GNU GPL v3](LICENSE). You may use, change and share it. If you share a changed version, publish its source under the same license and keep the author's name.

Head textures are not covered by this license and belong to their creators.

## Credits

Decorative head textures come from [Minecraft-Heads.com](https://minecraft-heads.com), looked up through [TheLuca98/MinecraftHeads](https://github.com/TheLuca98/MinecraftHeads).
