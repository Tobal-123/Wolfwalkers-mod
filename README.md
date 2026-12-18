# Wolfwalkers: Spirit of the Wolfwood (Forge 1.20.1)

**Autor: Tobal Studio**

Fan-made mod inspired by the wolfwalker folklore. All names, code and textures are original
(no assets from the film). Todo el código y las texturas son originales, salvo dos skins de Easter egg (Link y Loona), hechas como homenaje de fan y que solo se activan con una name tag.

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

## Version 1.6
- **Many more villages:** the Wild Village now uses `spacing 14 / separation 5 (1.6; since 1.8 it is 40 / 14)` (was 20 / 8) and also generates in taigas, meadows and groves, not only forests. Use `/locate structure wolfwalkers:wild_village`. Needs NEW chunks to appear.
- **Personalities:** 30 wolf personalities and 40 human personalities (`entity/Personalities.java`). Wolfwalker villagers have one of each and alternate between them with their form (human personality by day, wolf personality at night). Vanilla wolves, wild wolves and spirit wolves get a fixed wolf personality from their UUID. The speaker's personality is shown in chat: `<Baker (Kind)> ...`.
- **New dialogue:** every personality has 4 lines (3 for anybody, 1 for a player in wolf form). One time in four a villager talks about its job instead. Lines live in `generate_dialogues.py` (edit and run it to rewrite the language files; `en_us` keeps the Spanish lines until they are translated).
- **Talking to wolves:** in wolf form, **sneak + right-click with an empty hand** on any wolf (vanilla, wild, spirit) to talk to it normally. A plain right-click with an empty hand still befriends a calm wild wolf. Wolf-form villagers keep the Talk / Trade menu.
- **Gingerbread Cookie recipe:** a vanilla cookie in the centre with a sweet berry in two opposite corners (the pattern can be mirrored) -> 2 cookies.
- **Baker:** new **Pan de Pascua** (Christmas fruit bread: food, short Regeneration; also craftable: 2 wheat + sugar + honey bottle + sweet berries + egg -> 2). The baker sells bread (8) and Pan de Pascua (2 for 2 emeralds), buys sugar, and bakes a fresh batch every minute by day (smoke, arm swing, bread/Pan de Pascua/gingerbread restocked). Existing bakers keep their saved trades; new ones get the new list.
- **Gingerbread Cookie recipe:** a vanilla cookie in the centre and a sweet berry in two opposite corners (diagonal) -> 2 Gingerbread Cookies.
- **Skins:** eyes lowered to sit just above the nose (they were at brim height), brows added, beards moved down, and the floating hair strips on the hat layer removed (the hat is now just the crown + brim). `generate_villager_skins.py` regenerates them; `generate_pan_de_pascua.py` draws the new item.

## Version 1.7 (en desarrollo): ecosistema de lobos
### Etapa 1: manadas y comportamientos (`pack/`)
- **Manadas** de cualquier `Wolf` (vanilla, Wild Wolf, Spirit Wolf): los lobos sueltos cercanos (16 bloques) forman manadas de hasta 20. Los lobos domesticados solo se agrupan con los del mismo dueño. Se guardan con el mundo (`WolfPackData`, SavedData por dimensión).
- **Individualidad:** las 30 personalidades existentes se traducen a 5 rasgos (sociabilidad, descanso, vagabundeo, voz, valentía) en `WolfTraits`. Los muy solitarios (solitary, independent) nunca se unen a una manada.
- **Comportamientos (manadas salvajes):** sentarse (`PackRestGoal` ligero), descansar en un lugar resguardado (`PackRestGoal` profundo, más probable de noche, junto a su compañero), deambular por el territorio (`PackWanderGoal`), comunicarse (aullidos y respuestas, los demás acuden al llamado) y proteger (si hieren a un miembro, los valientes cercanos atacan al agresor; no ataca al dueño ni con Paz).
- **Relaciones:** cada lobo tiene un compañero (el que más tiempo pasa cerca); lo sigue y descansa a su lado.
- **Rendimiento:** un solo pase por segundo por dimensión, sin buscar entidades en el mundo; la protección es por evento.
- `/wolfpack` (op) lista las manadas de la dimensión, útil para probar.

