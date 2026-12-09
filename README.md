# Wolfwalkers: Spirit of the Wolfwood — Christmas Edition (Forge 1.20.1)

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
- **Art:** the brooch and Spirit Bloom use your pixel art; the title-screen panorama uses your autumn-forest image.

## Version 1.2: the Wild Village
- **Wild Village** generates in forests (use `/locate structure wolfwalkers:wild_village` in a NEW or unexplored area):
  a stone-and-dirt plaza with a fire pit and standing stones, ringed by up to 8 irregular wood-and-stone houses.
- **6 villagers** (Forager, Shaman, Huntress, Woodsman, Shepherd, Hermit), each with their own skin, wolf form and trades.
- **They are wolfwalkers:** at night they turn into wolves (at dawn they turn back and restock their goods).
  As wolves they defend the village against monsters.
- **Talk:** sneak + right-click (what they say depends on their form, your form and their job).
- **Trade:** right-click, in either form. As a wolf-form player you get better prices.
- Spawn egg: *Wolfwalker Spawn Egg* in the Wolfwalkers creative tab. Try `/time set night`.
- `generate_structures.py` and `generate_villager_skins.py` regenerate the village files and skins.

## Version 1.3
- Wolf-form hitbox is now wolf-sized (0.6 x 0.85) with wolf eye height.
- New 2-pixel-tall eye design applied to every coat. Performance notes in `RENDIMIENTO.md`.

## Version 1.4
- Fixed villagers rendering without a head (the renderer was hiding the whole head model).
- Villager skins repainted: hood and hair layers, straw hat with brim, pelt cloak, quiver, fur trims.

## Version 1.5: Christmas Edition (December only)
- **Easter eggs removed** (the name-tag secrets, their textures and their network packet are gone; vanilla wolves and cats are untouched again).
- **Everything festive is active only in December** (checked against the date of the machine: the server for gameplay and
  decoration, the client for textures). Outside December the mod plays exactly as before.
  For testing start the game with `-Dwolfwalkers.christmas=on` (always) or `=off` (never).
- **Nativity scene (pesebre) at the centre of every Wild Village:** a thatched stable with a manger and a glowing candle,
  Mary, Joseph, an ox, a donkey, three sheep, a star on the roof and a campfire. It replaces the plain fire pit.
  A Christmas tree with ornaments, a star and presents stands on the plaza, and a little spruce with a candle beside every door.
  How it works: the village templates contain invisible `festive_marker` blocks; in December, when a player is near,
  `FestiveDecorEvents` swaps each marker for a template from `data/wolfwalkers/structures/christmas/`.
  Decorations stay once placed. Villages you visit in December get them, whenever they were generated.
- **Scarves:** every wolf coat, the Spirit Wolf and every wolf-form player wear a red-and-white scarf. **Santa hats** on the Huntress, the Woodsman and the Shepherd.
- **Dialogue:** a Yule set of lines (EN/ES, keys `dialogue.wolfwalkers.xmas.*`) replaces the normal one.
- **Snow and bells:** wolf form leaves a trail of snowflakes and your howl is answered by sleigh bells.
- **New items:** Candy Cane (2 sugar + red dye -> 2, Speed I), Gingerbread Wolf (2 wheat + sugar + cocoa beans -> 2, Regeneration),
  Gift Box (right-click to open; no recipe on purpose; found under the tree). Foragers sell candy canes, Shepherds gingerbread,
  Hermits gift boxes (5 emeralds), in December. The items show in the creative tab only in December.
- Art: after `generate_textures.py` / `generate_villager_skins.py`, run `python3 generate_christmas.py` (needs Pillow). It never edits the plain art, it writes the `festive/` copies.
  `generate_structures.py` also writes the Christmas templates.

## Version 1.6: more Christmas (still December only)
Everything below follows the same rule as v1.5: **it exists only in December** (machine date; `-Dwolfwalkers.christmas=on|off` to test).
Crafting recipes carry the condition `wolfwalkers:december` (checked when the world loads or on `/reload`), the items show in the creative tab,
villagers sell them and the village decorations are placed only in December. What you already own stays in your inventory the rest of the year.

