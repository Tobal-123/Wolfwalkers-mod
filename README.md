# Wolfwalkers: Spirit of the Wolfwood (Forge 1.20.1)

**Author: Tobal Studio**

**Current version: 1.17.0** · Minecraft 1.20.1 · Forge 47.4.0 · [Changelog](CHANGELOG.md)

Fan-made mod inspired by the wolfwalker folklore. All names, code and textures are original
(no assets from the film).

> Client and server must run the same version of the mod. Version sections below describe the mod as it was at that release; later versions may change earlier values. Several versions were written without being compiled against Forge or tested in game (see the changelog).

## Features
- **Wolfwalker's Brooch**: right-click to shift into / out of wolf form (you render as a wolf, for you and other players).
- **Wolf form**: +30% speed, +2 attack, +10 max health, faster attacks, higher jumps, less fall and explosion damage, night vision.
- **Stealth**: monsters see you from far less away; sneaking makes you almost invisible to them.
- **Pack**: wolves you own and other wolf-form players within 12 blocks give you Strength (up to III);
  3+ packmates also give Resistance. Empty hand on a calm wild wolf (any wolf form) = instant friend.
- **Howl** (sneak + right-click the brooch as a wolf): your wolves within 24 blocks run to you with Speed II + Strength II;
  nearby monsters get Weakness. 30 s cooldown.
- **Weakness**: iron weapons and iron golems deal 50% more damage to you in wolf form.
- **Spirit Wolf**: pale glowing wolf, spawns in forests and taigas, tamed with bones like a normal wolf.
- **Spirit Bloom**: glowing flower generated in forests/taigas. Craft:
  - Brooch = gold ingot + Spirit Bloom + bone (shapeless)
  - 2 Healing Salves = 2 Spirit Blooms + honey bottle (shapeless). Eat it, or right-click an injured creature to heal 4 hearts.
- **Packs and care**: wolves form packs, have personalities and needs, take orders and can wear armor.
- **Villages**: wild and underground villages, taverns, favours, reputation, raids and wolf hunters.
- **Chess of the Two Cultures**: play on a placeable board against players, the AI or villagers.
- **17th-century Irish Christmas**: decorations, festive food, furniture, carols and a nativity scene.

## Version 1.1 additions
- **Wolf variants:** 7 mod coats (Ash, Timber, Snowy, Black, Russet, Spotted, Striped). The biome decides the mix, and wolves from the same chunk mostly share a coat. Vanilla wolves returned in 1.14.0.
- **Spirit Wolf is golden, and gold is exclusive to it** (no other wolf or wolf form can be golden).
- **Peace Soup** (bowl + Spirit Bloom + bone + brown mushroom): calms angry wolves nearby and stops wolves from targeting you for 5 minutes.
- **Customization (press K):** choose your wolf-form fur and glowing eye colour (7). Other players see it too.
- **Art:** the brooch and Spirit Bloom use original pixel art; the title-screen panorama (since 1.5: the snowy Christmas forest image).

## Version 1.2: the Wild Village
- **Wild Village** generates in forests (use `/locate structure wolfwalkers:wild_village` in a NEW or unexplored area):
  a stone-and-dirt plaza with a fire pit and standing stones, ringed by up to 8 irregular wood-and-stone houses.
- **6 villagers** (Forager, Shaman, Huntress, Woodsman, Shepherd, Hermit), each with their own skin, wolf form and trades.
- **They are wolfwalkers:** at night they turn into wolves (at dawn they turn back and restock their goods).
  As wolves they defend the village against monsters.
- **Talk:** right-click opens a small menu (Talk / Trade / Leave); sneak + right-click talks directly (what they say depends on their form, your form and their job).
- **Trade:** in either form. As a wolf-form player you get better prices.
- Spawn egg: *Wolfwalker Spawn Egg* in the Wolfwalkers creative tab. Try `/time set night`.

## Version 1.3
- Wolf-form hitbox is now wolf-sized (0.6 x 0.85) with wolf eye height.
- New 2-pixel-tall eye design applied to every coat. Performance notes in `RENDIMIENTO.md`.

## Version 1.4
- Fixed villagers rendering without a head (the renderer was hiding the whole head model).
- Villager skins repainted: hood and hair layers, straw hat with brim, pelt cloak, quiver, fur trims.

## Version 1.5: Christmas (always on)
- The Wild Village plaza gained, inspired by 1600s Christmas customs:
  - a **nativity scene** (stable with Mary, Joseph, the Child, an ox and a donkey, and a star on the roof),
  - a **Christmas tree** dressed with red "apples", a few lights and a star, with a few gifts,
  - a **baker's stall** with a candy-striped awning, cakes, an oven and a gingerbread cookie on display,
  - **stockings** (red and green banners) hanging on the stable and the stall.
