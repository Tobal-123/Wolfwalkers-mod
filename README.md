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

## Build
1. Install JDK 17.
2. This repo has no Gradle wrapper. Download the Forge 1.20.1 MDK (47.x) from files.minecraftforge.net and copy
   `gradlew`, `gradlew.bat` and the `gradle/` folder into this directory (or run `gradle wrapper` if you have Gradle).
3. `./gradlew runClient` to test, `./gradlew build` for the jar in `build/libs/`.

## Notes
- "Wolfwood" is not a standalone biome: that needs TerraBlender. Instead, a biome tag
  (`data/wolfwalkers/tags/worldgen/biome/wolfwood_biomes.json`) adds the flowers and wolves to forests and taigas.
- Textures are generated placeholders: run `python3 generate_textures.py` or replace the PNGs with your own art
  (spirit wolf uses the vanilla 64x32 wolf layout).
- The hitbox stays player-sized in wolf form (only the visuals change).