### Etapa 2 + órdenes para lobos domesticados
- **Necesidades** (`WolfNeeds`): hambre, sed, energía y compañía (0-100) guardadas en el propio lobo; la salud es la real. Se actualizan cada 10 s por lobo, escalonado. **Hambre y sed tardan unos 60 minutos reales en pasar de 100 a 0** (`NeedsDecay`, reloj del mundo guardado en cada lobo; sin simular el tiempo descargado). Bien cuidado se cura; con hambre o sed a 0 se debilita (sin morir solo por eso).
- **Comportamiento según necesidades:** sed baja -> busca agua y bebe (`SeekWaterGoal`); hambre -> carne en el suelo o caza (`SeekFoodGoal`, los lobos que cazan reparten con la manada); cansado -> se sienta a descansar (`PackRestGoal`); herido grave (<=30%) -> huye del agresor y se recupera sentado (`RecoverGoal`).
- **Alerta:** al quedar gravemente herido, el dueño recibe «¡Un miembro de tu manada necesita ayuda!» con coordenadas; los lobos protectores acuden y los salvajes responden al llamado.
- **Órdenes** (`WolfOrder`): `follow`, `stay`, `protect` (ataca lo que amenaza al dueño o a la manada), `wander` (vive alrededor de su casa: deambula, se sienta, bebe, busca comida) y `return` (vuelve a su casa y luego deambula). Comandos provisionales hasta la interfaz: `/wolforder <orden>` y `/wolfstatus`.
- Dar carne a un lobo propio con hambre ahora también sacia su hambre.

### Etapa 3: interfaz del lobo domesticado
- **Clic derecho con la mano vacía** sobre tu lobo abre su menú (mismo estilo que el de los aldeanos): nombre, manada, orden actual, barras de salud, hambre, sed, energía y compañía, y botones Seguirme / Sentarse / Proteger / Deambular / Volver a casa. Los botones envían la orden al servidor (`WolfOrderPacket`), que la valida y devuelve los datos frescos; los números se refrescan cada segundo.
- **Shift + clic derecho** conserva el comportamiento vanilla (sentar/levantar) y, en forma de lobo, el hablar con lobos.
- `/wolforder` y `/wolfstatus` siguen disponibles. Protocolo de red subido a "3".

### Etapa 4: El Tótem de la Sabiduría (antes "Madre Loba"), Vara de la Manada y Libro de la Luna
- **El Tótem de la Sabiduría** (`totem/`, bloque `pack_totem`): cubo de madera con esquinas de piedra; la cara frontal muestra a la Madre Loba abrazando a un cachorro, y mira hacia quien lo coloca. Receta: Flor Espíritu, 2 huesos y 4 ladrillos de piedra musgosos. Su guardián es quien la coloca (o el primero que toca una sin dueño).
- **Niveles y poderes** (por lobos vivos de la manada del guardián, hasta 20): I (1-4), II (5-8), III (9-12), IV (13-16), V (17-20). Regeneración básica y Mayor recuperación son automáticos; Protección de la manada, Recuperación avanzada (llamar a un lobo caído, 1 cada 10 min) y Poder máximo se reclaman en el menú. Lo reclamado, los lobos caídos y el enfriamiento se guardan por jugador, así que romper y recolocar el tótem no permite reclamar dos veces. Si la manada se reduce, los poderes quedan inactivos y el menú lo indica.
- **Menú** (clic derecho): pestañas *Poderes* (estado, requisitos y descripción de cada uno) y *Lobos* (necesidades de todos los lobos vinculados, aunque estén lejos, y dónde está el agua).
- **Vara de la Manada** (`item/PackStaffItem`): hierro arriba, lingotes de cobre a los lados y dos palos. Toca el Tótem de la Sabiduría para vincular la vara; luego clic derecho a tus lobos y el tótem pasa a ser su hogar. Shift + clic derecho a un lobo lo libera; shift + clic a el tótem borra la vara. Textura a partir de tu ilustración.
- **La vara también guía** (como la vara de un pastor): clic derecho al aire y deja un rastro de luz hacia el **agua** y la **comida** más cercanas (radio 32, recuperación de 4 s) y te dice dónde están; tus lobos con sed o hambre (<80) van hacia allí (`StaffGuide`, `WolfGuide`, `GuidedGoal`), aunque esté lejos, y al llegar beben o comen. Al hablar con un lobo sediento también te dice dónde hay agua.
- **Hablar** (botón del menú del lobo): si necesita algo (herido, sed, hambre, cansancio, soledad) lo dice con la voz de su personalidad; si no, usa los diálogos de siempre. Las 30 personalidades de lobo y las 40 humanas se agrupan en 6 voces (`WolfVoice`); los textos están en `dialogue_pack.py` y se cargan con `generate_pack_dialogues.py`.
- **Saludos:** cuando el dueño vuelve a casa (a 12 bloques del Tótem de la Sabiduría tras 90 s fuera), los lobos vinculados corren a saludarle, cada uno a su manera. Los aldeanos de la Aldea Salvaje saludan a quien llega en forma humana (de día con voz humana, de noche con voz de lobo).
- **Libro de la Luna:** libro abierto con ilustración y 20 páginas (nuevas: recetas, órdenes y menú, Tótem de la Sabiduría, vara, hogar y saludos). Las recetas se dibujan como cuadrícula de crafteo con los objetos reales, leídas de las recetas del juego. Puedes sustituir cualquier PNG de `textures/gui/book/`.
- **Agua:** detección por anillos, memoria del último sitio, oportunista si pasan cerca, y animación de beber (cabeza que baja y chapotea, salpicaduras y sonido).