- New villager: the **Baker** (7th role, always in the plaza stall). Sells wheat -> emerald, bread, **Gingerbread Cookies**, cake.
- New item: **Gingerbread Cookie** (food, short Speed boost).
- Fix: villagers placed by a structure now keep their job (before, it was re-rolled).
- **Bigger village:** the plaza is now 25 x 25 (was 17 x 17) with up to 9 houses.
- **Villager menu:** right-click a villager to choose Talk or Trade.
- **Tougher wolves:** wolf form gives +10 max health (5 hearts) and 25% less explosion damage; wolfwalker villagers get +10 max health at night. Hitbox lowered to 0.6 x 0.7.
- **Fast healing:** in wolf form, superficial wounds (health at 40% or more) heal about half a heart per second (a little hunger cost for players; needs food 6+). Deep wounds do not. Wolfwalker villagers do it too.

## Version 1.6: the mod's base
- **Many more villages:** the Wild Village moved to `spacing 14 / separation 5` (was 20 / 8; since 1.8 it is 40 / 14) and also generates in taigas, meadows and groves.
- **Personalities:** 30 wolf personalities and 40 human personalities. Wolves and wolf-form villagers use the wolf ones, villagers in human form use the human ones. Each villager has one of each and alternates between them when changing form. New villagers avoid the personalities their neighbours already have.
- **Dialogues:** every personality has 8 lines (6 for anybody, 2 for a wolf-form player) and never repeats the same line twice in a row. Latin American Spanish locales have their own copy. In the current `en_us` file, personality lines are still in Spanish.
- **Talking to wolves:** with an empty hand, right-click a calm wild wolf to befriend it, right-click a wolf that is not yours to talk, or sneak + right-click any wolf, including your own. Works with vanilla, wild and spirit wolves and wolfwalker villagers.
- **Chat:** when you write in chat in wolf form, the 2 closest wolves / wolfwalkers within 16 blocks answer in their own personality (short delay, 3 s cooldown). In human form nobody answers.
- **The Baker really bakes:** by day, every minute he takes a batch out of the oven: 2-3 loaves of bread, and a Pan de Pascua every second batch (he stops when 8 loaves are lying around). His trades are restocked too.
- **Gingerbread Cookie recipe:** a vanilla cookie in the centre with a sweet berry in two opposite corners -> 2 Gingerbread Cookies.
- **Pan de Pascua** (Christmas fruit bread) is a cake-like block: one loaf of 6 slices takes one slot. Place it and right-click to eat a slice (2 hunger + short Regeneration). Recipe: 2 wheat + sugar + honey bottle + sweet berries + egg -> 1 loaf. The baker sells 1 loaf for 2 emeralds.
- **Villager faces and hats:** eyes and brows lowered, beards and face paint moved below the eyes, better straw hat and baker's cap.
- **The Book of the Moon** (guide book): bone + book (shapeless). It started with 11 pages.

## Version 1.6.5
- **Wolf armor** (dyeable leather, copper, iron, gold, diamond, netherite): right-click your wolf to equip it, use shears to remove it. Accepts **armor trim templates** at the smithing table; the trim shows on the item and on the wolf.
- **Wolfwalker Guard:** double health, damage and toughness; wears wolf armor. Wolfwalker villages always have one.
- **Villages that repopulate** (vanilla and wolfwalker) and **divided opinions** among vanilla villagers, with a Preacher of Hatred and a Preacher of Compassion per village.
- **Totem of Wisdom:** the 3D home (also in caves) of bound wolves; new menu with a locator and "Find" / "Home" buttons.

## Version 1.7: the wolf ecosystem
### Packs and behaviour
- **Packs** of any wolf (vanilla, wild, spirit): loose wolves within 16 blocks form packs of up to 20. Tamed wolves only group with those of the same owner. Packs are saved with the world.
- **Individuality:** the 30 wolf personalities map to 5 traits (sociability, rest, wandering, voice, bravery). Solitary and independent wolves never join a pack.
- **Behaviour:** sitting, resting in sheltered spots (more likely at night), roaming the territory, howling and answering, and protecting wounded members.
- **Companions:** each wolf has a partner it follows and rests beside.

