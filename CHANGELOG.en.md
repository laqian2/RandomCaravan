# Changelog

[繁體中文](CHANGELOG.md) | **English**

## 2.31.2

- Caravans came too often: ones passing by on the road never started the waiting time, so the next came soon after. Fixed. Moving elsewhere no longer skips the wait either
- The wait is now 60 minutes instead of 30, and the chance per roll 20% instead of 25%. Numbers you changed yourself are kept. See `spawn` in `advanced.yml`

## 2.31.1

- The cart of a travelling caravan could turn black going uphill. Fixed

## 2.31.0

- With nobody around, a camp is packed away and no longer keeps its chunks loaded, settled ones too. It is put back as it was when someone comes near, with the same goods, sales and time left. Set the distance with `camp.sleep-distance` in `advanced.yml`, 160 by default, 0 for always out
- Your own goods are on sale as soon as the file is in `items`, with nothing to add to `advanced.yml`. At the top of the file you can set `chance` (how often) and `sold-by` (which merchants)

## 2.30.1

- Tells floating islands from the ground. When you are under an island, the caravan camps and walks on the ground below it instead of on top of the island

## 2.30.0

- Settings files now work much like MythicMobs: the outermost name is the id, a file can hold one entry or many, name files as you like, and subfolders work
- Biome goods moved to the `themes` folder, one item per line with no regex. Gossip moved to `gossip.yml` and gear with bonuses to `gear.yml`
- `merchants` is written the same way. Files from 2.29.0 still work
- `/caravan come` takes a biome, such as `come cherry`, so new goods can be seen right away
- A built-in file you delete stays deleted. Delete the whole folder and reload to start over
- Misspelled items are reported with their file
- Everything you changed, added or removed moves over by itself. The old file is in `backup/before-split`

## 2.29.0

- Merchants moved to the `merchants` folder, one file each, just like `items`. What they sell is one item per line and `*` stands for anything, so no more regex. Copy `example.yml` to add one
- Merchants you changed, added or removed in `advanced.yml` move over by themselves. The old file stays in `backup`
- Charms, blind boxes, fakes and teleporting snacks now have a line saying what they really do
- Near a caravan on the road, a hint above the hotbar says its leader can be asked for directions
- `/caravan clear` also sends a caravan away, as in the other Random plugins. `go` still works

## 2.28.0

- New goods: the caravan compass. Hold it and the needle points to the nearest caravan, camped or on the road. With none around it just spins. Sold by antique and curio dealers
- With RandomEncounters 1.10.0 or newer they also sell the encounter compass, which leads to the next encounter
- Prices are in `items/compass.yml`, and how common they are is `oddities.weights.compass` in `advanced.yml`
- Two new fields for your own items: `finds` points to caravans, `from` sells something from another plugin. `CaravanApi.item` can name one item, such as `compass caravan`

## 2.27.3

- The name of whoever is speaking is always white in chat
- Merchants stay quiet for a moment when people from another plugin have just talked
- The parts all four Random plugins share now come from one copy, so a fix reaches every one of them
- The API for other plugins moved to `me.qian2.caravan.api`. Update RandomFishing to 1.17.1 as well, or the fishmonger will stay away

## 2.27.2

- Fixed: wagons, carts, tents and lean-tos only stand on level ground instead of being propped up on logs. Where there is none, bedrolls and small things take their place
- Fixed: on bumpy ground, the top log of a woodpile could float

## 2.27.1

- When a caravan arrives, restocks or picks its next stop, chat shows a single line. Hover over it for specialties, pets, treasures, what the buyer wants, wanted players and avengers
- Caravans on the road no longer add a list of hints when they come close

## 2.27.0

- Camps no longer bunch up. Each merchant keeps to a small corner with paths in between, and only the leader and a visitor or two sit by the fire. Guards walk a round along the edge
- Fixed: when you stood in a camp and watched, passing merchants and guards stopped in front of you one after another until they formed a crowd. Guards now keep walking, and merchants move on before stopping if somebody is already there
- Guards fight monsters that come near the caravan, in camp and on the road, then walk back to their round. At most two go after one monster. Monsters with a name, in a boat or minecart, from other plugins or from a monster sack are left alone, and so are wardens and bosses. Set `guard-monsters` in `config.yml` to `false` to turn it off; details are under `guards.watch` in `advanced.yml`
- Every camp is put together on the spot: tents, lean-tos, wagons and carts, plus open bedrolls, crates, a stew pot, a clothesline, a woodpile, a wheel being fixed, a map table and a trough. Pieces, directions and shape (ring, two rows, two groups) are random
- Each corner finds its own flat spot, so slopes and wooded places are easier to camp on
- At most 3 animals are shown on a lead, down from 5. Change it with `camp.animals`. Merchants and goods are the same as before
- `camp.styles` in `advanced.yml` now picks the big pieces, the new `corners` picks the small ones, and `pieces` sets the limit. Looks in `/caravan come` work with every size, e.g. `come small wagons`
- A settled caravan gets the new arrangement after updating and keeps its shelves