### Camas de paja, criar y aldeas subterráneas
- **Cama de paja** (`straw_bed`; receta: 6 trigo): un lobo cansado (energía <40, o <65 de noche) busca una cama libre a menos de 12 bloques, se acuesta y recupera ~1,8 de energía por segundo y algo de vida (`UseBedGoal`). Cada cama la usa un lobo a la vez. Los salvajes siempre; los domesticados si están en *Deambular* o *Volver a casa*.
- **Criar / No criar:** cuando el lobo tiene corazones, el menú activa los botones. *Criar* manda a los dos lobos propios con corazones a buscarse (el cachorro nace por el sistema normal); *No criar* apaga los corazones.
- **Aldeas subterráneas de adobe** (`generate_cave_village.py`): hechas solo de **ladrillos de adobe** (`mud_bricks`) y **adobe compactado** (`packed_mud`). Una plaza con el Tótem de la Sabiduría sobre una tarima, dos estanques, cuatro pilares ceremoniales y ocho puertas a casas (forrajero, chamán, cazador, pastor, ermitaño), un jardín musgoso con estanque y un cobijo con camas de paja y lobos. Cada pieza excava su propia sala y la envuelve en adobe, así que funciona dentro de roca maciza.
- **Compatibilidad comprobada:** estructura, conjunto de estructuras (otra `salt`, 24/9), etiqueta de biomas y piscinas propias; paso `underground_structures`; no se toca nada de la Aldea Salvaje (que sigue en superficie y en bosques de lobos). Biomas: cuevas frondosas, cuevas de goteo, pantano y manglar (bajo tierra).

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

## Version 1.6: talking, baking and faces
- **Wolf-form players talk to wolves "normally".** With an empty hand: right-click a calm wild wolf (it becomes your friend and greets you),
  right-click a wolf that is not yours (angry, or tamed by someone else) to talk, or sneak + right-click any wolf, including your own.
  This works with vanilla wolves, wild wolves, spirit wolves and wolfwalker villagers.
- **Chat:** when you write in the chat in wolf form, the 2 closest wolves / wolfwalkers within 16 blocks answer in their own personality
  (short delay, 3 s cooldown). In human form nobody answers.
- **Personalities:** wolves and wolf-form villagers use the 30 wolf personalities, villagers in human form use the 40 human ones. Each villager has one of each
  and alternates between them when it changes form (night = wolf personality, day = human personality). New villagers avoid the personalities their neighbours already have.
- **Dialogues:** every personality now has 8 lines (6 for anybody, 2 for a wolf-form player) and never repeats the same line twice in a row.
  Lines live in `dialogue_extra.py` + `generate_dialogues.py`; run `python3 generate_dialogues.py` to rewrite the language files.
  Latin-American Spanish (es_cl, es_mx, es_ar, es_uy, es_ve, es_ec) now has its own copy, because Minecraft only falls back to English.
- **The Baker really bakes:** by day, every minute he takes a batch out of the oven: 2-3 loaves of Bread, and a whole Pan de Pascua every second batch
  (dropped next to him; he stops when 8 loaves are lying around). The first batch comes out at sunrise. His trades are restocked too.
