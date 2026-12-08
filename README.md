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
- **Art:** the brooch and Spirit Bloom use your pixel art; the title-screen panorama uses your autumn-forest image.

## Build
1. Install JDK 17.
2. This repo has no Gradle wrapper. Download the Forge 1.20.1 MDK (47.x) from files.minecraftforge.net and copy
   `gradlew`, `gradlew.bat` and the `gradle/` folder into this directory (or run `gradle wrapper` if you have Gradle).
3. `./gradlew runClient` to test, `./gradlew build` for the jar in `build/libs/`.

## Notes
- "Wolfwood" is not a standalone biome: that needs TerraBlender. Instead, a biome tag
  (`data/wolfwalkers/tags/worldgen/biome/wolfwood_biomes.json`) adds the flowers and wolves to forests and taigas.
- `generate_textures.py` regenerates the wolf coats, eyes, soup and effect icons. Brooch, flower and panorama come from your own art.
- In wolf form, the player's collision box is 0.6 blocks wide and 1.0 block tall, with a lowered eye height to match the wolf form.