## 2.26.2

- Fixed: every description in the test chest was hidden
- The customizing guide now lists every field for goods and merchants

## 2.26.1

- Merchants chat less: the chance to talk when a shop opens goes from 75% to 50%, quiet times are about twice as long, and they no longer talk over each other
- Not every remark gets an answer, and answers only repeat after all have been used
- Tune it under `gossip-talk` in `advanced.yml`, with the new `reply-chance` and `gap-seconds`. Numbers you changed are kept

## 2.26.0

- New test chest for admins: type `/caravan menu`, or just `/caravan give`, and click goods to take them, like opening a chest
- It holds gear of all six qualities, every special item, lucky bags, potions, maps and pets. Left-click takes one, Shift takes a stack, and random things are replaced by a new one
- `/caravan menu cat` searches
- Everything in it is read from the settings files. Whatever you add shows up after a `reload`, with an icon picked for you. New categories are named after the comment on the first line of their file
- Admins only. Things come out but never go in, you take copies, and it closes by itself on a reload or shutdown

## 2.25.0

- `/caravan update` now checks and downloads every installed Random plugin at once. `/caravan update only` does just this one
- Before a download is used, the Minecraft and Java it needs are checked. If this server is too old, the current version stays and you are told what is missing

## 2.24.4

- `/caravan help` now ends with a GitHub line. Click it to open this page

## 2.24.3

- The server no longer hitches when a caravan arrives, restocks or appears on the road. Stocking and setting up are spread over many ticks and finish in under a second
- Treasure maps work out the spot from the world seed instead of making the server search for it. They only mark places nobody has been to, and nothing is sold when the nearest one is too far
- `treasure-map.radius` in `advanced.yml` now only applies to structures from datapacks

## 2.24.2

- The lean-to canvas now reaches the ground and is pegged down at the back instead of stopping in mid-air
- Tents, lean-tos and carts no longer float on uneven ground. They look for a flatter spot beside them first. Any gap that is left is closed by longer poles and canvas, logs go under the wheels, and bedrolls and seats sit on the ground

## 2.24.1

- Enchantments above the vanilla limit are now off by default. Gear stops at the vanilla maximum and costs a little less. For things like Sharpness 7, type `/caravan set over-enchants on` or edit `config.yml`
- Applies as soon as you update. Gear already bought stays the same, and goods already on a shelf stay until they sell or you type `/caravan refresh`

## 2.24.0

- New caravans on the road: a line of people with a llama and a cart, walking to somewhere in particular. Guards flank them and you can hear the bells
- Right-click any merchant and everyone stops to trade, then moves on when nobody is buying. Standing in front and facing them stops them for a moment too. Right-click the leader to hear where they are going and how far it is
- They head for nearby villages, your settled caravan, or stops you set. They trade beside each one for a while and leave for good after three
- They cross rivers and seas by boat and wade through shallow water. If there is truly no way through, they rest and pick another destination
- They camp where they are after dark and set off at dawn. They never change terrain, trample crops or walk into a village
- New `/caravan stop add Name` sets a stop where you stand. `stop remove Name` drops it and `stop` lists them
- `/caravan come road` calls one right away
- Half of all random visits are now on the road. Change it with `on-the-road` in `config.yml`; 0 keeps the old behavior. More under `road` in `advanced.yml`
- With no players near they are only a pair of coordinates and cost nothing. Meet them again later and they carry the same goods. Like random visits, they do not survive a server restart
- Other plugins can call `CaravanApi.travelers()` to learn where they are and where they are going

## 2.23.0

- Three new camp looks: wagons, lean-tos with bedrolls, and a handcart. Three per size, picked at random and sometimes mirrored. Remove any you do not like under `camp.styles` in `advanced.yml`
- Camps can now set up on paved squares, roads and open ground with lamps or flower beds. Decorations stay as they are. Never indoors, on roofs, or on crops, rails or redstone. Switch: `camp-on-paving` in `config.yml`
- `/caravan come` brings one more caravan each time, up to `max-caravans`, even next to another one
- Add a size and look to `/caravan come`, such as `come small` or `come large wagons`
- New `/caravan refresh`: the nearest caravan gets all new goods, with the same people, place and time left. Use this instead of `come` to restock a settled one
- Removed the bounty reward. Those emeralds came from nowhere, so friends could take turns beating each other for free money and skip the ransom. Wanted prices and the ransom stay, and only paying or waiting three visits clears them
- Llamas are tied to a post and wander and graze within the rope
- Without guards, such as on Peaceful, hitting a merchant simply does nothing. Nobody calls for guards and you can still trade
- Merchants no longer float above carpets, slabs and paths

