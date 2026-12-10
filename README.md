# Wolfwalkers: Spirit of the Wolfwood (Forge 1.20.1)

Fan-made mod inspired by the wolfwalker folklore. All names, code and textures are original
(no assets from the film).

## Features
- **Wolfwalker's Brooch**: right-click to shift into / out of wolf form (you render as a wolf, for you and other players).
- **Wolf form**: +30% speed, +2 attack, faster attacks, higher jumps, less fall damage, night vision.
- **Stealth**: monsters see you from far less away; sneaking makes you almost invisible to them.
- **Pack**: wolves you own and other wolf-form players within 12 blocks give you Strength (up to III);
  3+ packmates also give Resistance. Empty hand on a calm wild wolf (any wolf form) = instant friend.
- **Howl** (sneak + right-click the brooch as a wolf): your wolves within 24 blocks run to you with Speed II + Strength II;
  nearby monsters get Weakness. 30 s cooldown.
- **Weakness**: iron weapons and iron golems deal 50% more damage to you in wolf form.
- **Spirit Wolf**: pale glowing wolf, spawns in forests and taigas, tamed with bones like a normal wolf.
- **Spirit Bloom**: glowing flower generated in forests/taigas. Craft:
  - Brooch = gold ingot + spirit bloom + bone (shapeless)
  - 2 Healing Salves = 2 spirit blooms + honey bottle (shapeless). Eat it, or right-click an injured creature to heal 4 hearts.

## Version 1.1 additions
- **Wolf variants:** vanilla wolves are replaced in forests/taigas by 7 coats (Ash, Timber, Snowy, Black, Russet, Spotted, Striped).
  The biome decides the mix, and wolves from the same chunk mostly share a coat.
- **Spirit Wolf is golden, and gold is exclusive to it** (no other wolf or wolf form can be golden).
- **Peace Soup** (bowl + Spirit Bloom + bone + brown mushroom): calms angry wolves nearby and stops wolves from targeting you for 5 minutes.
- **Customization (press K):** choose your wolf-form fur (7 coats) and glowing eye colour (7). Other players see it too.
- **Art:** the brooch and Spirit Bloom use your pixel art; the title-screen panorama (since 1.5: the snowy Christmas forest image).

## Version 1.2: the Wild Village
- **Wild Village** generates in forests (use `/locate structure wolfwalkers:wild_village` in a NEW or unexplored area):
  a stone-and-dirt plaza with a fire pit and standing stones, ringed by up to 8 irregular wood-and-stone houses.
- **6 villagers** (Forager, Shaman, Huntress, Woodsman, Shepherd, Hermit), each with their own skin, wolf form and trades.
- **They are wolfwalkers:** at night they turn into wolves (at dawn they turn back and restock their goods).
  As wolves they defend the village against monsters.
- **Talk:** right-click opens a small menu (Talk / Trade / Leave); sneak + right-click still talks directly (what they say depends on their form, your form and their job).
- **Trade:** right-click, in either form. As a wolf-form player you get better prices.
- Spawn egg: *Wolfwalker Spawn Egg* in the Wolfwalkers creative tab. Try `/time set night`.
- `generate_structures.py` and `generate_villager_skins.py` regenerate the village files and skins.

## Version 1.3
- Wolf-form hitbox is now wolf-sized (0.6 x 0.85) with wolf eye height.
- New 2-pixel-tall eye design applied to every coat. Performance notes in `RENDIMIENTO.md`.

## Version 1.4
- Fixed villagers rendering without a head (the renderer was hiding the whole head model).
- Villager skins repainted: hood and hair layers, straw hat with brim, pelt cloak, quiver, fur trims.

## Version 1.5: Christmas (always on)
- The Wild Village plaza now has, inspired by 1600s Christmas customs:
  - a **nativity scene** (stable with Mary, Joseph, the Child, an ox and a donkey, and a star on the roof),
  - a **Christmas tree** dressed with red "apples", a few lights and a star, with a few gifts,
  - a **baker's stall** with a candy-striped awning, cakes, an oven and a gingerbread cookie on display,
  - **stockings** (red and green banners) hanging on the stable and the stall.
- New villager: the **Baker** (7th role, always in the plaza stall). Sells wheat -> emerald, bread, **Gingerbread Cookies**, cake.
- New item: **Gingerbread Cookie** (food, short Speed boost).
- Fix: villagers placed by a structure now keep their job (before, it was re-rolled).
- **Bigger village:** the plaza is now 25 x 25 (was 17 x 17) with up to 9 houses, so the nativity, tree and stall have room.
- **Villager menu:** right-click a villager to choose Talk or Trade.
- **Tougher wolves:** wolf form gives +10 max health (5 hearts) and 25% less explosion damage; wolfwalker villagers get +10 max health at night. Hitbox is lower (0.6 x 0.7).
- **Fast healing:** in wolf form, superficial wounds (health at 40% or more) heal about half a heart per second (a little hunger cost for players; needs food 6+). Deep wounds do not. Wolfwalker villagers do it too.
- Only `plaza.nbt` changed in the structures; to see it, explore a NEW village. `generate_villager_skins.py baker` redraws just the baker skin.

## Build
1. Install JDK 17.
2. This repo has no Gradle wrapper. Download the Forge 1.20.1 MDK (47.x) from files.minecraftforge.net and copy
   `gradlew`, `gradlew.bat` and the `gradle/` folder into this directory (or run `gradle wrapper` if you have Gradle).
3. `./gradlew runClient` to test, `./gradlew build` for the jar in `build/libs/`.

## Notes
- "Wolfwood" is not a standalone biome: that needs TerraBlender. Instead, a biome tag
  (`data/wolfwalkers/tags/worldgen/biome/wolfwood_biomes.json`) adds the flowers and wolves to forests and taigas.
- `generate_textures.py` regenerates the wolf coats, eyes, soup and effect icons. Brooch, flower and panorama come from your own art.
- In wolf form the player hitbox is 0.6 x 0.7 (lower than a vanilla wolf), with a matching camera height.