### Needs and orders
- **Needs:** hunger, thirst, energy and company (0-100), plus real health. Hunger and thirst take about 60 real minutes to go from 100 to 0. A well-kept wolf heals; at 0 hunger or thirst it weakens.
- Thirsty wolves look for water, hungry ones look for meat or hunt, tired ones rest and badly hurt ones (30% or less) flee and recover.
- **Alert:** when a wolf is gravely wounded, its owner is told a pack member needs help, with coordinates.
- **Orders:** `follow`, `stay`, `protect`, `wander` and `return`, also via `/wolforder <order>` and `/wolfstatus`. `/wolfpack` (operators) lists packs.
- **Water:** wolves drink from the nearest reachable water, also indoors and underground. You can give water by hand with a water bucket (+70 thirst) or bottle (+40).

### Wolf menu
- **Right-click your wolf with an empty hand:** name, pack, current order, need bars and buttons for Follow me, Sit, Protect, Wander, Return home and Talk.
- **Shift + right-click** keeps the vanilla sit/stand behaviour.

### The Totem of Wisdom, Pack Staff and Book of the Moon
- **The Totem of Wisdom** (formerly "Mother Wolf"): a wooden cube with stone corners. Recipe: Spirit Bloom, 2 bones and 4 mossy stone bricks. Whoever places it becomes its keeper.
- **Levels** by living wolves in the keeper's pack (up to 20): I (1-4), II (5-8), III (9-12), IV (13-16), V (17-20). Basic and greater recovery are automatic; pack protection, advanced recovery (call back a fallen wolf) and maximum power are claimed in the menu. Powers sleep if the pack shrinks.
- **Menu:** *Powers* and *Wolves* tabs, showing the needs of every bound wolf.
- **Pack Staff** (iron ingot, 2 copper ingots, 2 sticks): touch the totem, then your wolves, to give them that home. Shift + right-click a wolf to free it.
- **The staff also guides:** right-click the air for a trail of light to the nearest water and food; thirsty or hungry wolves head there.
- **Greetings:** bound wolves run to greet their returning owner, and Wild Village residents greet human visitors.
- **Book of the Moon:** an open book with illustrations and recipe grids read from the game's recipes.

### Straw beds, breeding and underground villages
- **Straw Bed** (6 wheat): tired wolves lie down and recover energy and some health. One wolf per bed.
- **Breed / Don't breed:** buttons in the wolf menu when hearts show.
- **Underground adobe villages** built from mud bricks and packed mud: a plaza with the totem, ponds, houses, a garden, wolf dens, a canal hall and a nativity room. Found under swamps and mangroves and in lush and dripstone caves.
- **Underground ruins:** rarer, abandoned villages with an unclaimed totem you can take as your den.

## Version 1.8: village life
- **Talk to villagers:** sneak + right-click a vanilla villager to chat (day, news, work, weather, wolfwalkers) or trade.
- **Preacher of Both Paths** and a **village-opinion bar** ("not evil" vs "follow the hatred") shown near any preacher.
- **Raids on the wolfwalkers** (first side quest): furious villagers attack a wild village; defend it for rewards
  (enchanted book 10%, emeralds 50%, tame wolf 20%, diamonds and/or a valuable gift 30%). Operators: `/wolfraid start|cancel`.
- **Wild villages are much rarer** (`spacing 40 / separation 14`).

## Version 1.9: favours and children
- **Children that answer what you ask:** each child has an age (toddler / child) and a personality (curious, shy, playful, bold). Children give no errands.
- **"Can I help?" favours:** bring items of the villager's trade, hunt monsters near the village, or carry a message to a neighbour (two days, up to four at once).
- **Individual trust:** the chance of a villager asking for help depends on its opinion of wolfwalkers (hostile 10%, wary 35%, doubtful 60%, friendly 80%, devoted 92%), your standing and earned trust.
- **Village standing** (-100..100, Outcast to Beloved): favours raise it; hitting or killing villagers or their golem lowers it.

### 1.9.1
- **Reputation bar:** full green gives discounts, a special trade, gifts and more favours; full red brings the Evil Eye, no trading and hostile golems. Outcasts can bring raids onto wild wolfwalker villages.
- **Errand list** (`Ñ` by default, `;` on an English keyboard) with a give-up button.
- Villagers stand still and face you during a conversation.

### 1.9.2
- **Markers** over villagers who have a favour for you or are ready to receive one.
- Wolfwalkers no longer open and close doors endlessly.

## Version 1.10: Over the Hedge
### 1.10.0
- **Enchantable wolf armor:** Protection types, Thorns, Unbreaking, Mending and Curse of Vanishing.

### 1.10.1
- **Name-tag easter eggs:** a cat named "Argos", and wolves named "Link" or "Loona", get special skins.
- **Clearer errands:** distance, direction and coordinates; wider hunt radius and new targets; `?` marks an offer and `!` a delivery.