- **Villager faces and hats:** eyes and brows moved down (eyes now level with the top of the nose, with a forehead above), beards and face paint start below the eyes,
  the straw hat and the baker's cap got a proper weave / pleats. `python3 generate_villager_skins.py` redraws all skins.
- **Pan de Pascua is now a cake-like block:** the whole loaf (6 slices) is ONE item that takes one slot (stack of 1, like a cake). Place it and right-click to eat one slice
  (2 hunger + short Regeneration); the 6th slice removes it. Recipe gives 1 loaf; the baker sells 1 loaf for 2 emeralds. `generate_pan_de_pascua.py` redraws the textures.
- **The Book of the Moon** (guide book): craft with a bone + a book (shapeless). Right-click to read 11 pages about the brooch, wolf form, the pack, howl, talking, personalities, the village, the baker and the recipes. Pages are the language keys `book.wolfwalkers.moon.N`.

## Créditos
Wolfwalkers Mod, creado por **Tobal Studio**. Licencia: MIT.

## Version 1.6.5
- **Armaduras para lobos** (cuero teñible, cobre, hierro, oro, diamante, netherita): clic derecho a tu lobo para ponerla, tijeras para quitarla. Aceptan las **plantillas de armadura** (acabados) en la mesa de herrería, como cualquier armadura: el acabado se ve en el ítem y sobre el lobo.
- **Guardia Caminante Lobo**: doble de vida, daño y resistencia; lleva armadura de lobo. Las aldeas de caminantes lobo siempre tienen uno.
- **Aldeas que se repueblan** (vanilla y de caminantes lobo) y **opiniones divididas** de los aldeanos vanilla, con un Predicador del Odio y uno de la Compasión por aldea.
- **Tótem de la Sabiduría**: es el hogar (en 3D, también en cuevas) de los lobos vinculados; menú nuevo con localizador y botones «Buscar» / «A casa».
- Detalle completo en `CHANGELOG.md`. `generate_wolf_armor.py` redibuja las texturas de armadura.

## Version 1.8: village life
- **Talk to villagers:** sneak + right-click a vanilla villager to chat (day, news, work, weather, wolfwalkers) or trade.
- **Preacher of Both Paths** and a **village-opinion bar** ("not evil" vs "follow the hatred") shown near any preacher.
- **Raids on the wolfwalkers** (first side quest): furious villagers attack a wild village; defend it for rewards
  (enchanted book 10%, emeralds 50%, tame wolf 20%, diamonds and/or a valuable gift 30%). Operators: `/wolfraid start|cancel`.
- **Wild villages are now much rarer** (`spacing 40 / separation 14`).
- `python3 lang_villagelife.py` regenerates the new texts.

## Version 1.9: favours and children
- **Children that answer what you ask:** each child has an age (toddler / child) and a personality (curious, shy, playful, bold),
  and answers the day, news, work, weather and wolfwalkers questions in its own voice. Children give no errands.
- **"Can I help?" favours:** a new button in the villager chat. Errands: bring items of the villager's trade, hunt monsters
  near the village, or carry a message to a neighbour (two days, up to four at once). Hand them in with the same button.
- **Individual trust:** whether a villager asks you for anything depends on ITS opinion of wolfwalkers (hostile 10%, wary 35%,
  doubtful 60%, friendly 80%, devoted 92%), on your standing in its village and on the trust you already earned with it.
  Favours add trust; at a threshold its opinion rises one step. Hostile villagers need the most effort and forget over time.
- **Village standing** (-100..100, shown in the chat as Outcast ... Beloved): favours raise it, hitting or killing villagers
  (or their golem) lowers it, and it cools down on its own. When it is high, word spreads and neighbours think better of
  wolfwalkers; a wolf-form player who attacks villagers gives wolfwalkers a bad name.
- **Book of the Moon:** now 33 pages (the last 10 about talking, opinions, children, favours, standing, trust, raids, the reputation bar, its extremes and raids for a bad name).
- **Reputation bar (1.9.1):** a green/red side bar shows your standing in the village you are in. Full green: discounts, a special trade, gifts and more favours. Full red: the Evil Eye, no trading, golems attack, and trust is twice as hard to win back. A bad name (Outcast) also brings angry villagers to raid wild wolfwalker villages, never two raids at once.
- **Talking:** the villager stands still and faces you while the chat screen is open.
- `python3 lang_villagefavors.py` regenerates the new texts, `python3 generate_book_village.py` the new book illustrations.
- Network protocol is now **6** (client and server must have the same version).


