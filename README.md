# Wolfwalkers: Spirit of the Wolfwood

A fan-made mod for **Minecraft 1.20.1** (Forge 47.4.0), inspired by the Irish folklore of wolfwalkers. It uses no assets from the film.

**Author:** Tobal Studio · **Version:** 1.18.0 · **License:** MIT · [Full changelog (Spanish)](CHANGELOG.md)

## Features

- **Wolf form:** right-click the Wolfwalker's Brooch. You gain speed, jumping, stealth, night vision and extra health, but iron hurts you more. Press **K** to choose fur and eye colour.
- **Packs:** wolves with personalities, needs and orders, plus straw beds, the Totem of Wisdom, the Pack Staff and enchantable wolf armor.
- **Villages:** the Wild Village in forests and underground adobe villages, with dialogue, trading, favours and reputation.
- **Hunters and raids:** wolf hunters track packs, and angry villagers attack in waves.
- **Traders and taverns:** travelling merchants with tents, rented rooms and lively tavern residents.
- **Chess of the Two Cultures:** play another player, the AI or a villager.
- **17th-century Irish Christmas:** decorations, food, carols, gifts and a nativity scene. It is always on.
- **Book of the Moon:** in-game guide (bone + book).

## Getting started

1. Find a Spirit Bloom in a forest or taiga.
2. Craft the brooch: gold ingot + Spirit Bloom + bone.
3. Explore new terrain and run `/locate structure wolfwalkers:wild_village`.

In villages that already exist, place the nativity with `/place template wolfwalkers:nativity/stable`.

| Command | Purpose |
| --- | --- |
| `/wolfstatus` | Show your wolf's status |
| `/wolforder <order>` | `follow`, `stay`, `protect`, `wander` or `return` |
| `/wolfpack` | List packs (operators) |
| `/wolfraid start\|cancel` | Start or cancel a raid (operators) |

The quest log key is **ñ** by default and can be changed in Controls. In multiplayer, client and server must run the same mod version.

## Version history

### 1.18.0: Geese, new plazas and a stair tower
- Geese with their own model and animations; craft their meat with an apple, then cook it into stuffed goose.
- Three distinct underground plazas, a rebuilt inner stairwell and a timber tower up to the surface.
- Night eyeshine for wolves, 32×32 Christmas textures, safer spawn points and a fixed tavern bed.
- The mod's own cabbage was removed.
- Rebuilt the Mary and Joseph nativity figures to fix their distorted faces.

### 1.17.0: Livelier underground villages
- New tavern, market, school, baths, corral and loom chambers, plus their ruins and a crypt.
- Villagers, cats, a bell and benches in the grotto plaza, everyday sounds and a spiral stair to the surface.
- Follow-up fixes: nativity textures, and more lanterns and details underground.

### 1.16.0: Nativity, tables and chairs
- 3D decorations and nativity figures, usable chairs and benches, and tables that serve food.

### 1.15.0: Irish Christmas
- Thatch, carved stone, rustic furniture, festive food (no alcohol), carols, stories, plays, gifts and seasonal errands.
- Renewed plaza with a larger tree, openable gifts and decorations in other villages and taverns.

### 1.14.0 – 1.14.1: Vanilla wolves return
- Vanilla wolves are back with the nine 1.20.5 variants, also selectable for your wolf form.
- Fixed a startup crash and the striped coat selection.

### 1.11.0 – 1.13.0: Traders, taverns and chess
- Wandering traders, two taverns, Wolfwalker children and the Wolf Fury effect.
- 3D chess with three AI levels and villager challenges.
- Tavern residents who talk, trade, sit, eat and drink, with rooms for rent.

### 1.10: Over the Hedge
- Wolf hunters, raids in waves, 18 structure pieces, 7 advancements and 3 music discs.
- Sleeping wolf animation, third-person sleep camera and slower hunger and thirst.
- Enchantable wolf armor, name-tag skins (Argos, Link, Loona) and clearer errands.

### 1.9: Favours and reputation
- Children with their own answers, "Can I help?" errands, trust and village reputation.
- Quest log, favour markers, reputation bar, calmer conversations and better door behaviour.

### 1.8: Village life
- Villager conversations, the Preacher of Both Paths, village opinion bar and raids on wolfwalkers.
- Wild Villages became much rarer.

### 1.7: Packs and the Totem of Wisdom
- Packs, needs, orders, wolf menu, breeding and straw beds.
- Totem of Wisdom, Pack Staff, underground adobe villages and ruins.
- Wolf armor with trims, the Wolfwalker Guard, villager opinions and village repopulation.

### 1.6: Talking, baking and faces
- Many more personalities and dialogue lines, chat replies from wolves and the Book of the Moon.
- A working Baker, Pan de Pascua as a placeable cake and repainted villager faces.

### 1.5: Christmas
- Plaza nativity, Christmas tree, baker's stall and Gingerbread Cookies.
- Bigger village, Talk/Trade menu, tougher wolves and fast healing.

### 1.1 – 1.4
- **1.4:** fixed headless villagers and repainted their skins.
- **1.3:** wolf-sized hitbox and new eyes.
- **1.2:** the Wild Village and its six villagers.
- **1.1:** seven mod wolf coats, golden Spirit Wolf, Peace Soup and appearance customization.

## Building

You need **JDK 17** and **Gradle 8.1.1**. The repository has no Gradle Wrapper.

```bash
gradle build       # jar in build/libs/
gradle runClient   # launch the game for testing
```

GitHub Actions also builds the mod on each push. Several releases are marked in the changelog as not compiled or tested in game, so test before publishing.

## Asset generators

Run the scripts in `tools/` from the project root with Python 3. Some need Pillow, NumPy or nbtlib. To keep fixes, follow this order:

- **Christmas figures:** `generate_christmas_assets.py` → `arreglar_figuras.py` → `figuras_pesebre.py`
- **Structures:** `generate_structures.py` → `aldeas_vivas.py` → `mejorar_aldeas.py`, then `pesebre.py` and `decorar_navidad.py`

## More documentation (Spanish)

- [Performance](RENDIMIENTO.md)
- [1.10 notes](ACTUALIZACION_1.10.md) and [1.11 notes](ACTUALIZACION_1.11.md)
- [Previous README (mostly English)](docs/README_anterior.md)