### 1.10.2
- **Wolf hunters** (scouts, trackers and hunt leaders) that patrol, track packs and lead expeditions.
- **Raids in waves** with brutes, archers and a captain.
- **18 new structure pieces**, including new wild village, underground and ruin rooms.
- **7 advancements** and **3 music discs**.
- Sleeping wolf animation, slower hunger and thirst, and a third-person camera while you sleep (chat messages are hidden too).

## Version 1.11.0: travelers, taverns and chess
- **Chess of the Two Cultures:** right-click the board to play (player vs player, vs the AI, or watch the AI). Closing the screen keeps the game.
  Right button rotates the 3D view, the wheel zooms and `R` resets it.
  Recipe: granite at both ends of the middle row, diorite in the centre, with dark oak buttons above and birch below, or spruce above and oak below.
- **Challenge a villager** from the conversation screen (there must be a board nearby). It walks over, sits down and plays at its own level. Beat it and it pays (once a day per villager).
- **Check sounds:** wolf howl for the Wolfwalkers, goat horn for the villagers.
- **Wandering traders** with their own goods, tents and camps; **villager and Wolfwalker taverns**.
- **Wolfwalker children**, one conversation screen for everyone and the **Wolf Fury** effect.

## Version 1.12.0: living taverns
- Fixed: tavern residents can be talked to, traded with and asked for errands; their offers restock daily.
- Chess players answer without leaving the game.
- Tavern keepers sell food (Farmer's Delight is optional).
- **Rooms for one night** with a key, in taverns generated in new chunks. Sleeping there does not change your spawn point.

## Version 1.13.0: taverns with life
- Residents sit on stools, chat, eat, drink and stroll.
- The Wolfwalker tavern interior was rebuilt around the fire (new chunks only).
- Chess move and capture sounds, heard only by whoever has the board open.

## Version 1.14.0: vanilla wolves return
- Vanilla wolves spawn again, with the nine 1.20.5 variants by biome: pale, woods, ashen, black, chestnut, rusty, spotted, striped and snowy.
- Pups inherit a vanilla parent's variant, and all nine can be picked for wolf form with `K`.
- Fixed: the mod's striped coat could not be selected.

### 1.14.1
- Fixed a startup crash caused by the vanilla wolf spawn rule.

## Christmas plaza update (new villages only)
- Taller Christmas tree (12 blocks) with coloured lights, ornaments and a star.
- Banners, candles, lanterns and a gift in other villages and taverns.
- Openable gifts, snow, a bell and Pan de Pascua at the stall.

## Version 1.15.0: 17th-century Irish Christmas
- Permanent content: decorations, thatch, carved stone and rustic furniture.
- Breads, goose, meat pie, nuts, cabbage and turnip. No alcohol.
- Villages receive a market, wreaths and candles.
- Evening gatherings by the fire with carols, stories and theatre; bells every morning.
- Gifts (sneak + right-click with festive food) and preparation errands.
- Wolves rest by the fire. Thatched Irish cottage (new chunks).

## Version 1.16.0: nativity, tables and chairs
- Holly, ivy, laurel, wreath, straw cross and other decorations are now 3D models.
- New rustic chair; chairs and benches can be sat on. Tables serve food.
- 3D nativity scene in wild and underground villages (new chunks). In existing villages use
  `/place template wolfwalkers:nativity/stable`.

## Version 1.17.0: livelier underground villages
- New rooms: tavern, market, school, baths, pen and loom, joined by galleries.
- Ruined tavern, market, school and baths, plus a crypt.
- The grotto plaza has neighbours, cats, a bell and benches, with everyday sounds.
- Spiral stairs from the plaza to the surface, also in already generated villages (they replace the blocks in that column).
- New rooms only appear in new chunks.

## Build
1. Install JDK 17.
2. This repo has no Gradle wrapper. Use Gradle 8.1.1 (`gradle build`), or copy `gradlew`, `gradlew.bat` and `gradle/` from the Forge 1.20.1 MDK.
3. `gradle runClient` to test, `gradle build` for the jar in `build/libs/`.

## Notes
- "Wolfwood" is not a standalone biome: that needs TerraBlender. Instead, a biome tag
  (`data/wolfwalkers/tags/worldgen/biome/wolfwood_biomes.json`) adds the flowers and wolves to forests and taigas.
- Generator scripts live in `tools/` (`generate_vanilla_variants.py` is in the root). Run them from the project root.
- After regenerating structure templates, also run `python tools/aldeas_vivas.py` (1.17.0) and `python tools/pesebre.py` (1.16.0).

## Credits
Wolfwalkers Mod, created by **Tobal Studio**. License: MIT.