## 2.22.0

- New medium and small camps: when the full camp does not fit, a smaller one comes instead, even in forests. No trees or terrain are touched. Medium is 13x11, small is 9x9, with fewer people and goods. Turn it off with `small-camps` in `config.yml`
- Settled caravans can use them too. 9 by 9 blocks is enough
- Right-click a monster sack to release what is inside. Sneak and right-click to pour out the eggs. Without the plugin it is a plain bundle. Sacks you already own work too. Switch: `open-sacks` in `config.yml`
- Bosses have about 40% less health. The toughest went from 1000 to 550. Sacks bought earlier keep the old health
- Weaker guards: melee damage 38 to 26, crossbows 30 to 20, captain 55 to 40, health 120 to 90, and at most one hit every 0.6 seconds
- New reward for beating the guards: instead of a lucky bag you take one special item still on their shelves. Up to epic gear from a full camp, rare from a medium one, oddities and pets from a small one. Its value counts toward the ransom, and each avenger level adds one more pick, keeping the best
- Lucky bags no longer hold dirt or rotten flesh. Mostly oddities, with some rare goods and affix gear. Price went from 16 to about 24
- Fixed: on Peaceful the caravan could not come at all, and a settled one logged an error every second. Now it comes without guards, and a settled one gets them back when the difficulty changes
- Fixed: animals led around the camp were always normal-sized adults. Tiny ones are now tiny, never-growing ones are babies, and horses have their own stats. The eggs you bought were always right
- Fixed: while a wanted player was trading, a friend could click the same merchant to remove the extra charge. It could also make someone else pay more
- Blank explorer maps (village, ancient city, ocean monument and so on) are no longer sold. They mark no location, so they were useless. Treasure maps that mark a place are still sold
- Chipped and damaged anvils, and weathered or waxed lightning rods, now cost closer to new ones. They were almost free before
- Servers that changed a price with `/caravan price` now still get later price fixes, and their own lines are kept. Before, one change froze the whole price list
- The server log no longer fills with `Skipping Entity with id [invalid]`

## 2.21.0

- One world can have several caravans at once. Each group of players rolls separately, with better odds for crowds and for places someone has stayed over 20 minutes. `max-caravans` sets the limit, 3 by default
- A settled caravan no longer blocks visitors elsewhere
- New Caravan Horn: a caravan arrives about 8 seconds after you blow it, once every 2 hours per player. It only points the way if one is already near, and is a plain goat horn without the plugin
- Sales: every 4 minutes one unsold item drops 20-40%, with the old price crossed out
- 23 new gossip lines about unsold goods and sales
- `/caravan` lists every caravan, `/caravan go` sends the nearest away, `go all` sends them all
- Camp messages reach players within 500 blocks, and avengers only look for raiders nearby

## 2.20.1

- `/caravan come` restocks a settled caravan right away
- `/caravan update` picks up a newer version even before the last one is installed
- `visits: off` and `updates: off` written by hand can be changed back with commands
- `stay`, `price`, `add`, `weight`, `give gear` and `set language` check their input properly
- Adding the same item twice changes its price instead of listing it twice
- Command hints use the server language

## 2.20.0

- New second currency based on ores: diamonds, diamond blocks, netherite scrap, ingots and blocks, plus nether stars
- Discs, sponges, elytra and other items are no longer accepted. `barter.items` lists suggested values if you want them back

## 2.19.3

- Ominous trial keys are no longer a second currency, and cost about 18 emeralds again

## 2.19.2

- Ominous trial keys count for 40 emeralds instead of 16, and cost more to buy

## 2.19.1

- Fixed `/caravan stay` failing on Spigot when a teleporting item was for sale
- One item that cannot be saved no longer affects the rest
- Added the missing explanation for `guests`

## 2.19.0

- Other plugins can add merchants. RandomFishing brings a fishmonger who trades for rare fish
- Wanted players pay the fishmonger more too
- New `guests` switch in `config.yml`
- For developers: `CaravanStockEvent` and `CaravanApi.item`, see `docs/CUSTOMIZE.en.md`