| What | Block / item id | How you get it |
|---|---|---|
| Nativity scene (pesebre) | (village decoration) | Centre of every Wild Village, now with candles on the fence posts, a garland on the back wall and baubles under the roof |
| Decorated tree | (village decoration) | Plaza: now also baubles hanging from the lowest branches, wooden toys and two nutcrackers at its foot |
| Baubles (esferas) | `christmas_bauble_red / _gold / _blue` | Glass + dye + gold nugget -> 4. Stand as a trio on a floor, hang from a golden cord under a ceiling or tree leaves. Shaman sells them |
| Candle decoration | `christmas_candles` | Spruce wreath with three lit candles (light 12, flame particles). Red candle + candle + spruce leaves + sweet berries. Shaman sells them |
| Wooden toys | `wooden_horse`, `wooden_train`, `wooden_blocks` | Rocking horse, toy train, letter blocks. Planks/sticks/coal/iron nuggets or dyes (see recipes). Woodsman sells them |
| Nutcracker (cascanueces) | `nutcracker` | Black wool + 2 red wool + planks + stick. Woodsman sells it. Two guard the inside of every house door |
| Stockings (calcetines) | `stocking_red`, `stocking_green` | Wool recipe -> 2. Hang on the side of a solid block. Huntress sells them. Hung by the hearth in every house |
| Garlands (guirnaldas) | `christmas_garland` | 3 spruce leaves + 2 sweet berries + glowstone dust -> 2. Hang on a wall. Over every door and inside the houses |
| Pan de Pascua (fruitcake) | `pan_de_pascua` | 3 wheat + sugar + honey bottle + sweet berries + cocoa beans. A 4-slice loaf: right-click to eat a slice (4 hunger + short Regeneration). Forager sells it |

- **Inside the houses:** each Wild Village house gets a small table with a pan de pascua, candles and toys on the floor, nutcrackers at the door,
  baubles on the furniture, stockings by the hearth and garlands. Only free cells are used, nothing replaces furniture.
- **Gift Box** now sometimes also gives a toy, a bauble or a pan de pascua.
- Old v1.5 recipes (candy cane, gingerbread wolf) are now December-only too.
- **How it is built:** `generate_decor.py` writes all models, blockstates, loot tables, recipes, language entries and the shared
  colour-swatch texture `block/decor_palette.png` (no hand-painted textures; edit the boxes in the script and run it again).
  `generate_structures.py` writes the village and Christmas templates. New marker kinds: `door_garland`, `house_<role>`.
- **Existing worlds:** only villages generated with this version contain the new door and house markers. Villages already generated and
  already decorated keep their v1.5 decoration. Use a new or unexplored area (`/locate structure wolfwalkers:wild_village`).
- Quick test: `-Dwolfwalkers.christmas=on`, then `/give @s wolfwalkers:nutcracker` (any id in the table) or open the Wolfwalkers creative tab.
- Not compiled here: this version was checked for syntax and resources only. Run `./gradlew build` and tell me about any error.

## Build
1. Install JDK 17.
2. This repo has no Gradle wrapper. Download the Forge 1.20.1 MDK (47.x) from files.minecraftforge.net and copy
   `gradlew`, `gradlew.bat` and the `gradle/` folder into this directory (or run `gradle wrapper` if you have Gradle).
3. `./gradlew runClient` to test, `./gradlew build` for the jar in `build/libs/`.

## Notes
- "Wolfwood" is not a standalone biome: that needs TerraBlender. Instead, a biome tag
  (`data/wolfwalkers/tags/worldgen/biome/wolfwood_biomes.json`) adds the flowers and wolves to forests and taigas.
- `generate_textures.py` regenerates the wolf coats, eyes, soup and effect icons. Brooch, flower and panorama come from your own art.
- The hitbox stays player-sized in wolf form (only the visuals change).


## Version 1.6.1: always festive, clean project
- **December restriction disabled:** all Christmas content is active all year (`-Dwolfwalkers.christmas=auto` brings back December-only, `=off` turns it off).
- **Title screen:** the panorama is now the snowy Christmas forest picture (6 cube faces generated from one image, seamless 360 degrees).
- **Clean project layout:** everything lives only under `src/main/java` and `src/main/resources`. The duplicated copies in the repo root
  (`java/`, `data/`, `resources/`, `wolfwalkers/`, `minecraft/`, `META-INF/`, `pack.mcmeta`) and the old Easter-egg textures were removed (about 200 files fewer).
  Gradle only reads `src/main`, so the Christmas models, textures and decorations that sat outside it were never packed into the jar.
- **Wild Village:** one plaza (`plaza.nbt`, 8 door connectors) plus 6 houses (`house_<role>.nbt`), all in `data/wolfwalkers/structures/wild_village/`;
  Christmas templates in `data/wolfwalkers/structures/christmas/`.
- **Seeing the decorations:** only villages generated with this version carry the markers. Explore a new area, or test with
  `/setblock ~ ~2 ~ wolfwalkers:festive_marker[kind=tree,facing=south]`.