---
**Nota (limpieza):** los scripts generadores de Python (`generate_*.py`, `lang_*.py`, `dialogue_*.py`, `check_book_text.py`) ahora viven en `tools/`. Se ejecutan desde la raíz del proyecto, p. ej. `python3 tools/generate_dialogues.py`.
# Actualización 1.10 «Over the Hedge» 

`mod_version` = **1.10.2**. Reúne las dos líneas de trabajo que estaban separadas:
- **Rama 1.11.0:** cazadores de lobos, incursiones por oleadas, 18 piezas de estructura nuevas.
- **Rama logros / 1.10.2:** 7 logros, discos de música, hambre y sed más lentas, animación de lobos dormidos, cámara al dormir.

## Qué NO está verificado (leer primero)
No se pudo compilar ni ejecutar el mod (no hay acceso al repositorio de Forge/Minecraft). Se comprobó: todos los JSON son válidos, las llaves/paréntesis de todos los .java están balanceados y toda referencia a una clase del propio mod existe. Falta: `./gradlew build`, `runClient` y `runServer`.
Los puntos de mayor riesgo de compilación siguen siendo los de la 1.11.0 (APIs de Minecraft escritas de memoria): `CrossedArmsItemLayer` en `HunterRenderer`; `isPositionEntityTicking`, `checkAnyLightMonsterSpawnRules` y `setAlertOthers` en `WolfHunter`/`WolfwalkerRaid`; `SpawnPlacementRegisterEvent.Operation.REPLACE` en `ModBusEvents`; `ProjectileImpactEvent`/`Arrow(Level, LivingEntity)` en `WolfwalkerRaid`.

## Cómo se fusionó
- Lo que solo cambió una rama se tomó tal cual (cazadores, estructuras y pools de A; logros, sueño, necesidades y renderers de B).
- Archivos que tocaron las dos, fusionados a mano:
  - `WolfwalkerRaid`: se conservó el sistema de oleadas de A y se le añadió el registro de quién participó (`fighters` + `onRaiderHurt`) y el disparo del logro *defender la aldea* al ganar una incursión no «enfadada».
  - `ReputationEvents`: método `clearAll` (A) + disparo del logro de aldea hostil (B).
  - `ModItems` / `ModCreativeTabs`: huevo del cazador (A) + 7 iconos de logro y 3 discos (B).
  - 8 archivos de idioma: unión de claves (sin ninguna clave en conflicto; 1391 por idioma).
  - `CHANGELOG.md`: una sola sección «1.10 · Over the Hedge».
- `WolfwalkersMod` y `ModNetwork` salen de B (registro de sonidos/discos, disparadores de logros, paquete de sueño). `SessionCleanup`, `ModBusEvents`, `ModEntities` y `ClientModEvents` salen de A.

## Cosas a revisar
- **Versión:** pasa de 1.11.0 / 1.10.1 a **1.10.2** (el cambio de protocolo de red 9 → 10 de la rama de sueño sigue; cliente y servidor deben usar la misma versión).
- **Logros nuevos de cazadores:** no hay ninguno; los 7 logros existentes no cambian. Si quieres, se pueden añadir (p. ej. por derrotar a un líder de cacería).
- Se descartó `patches/cambios-1.10.2.patch` (ya está aplicado) y se omitió la mención a `tools/needs_check/NeedsDecayCheck.java` del changelog, porque ese archivo no venía en ninguno de los dos zips.
- Las limitaciones de la 1.11.0 siguen vigentes: balance de números por afinar, piezas de estructura «geométricas» generadas por código.

## Para probar en juego
`/summon wolfwalkers:wolf_hunter`, `/wolfraid start` (oleadas, capitán, aparición lejos; ganar una incursión y comprobar el logro), `/locate structure wolfwalkers:wild_village` (y `cave_village`, `cave_ruin`), dormir en cama de paja con un lobo (animación y ojos cerrados), dormir en cama (cámara en tercera persona) y comprobar que hambre/sed tardan ~60 min.