## 2.18.0

- Update checks at startup and once a day. `/caravan update` downloads, and a restart installs it
- New `updates` setting: `notify`, `auto` or `off`
- Licensed under the GPL v3

## 2.17.0

- Charms 1 to 14, blind boxes 1 to 10, mounts 4 to 12, banners 7 to 16
- Decorative heads 50 to 90, head sets 16 to 30
- Animals from 10% to 500% size
- Enchantments can go two levels above the vanilla limit
- Settings files show real names and text instead of codes
- Bilingual docs

## 2.16.0

- Beat every guard and the merchants drop a crate worth about 20% of the regular goods
- Raiders pay 50% more for three visits and have a bounty on them. Pay the ransom to clear it
- Beat a wanted player to collect half the ransom
- Avengers come with the next visit, stronger after each raid
- Merchants talk about who robbed them
- New `bounty` and `revenge` switches

## 2.15.0

- A buyer comes with every visit and takes 8 kinds of items
- New merchant: the armorer
- Six more kinds of gossip, adjustable in `gossip-talk.kinds`

## 2.14.1

- Removed the separator dot from gear names

## 2.14.0

- Bosses have health bars
- Every merchant sells Fresh Stock, which swaps the whole shelf
- The language resource pack is gone. `language` in `config.yml` decides everything

## 2.13.0

- Challenge bosses drop a loot crate worth about 2-4 times the price
- Simple `drops` and `chests` settings

## 2.12.1

- Gear bonuses come before the name
- Fixed merchants freezing around a player who stands still
- Fixed a merchant sometimes having nowhere to hide in a fight
- Added `docs/ITEMS.en.md`

## 2.12.0

- Merchants lead the animals they sell
- 20 building crates, 6 head sets, 10 monster sacks, 5 challenge sacks and 35 gossip lines
- New prices for ender eyes, bells, name tags and more

## 2.11.1

- Dragon egg base price 300 to 1000 emeralds
- New prices for netherite, conduits, anvils and golden apples based on materials
- Items above 700 emeralds are no longer undercharged

## 2.11.0

- Merchants stroll and chat, guards patrol
- Merchants greet nearby customers and hide during fights
- `lively` turns it off

## 2.10.1

- Fixed bonus armor stopping the caravan from appearing on Spigot
- A broken item is skipped instead of stopping everything

## 2.10.0

- Spigot support

## 2.9.1

- Fixed maces and tridents with bonuses being cheaper than plain ones
- Small parts such as buttons are no longer specialties

## 2.9.0

- 39 biome themes with local goods and tent colors
- Camps only appear on land in the overworld
- 144 gear names
- Cheaper totems, dearer shields and trinkets

## 2.8.0

- Camps in the Nether, the End and underwater, with their own merchants (removed in 2.9.0)
- Totems, shields and trinkets with bonuses

## 2.7.1

- Gear material and enchantments follow its quality
- Spears with bonuses
- Monster heads are no longer a general currency

## 2.7.0

- 10 special brews, 9 throwables, 11 admin snacks and 5 challenge sacks
- Random potions can go above normal levels
- Nearly everything can be edited in the settings files
- Throwing potions at the caravan counts as an attack

## 2.6.1

- Less cheap clutter, more rare goods, no duplicates between merchants
- Fixed prices of metal blocks and nuggets

## 2.6.0

- Merchants carry about half as many goods again
- Treasure maps, mounts, dressed armor stands and mystery discs
- Fixed the buying price of spyglasses

## 2.5.0

- Merchants buy one item per visit at a good price
- Gossip about online players from game statistics

## 2.4.2

- Switches for decorative heads, player heads and the furious cocktail

## 2.4.1

- Fixed lucky bags and monster sacks showing their contents
- Typos in commands get a suggestion, and out-of-range settings are refused
- Fixed the remaining time being a minute too long

## 2.4.0

- `/caravan stay` for a long stay with regular restocks
- New settings are added on update and your changes are kept

## 2.3.1

- Player heads moved to the antique and curio merchants, and need two players online

## 2.3.0

- 50 decorative heads, 10 head sets and the furious cocktail

## 2.2.0

- Instruments come in four rarities and need a related item to trade

## 2.1.0

- New merchant: the builder
- Invisible frames, armor stands, banners, silly instruments and animals that never grow up
- `/caravan add`

## 2.0.0

- Simpler settings, with details moved to `advanced.yml`
- Easier commands

Source code from before 2.0.0 was not kept. 2.0.0, 2.1.0 and 2.3.0 were rebuilt from the edit scripts of the time and may differ slightly from what was released.
