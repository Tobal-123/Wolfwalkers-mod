# Changelog — Wolfwalkers Mod

Autor: **Tobal Studio**. Formato: una sección por versión; dentro, lo nuevo, lo cambiado y lo corregido.
Todo lo desarrollado desde la 1.6.0 (manadas, Madre Loba → Tótem de la Sabiduría, cuidados y aldeas subterráneas,
armaduras, guardia, aldeas vivas y opiniones de los aldeanos) forma **una sola versión: la 1.7.0**. Los números
1.8.0, 1.9.x y 2.0.0 que aparecían antes eran etapas internas de esta misma entrega y ya no son versiones.
`mod_version` en `gradle.properties` está en **1.19.0**.

## 1.19.0 — Aldeas subterráneas que crecen

> No compilado contra Forge ni probado en juego (verificado solo con una simulación del ensamblado jigsaw).

**Nuevo**
- Túneles que hacen de caminos: recto, codo a izquierda y derecha, zigzag, bifurcación y cruce, con versión en ruinas.

**Corregido**
- Las plazas de adobe y de ruinas generaban solo la plaza: sus jigsaw estaban un bloque dentro de la pieza.

**Cambiado**
- Profundidad jigsaw de `cave_village` y `cave_ruin`: 6 → 7.

Los cambios se ven en chunks nuevos. Al regenerar estructuras, ejecutar al final `python tools/aldeas_tuneles.py`.

## 1.18.0 — Gansos, plazas nuevas y torre de escalera

> No compilado contra Forge ni probado en juego.

**Nuevo**
- Ganso (`wolfwalkers:goose`): modelo, textura y animaciones propias (picoteo, amenaza con el cuello estirado, aleteo). Aparece en llanuras, prados, pantanos y ríos; nada; huye de los lobos; se cría con semillas.
- Ganso relleno en dos pasos (antes «ganso asado»; el identificador `roast_goose` no cambia): ganso crudo + manzana en la mesa de trabajo da el ganso relleno crudo, que se asa en horno, ahumador o fogata. Sustituye a la receta con pollo. Etiquetas `forge:raw_meats` y `forge:cooked_meats`.
- Brillo nocturno en los ojos de los lobos vanilla y de los lobos del mod con ojos naturales.

**Cambiado**
- Plazas subterráneas: plaza de adobe (pórtico, puestos, jardineras), gruta (puente, roquedos, azaleas) y santuario en ruinas (columnas, arco, estatua de lobo).
- Pozo entre niveles: octogonal y abovedado, con rellanos y balcón. Torre a la superficie: entramado de madera, barandilla y tejado.
- Texturas navideñas a 32×32.

**Corregido**
- Vecinos y gatos aparecen sobre suelo firme, fuera de donde se levanta la torre; los que estén allí se apartan antes.
- Cama de la habitación superior de la taberna aldeana (la alfombra sustituía el pie).

**Eliminado**
- La col propia. Los mundos antiguos ignoran el objeto retirado.

**Aldeas ya generadas:** conservan su plaza, su torre y su taberna; los cambios de estructuras se ven en chunks nuevos.
La torre nueva también se levanta en aldeas antiguas que aún no tuvieran escalera.

Orden al regenerar: los generadores anteriores, después `tools/texturas_navidad.py`, `tools/goose_texture.py` y, al final, `tools/mejorar_plazas.py`.

## Arreglos: figuras del pesebre y luz en la aldea subterránea

- María y José: cara y túnica nuevas; UV corregidas en los modelos de más de un bloque (se veían con texturas ajenas).
- Taberna, mercado, escuela, termas, corral y telar: más faroles y detalles (chunks nuevos; `tools/mejorar_aldeas.py`).

## 1.17.0 — Aldeas subterráneas más vivas

- Recámaras nuevas: taberna, mercado, escuela, termas, corral y telar, unidas por galerías.
- Ruinas: taberna, mercado, escuela y termas derrumbados, y una cripta.
- La plaza de la gruta tiene vecinos, gatos, campana y bancos. Sonidos de vida cotidiana.
- Escalera de caracol de la plaza a la superficie (también en aldeas ya generadas; sustituye los bloques de esa columna).
- Las recámaras nuevas solo aparecen en chunks nuevos. Si se regeneran plantillas: `python tools/aldeas_vivas.py`.

## 1.16.0 — Pesebre, mesas y sillas

- Acebo, hiedra, laurel, corona, cruz de paja y demás decoraciones pasan a modelos 3D.
- Silla rústica nueva; sillas y bancos sirven para sentarse. Las mesas sirven comida (clic para poner o recoger).
- Portal de Belén con figuras 3D en la aldea salvaje y en la subterránea (chunks nuevos). En aldeas ya generadas:
  `/place template wolfwalkers:nativity/stable`. Sustituye al nacimiento anterior de aldeanos y animales.
- Si se regeneran las plantillas, ejecutar después `python tools/pesebre.py`.

## 1.15.0 — Navidad irlandesa del siglo XVII

**Nuevo** (contenido permanente, sin fecha de activación)
- Decoraciones, paja de techar, piedra tallada y muebles rústicos.
- Panes, ganso, pastel de carne, frutos secos, col y nabo. Sin alcohol.
- Las aldeas reciben una vez un mercado, coronas y velas, que se quedan.
- Cada tarde: reunión junto al fuego, villancicos, relatos y teatro (mimos y reyezuelo en días alternos). Campanas cada mañana.
- Regalos (agacharse + clic derecho con comida de fiesta) y encargos de preparativos.
- Lobos que descansan junto al fuego. Casa rural con techo de paja (chunks nuevos).

Recursos: `tools/generate_christmas_assets.py`. Pendiente: compilar y probar en juego.

## Navidad: plaza renovada

**Cambiado** (solo en aldeas nuevas; `tools/mejorar_navidad.py`)
- Árbol más grande (12 de alto), con luces de colores, adornos y estrella.
- Decoración en las demás aldeas y tabernas: estandartes, velas, faroles y un regalo (`tools/decorar_navidad.py`, ejecutar después de los generadores).
- Regalos que se abren (4 cofres con premios), nieve al pie, campana y Pan de Pascua en el puesto.

## 1.14.1 · Arreglo de arranque

**Corregido**
- El juego se cerraba al iniciar (`Nonnull heightmap types or spawn placement types...`) por la regla de aparición de `minecraft:wolf`.

## 1.14.0 · Regresan los lobos vanilla

> No compilado contra Forge ni probado en juego.

**Nuevo**
- Vuelven a aparecer los lobos vanilla (`minecraft:wolf`), con las mismas interacciones que los lobos del mod.
- Las 9 variantes de la 1.20.5, según el bioma: pálido (taiga), bosque (forest), ceniza (snowy_taiga), negro
  (old_growth_pine_taiga), castaño (old_growth_spruce_taiga), oxidado (sparse_jungle), manchado (savanna_plateau),
  rayado (wooded_badlands) y nevado (grove). Las texturas son propias; el pálido usa la original del juego.
- Las crías heredan la variante de uno de sus padres vanilla.
- Las 9 variantes también se pueden elegir con la tecla **K** para la forma de lobo.

**Corregido**
- El pelaje rayado del mod no se podía elegir en el menú K.

**Cambiado**
- Forge 47.4.0; el mod declara solo Minecraft 1.20.1. Protocolo de red **13 → 15**: cliente y servidor deben usar la misma versión.
- README al día con la versión actual.

**Notas**
- Los lobos vanilla que ya existían en el mundo se quedan como pálidos.

## 1.13.0 · Tabernas con vida

> No compilado contra Forge ni probado en juego.

- Los habitantes se sientan en los taburetes, miran alrededor, charlan, comen y beben; quien está de pie pasea (`tavern/TavernLife`).
- Interior de la taberna Wolfwalker rehecho en torno al fuego (solo en chunks nuevos); el exterior no cambia.
- Ajedrez: los sonidos solo los oye quien tiene el tablero abierto, y mover o capturar una pieza suena.

## 1.12.0 · Tabernas vivas

> No compilado contra Forge ni probado en juego: solo revisión de sintaxis y comprobación de las plantillas por script.

**Corregido**
- No se podía interactuar con los habitantes de las tabernas: al estar sin IA se trataban como decorado. Ahora conversan,
  comercian y dan encargos, también en tabernas ya generadas (`tavern/TavernResidents`).
- Sus ofertas no se reponían nunca; ahora, una vez al día.

**Nuevo**
- Quien está jugando al ajedrez contesta sin abrir menús ni dejar la partida. Entre partidas de clientes hay 2 minutos de descanso.
- Comida en el tabernero (carnicero aldeano, panadera Wolfwalker). Farmer's Delight opcional.
- Habitaciones de alquiler por una noche con llave: aldeana 2 sencillas (1 esmeralda) y 1 superior (4 esmeraldas, da
  Regeneración y Absorción al despertar); Wolfwalker, dormitorio de 3 camas (4 lingotes de hierro).
- Dormir en ellas no cambia el punto de aparición. Sus camas y puertas no se rompen en supervivencia.

**Limitaciones**
- Las habitaciones solo aparecen en tabernas generadas en chunks nuevos.
- Una llave sirve en cualquier taberna con habitaciones de la misma categoría.

## 1.11.0 · Comerciantes errantes y Ajedrez de las dos culturas

Notas de la entrega: `ACTUALIZACION_1.11.md`. Protocolo de red **10 → 13**: cliente y servidor deben usar la misma versión.

> Los sonidos de jaque y las animaciones de sentarse no se han compilado contra Forge ni probado en juego (solo revisión de sintaxis).

**Nuevo**
- **Sonidos de jaque**: al dar jaque (también jaque mate) suena el bando que lo da, una vez por jugada: aullido de lobo los
  Wolfwalkers, cuerno de cabra los aldeanos. Eventos `chess.check_wolf` y `chess.check_villager` (reutilizan sonidos vanilla), con subtítulos.
- **El rival se sienta a jugar** (`chess/ChessSeats`): al retar a un aldeano, comerciante errante o Wolfwalker, camina hasta el tablero, se sienta
  (taburete, losa o suelo), no hace otra cosa mientras dura la partida y se levanta al terminar. En forma de lobo usa la pose de sentado de los lobos.
  Si le hieren o hay un monstruo a la vista se levanta y el desafío termina; si el jugador se desconecta se levanta y la partida queda en el tablero.
- **Ajedrez de las dos culturas**: bloque tablero con partida guardada (se recoge con su partida), interfaz propia con movimientos
  legales resaltados, jaque, enroque, captura al paso, promoción elegible, reiniciar, rendirse, tablas y animación de las piezas.
  Modos: jugador contra jugador, contra la IA (3 niveles) y ver jugar a la IA (para las tabernas). Cerrar la ventana no pierde la partida.
- **Comerciantes errantes**: un comerciante aldeano que llega caminando a las aldeas Wolfwalker y un comerciante Wolfwalker que llega a las
  aldeas vanilla, cada uno con su carpa (se planta de noche en el camino y junto a la aldea), su puesto y su mercancía. Viajan como mucho
  3 días, se quedan un día y se marchan. Aparecen poco: 1 por aldea a la vez, 2 días entre visitas, 3 por mundo.
- El comerciante aldeano vende el tablero de ajedrez.
- Motor de ajedrez (`chess/`) con pruebas perft; protocolo de red 12 (paquetes 17 y 18; hoy protocolo 13, ver abajo).

- **Interfaz del ajedrez en 3D**: cámara en perspectiva sobre un tablero con grosor, con estatuillas de vóxeles hechas a partir del arte de
  cada pieza (misma figura en la interfaz y sobre el bloque colocado en el mundo). Botón derecho para girar, rueda para acercar, `R`
  para restablecer; las figuras se levantan y se deslizan al mover.
- **Receta del tablero**: granito a los lados y diorita en el centro (fila del medio), con tres botones de roble oscuro arriba y tres
  de abedul abajo; o bien tres de abeto arriba y tres de roble abajo.
- **Piezas nuevas** (láminas en `tools/art/`, atlas generado con `tools/process_chess_pieces.py`): cada cultura en versión clara y
  oscura; botón para intercambiar qué cultura lleva las blancas.
- **Retar a un aldeano al ajedrez** (botón nuevo en la charla): juega en un tablero cercano, a su propio nivel (novato, casual o
  hábil, fijo para cada aldeano). Los niños son flojos, aunque uno de cada cinco sabe algo; el viajero del tablero y los sabios
  Wolfwalker juegan mejor. Si le ganas, paga (una vez al día por aldeano).
- **Tabernas** (aldeana y Wolfwalker): estructuras raras, lejos de las aldeas, con barra o mostrador, cocina, chimenea o fogata,
  mesas, un tablero libre y otro con una partida de la IA contra sí misma, y cinco habitantes (el tabernero vende comida).
  Los comerciantes errantes pasan la noche en una taberna si hay una a menos de ~80 bloques.
- **Niños Wolfwalker y reproducción**, como los aldeanos vanilla: dos adultos con comida suficiente y una cama libre cerca tienen
  un hijo (crece en 20 minutos, no lucha, se pueden charlar con él). Recogen la comida que les tiras (pan, patata, zanahoria,
  remolacha, pan de pascua, galleta de jengibre).
- Efecto «Furia de lobos» (`village/WolfFury`): solo en aldeas salvajes y subterráneas con reputación -90 o menos. Hasta 30 lobos; cada baja trae 2 más; termina al morir.
- Tras morir, la aldea no vuelve a enfurecerse (para poder hacer favores) salvo que la reputación se recupere y vuelva a caer, o que hieras a su gente otra vez.

**Cambiado**
- Clic derecho (sin agacharse) abre la charla con aldeanos **y caminantes lobo**. Solo se comercia con el botón «Comerciar».
- Los caminantes lobo comparten charla, favores, marcadores, reputación, descuentos, regalos y oferta especial. Se elimina el menú antiguo (`NpcMenuScreen`, `NpcActionPacket`).
- Herir o matar caminantes lobo ahora baja la reputación de su aldea.
- Protocolo de red 10 → 11: cliente y servidor deben actualizarse a la vez.
- Se sustituye el renderizador del aldeano vanilla por `SeatedVillagerRenderer` (idéntico salvo al estar sentado). Otro mod que también lo sustituya puede entrar en conflicto.
- Protocolo de red 12 → 13 (paquete 19, `ChessSeatPacket`).

**Corregido**
- Torre de vigilancia: la escalera colgaba en el aire (sin bloque detrás); ahora tiene un respaldo de tablones.
- Aldeas: la de cueva evita las minas y la de superficie evita las aldeas vanilla (`exclusion_zone`).

**Pendiente**: que los clientes de las tabernas estén sentados de forma habitual (hoy solo se sientan los rivales de un desafío).

## 1.10 · Over the Hedge — tu reputación y tus acciones sí importan

Esta versión reúne en una sola entrega lo que antes eran dos líneas de trabajo (la «1.11.0» de cazadores, oleadas y aldeas, y la «1.10.2» de logros, hambre/sed y sueño). `mod_version` = **1.10.2**.
Hilo conductor: lo que haces tiene consecuencias visibles. Los aldeanos opinan de ti y reaccionan ante los cazadores, las aldeas que te odian te atacan por oleadas, defenderlas (o ser odiado) cuenta para los logros, y tus lobos necesitan cuidados reales.

> **Aviso de verificación:** esta versión se fusionó y escribió sin poder compilar contra Forge (el entorno de trabajo no tiene acceso al repositorio de Minecraft Forge ni a un JDK completo).
> Hay que ejecutar `gradlew build` y probar en `runClient`/`runServer` antes de publicar. Ver `ACTUALIZACION_1.10.md`.

### Nuevo: Cazadores de lobos (`entity/WolfHunter`, `hunter/*`)
- Entidad hostil con tres roles: **explorador** (común), **rastreador** (huele de más lejos, sigue rastros más tiempo) y **líder de cacería** (raro, resistente, organiza expediciones y no pelea solo).
- Patrullan los bosques en partidas de 1-3 (máx. 5 al unirse). Aparecen solo en `#wolfwalkers:wolfwood_biomes`, con reglas propias: 1 de cada 3 intentos, nunca con 4 o más cazadores en 96 bloques.
- **Rastreo de manadas** (`HuntRegistry`): cada segundo un cazador puede notar rastros de lobos o de un jugador en forma de lobo; la probabilidad crece con el tamaño del grupo y la cercanía, baja si el jugador va agachado. Con suficientes pistas siguen el rastro y avisan a los cercanos; con suficientes pistas **cerca del territorio** de una manada, la partida descubre su guarida y marcha hacia ella (las manadas grandes la revelan con menos pistas). Solo entonces los lobos domados de esa manada pasan a ser presa. Nada de esto se guarda en disco: caduca solo y se vacía al cerrar el servidor.
- No atacan a otros animales. Atacan lobos salvajes, y a jugadores en forma de lobo salvo con **Paz** o si una aldea que los estima los ampara.
- Retirada cuando están en inferioridad numérica o heridos; el líder nunca ataca solo ante 3 o más lobos.
- **Aldeanos y reputación** (`HunterEvents`, `HunterSentiment`): cada aldeano habla según su propia opinión; los amigos avisan al jugador acosado, los hostiles delatan su posición. Matar a un cazador cambia la reputación según lo que piensen los vecinos (+3…-3).
- Recursos: huevo de aparición, 3 skins, botín, claves de idioma (en/es), página 39 del Libro de la Luna.

### Cambiado: Incursiones por oleadas (`village/WolfwalkerRaid`)
- 2 oleadas (3 si hay 6+ lobistas o la aldea te odia, 4 si ambas). Oleada 1: soldados; después se suman **brutos** (36 PV, armadura 6), **arqueros** (disparan desde 5-14 bloques al defensor más débil) y, en la última, un **capitán** (44 PV; refuerza el daño; si cae, los demás flaquean 20 s).
- La siguiente oleada entra tras 10 s de respiro, o antes si quedan pocos, o a los 2 min aunque queden rezagados.
- Aparición en un anillo de 24-38 bloques del centro, **nunca a menos de 22 bloques de cualquier jugador**, solo en chunks que procesan entidades, buscando suelo en superficie y en cuevas.
- Tiempo límite proporcional (4 min + 2 min por oleada adicional). Recompensa mayor con más oleadas.

### Nuevo: Estructuras (`tools/generate_structures.py`, 18 piezas nuevas)
- **Aldeas salvajes**: segunda plaza (`clearing`), `longhouse`, `garden`, `wolf_yard` (patio compartido lobos-personas), `well`, `watchtower`, `woodshed` y caminos `path_short` que se adaptan al terreno y encadenan (profundidad 2 → 3).
- **Aldeas subterráneas**: `plaza_grotto`, `forge`, `storehouse`, `shrine` (santuario del espíritu lobo), `mushroom_farm` y `shaft` (pozo con escalera de caracol a un segundo nivel).
- **Ruinas**: las piezas antiguas ahora salen con deterioro **leve o fuerte** (procesadores `ruin_light`/`ruin_heavy`), más `ruin_collapsed`, `ruin_overgrown`, `ruin_hunter_camp` y `ruin_cellar`, con **diarios** que cuentan lo ocurrido.

### Nuevo (logros): pestaña de logros "Wolfwalkers: Spirit of the Wolfwood" (`advancement/`, `data/wolfwalkers/advancements/`)
- 7 logros con los avances nativos de Forge 1.20.1; el progreso lo guarda el propio jugador (sobrevive a salir y entrar, y nunca se concede dos veces).
- Árbol: raíz → El príncipe de los lobos → Con esta vara harás mis milagros → Alfa y Omega; raíz → When Does a Man Become a Monster? → Determinación maligna; raíz → ¡Un héroe entre los lobos!; raíz → La canción de las arboleras.
- Iconos: 7 ítems ocultos `advancement_icon_*` (fuera de las pestañas creativas) con las imágenes aportadas (64×64).
- Triggers propios (`ModTriggers`): `killed_wolfwalker`, `defended_village`, `hated_village`, `crafted`, `guided_pack`, `totem_ritual`.
- Enganches mínimos (solo avisan, no cambian mecánicas): `WolfwalkerRaid` (quién participó + victoria no "angry"), `ReputationEvents` (barra roja llena + Mal de Ojo), `WolfGuide`/`StaffGuide` (quién envió a los lobos y cuántos), `AdvancementEvents` (muerte de Wolfwalker, fabricación, ritual del tótem).
- Ritual del tótem (`TotemRitual`): pozo 3×3 de agua (fuentes), ladrillo de piedra (o musgoso) en el centro y el tótem encima; 12 bloques sólidos alrededor y suelo sólido. Se comprueba al colocar el tótem y al tocarlo.

### Completado: los tres discos musicales
- Los discos tenían texturas, modelos, sonidos y tags pero no estaban registrados: ahora `ModItems` los registra (`RecordItem`), `ModSounds.SOUNDS` se registra en el bus, con textos en todos los idiomas y en la pestaña creativa. Los suelta un creeper abatido por un esqueleto (tag `creeper_drop_music_discs`).

### Nuevo: animación de los lobos dormidos (`client/SleepingWolfModel`, `pack/WolfSleep`)
- Al dormir en una cama de paja, o en el descanso profundo de las manadas salvajes, el lobo se recuesta, respira y mueve una oreja de vez en cuando.
- Duerme con los ojos cerrados (texturas `*_sleep.png`; aún no en lobos vanilla ni en los skins Link y Loona).
- Sentarse (orden del jugador, descanso corto o recuperarse de heridas) se ve igual que antes.
- Protocolo de red 9 → 10: servidor y cliente deben usar la misma versión del mod.

### Cambiado: velocidad de hambre y sed (`pack/WolfNeeds`, nuevo `pack/NeedsDecay`)
- **Hambre y sed tardan ahora 60 minutos reales en pasar de 100 % a 0 %** en condiciones normales (antes: hambre ~21 min y sed ~15 min).
  El consumo es continuo: 0,28 puntos cada 10 s. Cada necesidad tiene su propia constante (`HUNGER_DRAIN_TICKS`, `THIRST_DRAIN_TICKS`) y son independientes.
- **Modificadores moderados** (antes no había ninguno): combatir +25 %, correr +15 %, y la personalidad suma o resta hasta un 8 % (los perezosos gastan menos,
  los aventureros más). Descansar o estar sentado no acelera nada. Tope total: de x0,9 a x1,4 (el peor caso, un lobo aventurero peleando sin parar, aguanta 45 min).
- Energía, compañía, curación y daño por inanición **no cambian**.

### Corregido
- **Falsas victorias en incursiones**: un atacante en un chunk descargado contaba como muerto. Ahora las muertes se registran por evento y un atacante "perdido" solo se descarta tras 60 s.
- Una incursión que no encontraba sitio se reintentaba cada 30 s (spawn/discard repetido); ahora espera 2 min.
- Flechas de los atacantes ya no hieren a otros atacantes.
- Estado estático que sobrevivía entre mundos en una misma sesión (`WolfChatEvents`, `VillagerHold`, `FavorMarkers`, `ReputationEvents`): nuevo `event/SessionCleanup`.

### Corregido: temporizadores
- El tiempo se mide con el reloj del mundo (`getGameTime`, el mismo en todas las dimensiones; dormir no lo toca) y la marca de la última actualización
  se guarda en el propio lobo, así que guardar/cargar, descargar el chunk o cambiar de dimensión no reinician nada.
- Si el reloj del mundo retrocedía (copia de seguridad restaurada, mundo copiado), el lobo **dejaba de consumir hambre y sed para siempre** hasta que el reloj
  alcanzaba la marca antigua. Ahora se resincroniza solo.
- El tiempo con el lobo descargado (jugador desconectado o lejos) sigue sin simularse más allá de 30 s por carga: nunca se vuelve a un lobo muerto de hambre.
- `WolfData.hunger/thirst` (campos que nadie usa) se dejan como estaban, con una nota para que nadie los vuelva a conectar a un segundo temporizador.

### Nuevo: cámara en tercera persona al dormir (`client/SleepCamera`)
- Al acostarte en una cama la cámara pasa a **tercera persona** para ver al jugador en la cama; al despertar vuelve la cámara que tenías.
  Solo es del cliente (no cambia nada en el mundo) y puedes seguir cambiando la vista con F5 mientras duermes.

## 1.10.1 · Easter eggs con etiqueta y encargos menos ambiguos

### Nuevo: Easter eggs por nombre (solo cambian cómo se DIBUJA el animal, `client/EasterEggs`)
- **Gato llamado "Argos"** (etiqueta de nombre): usa la skin de Argos y su nombre se ve en **dorado** (`RenderNameTagEvent`).
- **Lobo llamado "Link"**: skin del lobo de ojos azules (Twilight Princess), en cualquier bioma y dimensión.
- **Lobo llamado "Loona"**: skin de Loona (Helluva Boss), en cualquier bioma y dimensión.
- Se ignoran mayúsculas y espacios en el nombre. Valen todos los lobos: vanilla, Lobo salvaje y Lobo Espíritu. Los ojos brillantes personalizados no se dibujan encima.
- Texturas en `textures/entity/easter/` (`argos_cat`, `link_wolf`, `loona_wolf`, 64x32). Los renderers del lobo y el gato vanilla se sustituyen por
  `EasterWolfRenderer` y `EasterCatRenderer`, idénticos a los de vanilla salvo por la textura.

### Cambiado: diario de encargos (`village/VillagerFavors`)
- Cada encargo muestra ahora **dónde está el aldeano, desde donde estás tú**: distancia, rumbo (norte, suroeste...) y coordenadas X, Z. Si el aldeano
  está cargado se usa su posición actual; si no, la última conocida. Antes solo ponía "cerca de X, Z" del día que te lo pidió.
- Los **recados** guardan la posición del vecino (`TX/TY/TZ`) y el diario dice "a 85 m al sureste (120, -45)" en vez de "al bibliotecario de hacia el este":
  ya no hay confusión cuando hay dos del mismo oficio. Los recados antiguos siguen con el texto de antes.
- Si el encargo es de **otra dimensión**, el diario lo dice en lugar de dar unas coordenadas que no sirven aquí.
- Textos nuevos: `quest.wolfwalkers.message.where`, `quest.wolfwalkers.detail.where`, `quest.wolfwalkers.detail.otherdim` (8 idiomas).

### Ajustes de encargos (1.10.1)
- **Caza:** el radio sube de 96 a **160 bloques** alrededor del aldeano que pidió el encargo (los monstruos no suelen aparecer dentro de la aldea). Nuevas presas:
  **ahogado, disecado, vagabundo, araña de las cuevas y bruja**.
- **Símbolos:** ahora **«?» = te puede dar un encargo** y **«!» = ya puedes entregarlo** (antes estaban al revés).
- **Mensajes:** el aldeano destinatario muestra un **sobre** sobre la cabeza y su pantalla de charla tiene un botón propio, **«Mensaje de <oficio>»** (solo existe
  mientras llevas ese recado). Ya no se entrega solo al empezar a hablar. Al entregarlo, el remitente muestra su «!».
- **Ubicación exacta:** el diario da distancia, rumbo y **X, Y, Z** del aldeano que dio el encargo y del destinatario del recado.
- **Fallo del «!» que no aparecía:** `FavorMarkers` miraba cada 2 s y solo enviaba la lista si cambiaba, así que tras un cambio de dimensión, una reaparición o un
  cierre de sesión el cliente podía quedarse sin marcas. Ahora: revisión cada 1 s; revisión inmediata al terminar una caza, entregar un recado, recoger un objeto,
  dar un encargo o abandonarlo; la lista se reenvía siempre al entrar/cambiar de dimensión/reaparecer y cada 10 s.

> Sin compilar contra Forge (no hay acceso a los repositorios de Gradle en este entorno): hay que probarlo en juego.

## 1.10.0 · Armaduras de lobo encantables

### Nuevo
- **Las armaduras de lobo se pueden encantar** (`item/WolfArmorItem`, `item/WolfArmorTier`). Antes `getEnchantmentValue()` valía 0 y, como la
  armadura no es un `ArmorItem`, las categorías de vanilla la rechazaban. Ahora cada material tiene su encantabilidad (cuero 15, cobre 8, hierro 9,
  oro 25, diamante 10, netherita 15) y `canApplyAtEnchantingTable` acepta lo que admite un peto: **Protección, Protección contra el fuego,
  contra explosiones y contra proyectiles, Espinas, Irrompibilidad, Reparación y Maldición de desaparición**. Funciona en la mesa de encantamientos,
  con libros en el yunque y combinando dos armaduras. Los encantamientos de casco, botas y perneras (Respiración, Caída de pluma...) no se ofrecen. Las
  incompatibilidades (las cuatro protecciones entre sí, Reparación/Irrompibilidad...) las aplica el propio encantamiento, igual que en vanilla.
- **Los encantamientos actúan de verdad**: la armadura vive en la ranura de pecho del lobo, así que Protección y sus variantes entran en el cálculo
  de daño de vanilla, Espinas devuelve daño al atacante e Irrompibilidad reduce el desgaste que ya aplica `WolfArmorEvents.onDamaged`.
- **Reparación** (`event/WolfArmorEvents.onXpPickup`): el lobo nunca recoge orbes, así que la experiencia de su dueño lo repara. Al recoger un orbe,
  si no llevas nada con Reparación que arreglar (vanilla va primero), un lobo tuyo a 16 bloques con armadura dañada y Reparación recupera 1 punto
  de durabilidad por punto de experiencia. La experiencia sigue siendo tuya.
- **Brillo de encantamiento sobre el lobo** (`client/WolfArmorLayer`): se usa el mismo buffer de brillo que la armadura de vanilla.

### Sin cambios necesarios (ya funcionaba)
- Moldes de armadura: el tag `minecraft:trimmable_armor` ya incluye las seis armaduras, así que las recetas de herrería de vanilla aceptan los 16
  patrones y los 10 materiales; la capa de render dibuja el molde sobre el lobo y la etiqueta `Trim` viaja con el objeto al equipar, quitar con
  tijeras o soltarlo al morir el lobo.

### Cambiado
- `mod_version` pasa a **1.10.0**. El texto de ayuda de la armadura menciona que se puede encantar y decorar.

## 1.9.2 · Marcador sobre los aldeanos con favores y puertas más naturales

### Nuevo
- **Marcador flotante sobre el aldeano que tiene algo para ti** (`village/FavorMarkers`, `client/FavorMarkerRenderer`, paquete nuevo
  `FavorMarkersPacket`, texturas `textures/entity/marker/favor_offer.png` y `favor_ready.png`): un pequeño **«!» dorado** flota sobre la cabeza
  del aldeano que te daría un encargo nuevo si se lo pides, y un **«?» dorado** sobre el que ya puede recibir un encargo tuyo (llevas los objetos,
  cazaste las presas o entregaste el recado). Se dibuja como un cartel que mira siempre a la cámara, **después** del aldeano y en su propia pose:
  no toca el modelo ni las animaciones. Brilla (se ve de noche), sube y baja despacio, crece un poco con la distancia y se ve hasta **32 bloques**.
  Si el aldeano tiene nombre (los predicadores) sube un poco para no tapar el cartel del nombre.
- **Desaparece solo** cuando ya no corresponde: al entregar el encargo, al decir «no», durante el tiempo de espera entre favores, mientras el
  encargo está en curso o caducado, si ya llevas cuatro encargos, si el aldeano duerme, es un niño, es decoración (belén, asaltantes), o es hostil
  y vas en forma de lobo (no te habla).

### Corregido
- **Los Wolfwalkers abrían y cerraban las puertas sin parar** (`entity/NpcDoorGoal`, `entity/NpcStrollGoal`, `entity/WolfwalkerNpc`). Causas: el
  `OpenDoorGoal` de vanilla cerraba la puerta a **1 segundo** de abrirla, hubiera cruzado el NPC o no (con velocidad 0,4 muchas veces no
  llegaba), no sabía nada de otros NPC (uno cerraba la puerta en la cara del siguiente, que la reabría...), y el paseo aleatorio elegía destinos
  al otro lado de las paredes porque abrir una puerta no costaba nada. Ahora:
  - **`NpcDoorGoal`** sustituye al de vanilla: abre solo si su camino pasa de verdad por esa puerta (uno de los dos siguientes pasos) y ya está
    junto a ella, sin esperar a chocar; no toca una puerta ya abierta; se queda con la puerta **hasta haber salido por el otro lado** (no por tiempo);
    si se la cierran en la cara la reabre (máx. 2 veces); y **la cierra tras de sí** solo si la abrió él, nadie está en el umbral y ningún
    vecino va a cruzarla enseguida (espera hasta 5 s y luego le toca al otro). Una puerta que dejó abierta un jugador sigue abierta; en combate no
    recoge; si desiste de una puerta espera 3 s antes de reintentarlo. No usa banderas de movimiento: no compite con ninguna otra IA.
  - **`NpcStrollGoal`** sustituye al paseo aleatorio: un paseo que cruzaría una puerta ya no sale por azar cada vez, sino que el NPC **decide** entrar
    o salir de vez en cuando (tras cada salida/entrada no elige otra hasta pasados 1 a 4 minutos, distinto para cada uno); entre medias se queda de su lado.
    Los desplazamientos que piden otras IA (volver a su zona, huir, combatir, comerciar) no pasan por aquí y nunca se frenan.
  - **Navegación:** cruzar una puerta cerrada cuesta un poco en el cálculo de rutas (`DOOR_PATH_COST` = 1,5), así que prefieren un camino abierto si lo hay,
    pero siguen usando las puertas cuando hacen falta. Rutinas, hogar (28 bloques), formas y combate no cambian.

### Cambiado
- **La tirada de «¿Puedo ayudarte?» ya no se hace al pulsar el botón** (`VillagerFavors.offerRoll`): se calcula a partir del aldeano, tú, una ventana
  de 5 minutos y su última espera. Las probabilidades son las mismas (10 % hostil … 92 % devoto, con reputación y confianza), pero así el marcador y el botón
  siempre coinciden: un aldeano con «!» de verdad tiene un favor, y uno sin él te dirá que no. Tras un «no» o un favor hecho la semilla cambia.
- Escaneo nuevo: cada **2 segundos** y por jugador, una consulta pequeña de aldeanos a 40 bloques; solo se envía un paquete si la lista cambió.
- Protocolo de red subido a **9** (un paquete nuevo): cliente y servidor deben tener la misma versión.
- `mod_version` pasa a **1.9.2**.

### Limitaciones conocidas
- Sin acceso a los repositorios de Forge no se pudo compilar ni probar en el juego: la sintaxis está comprobada con `javac`, pero hay que
  compilar con `gradlew build` y probar en un mundo con aldeas. Si el cartel saliera espejado o muy oscuro, el ajuste está en `FavorMarkerRenderer.draw`.
- El marcador solo aparece en aldeanos (`Villager`); los NPC lobo no piden favores. Tamaño y distancia: `SIZE` y `MAX_DISTANCE` en `FavorMarkerRenderer`.
- Puertas: solo las de madera (las de hierro necesitan redstone). Ajustes en `NpcDoorGoal` (esperas) y `NpcStrollGoal` (`MIN_GAP`/`MAX_GAP`). Si `BlockPathTypes.WALKABLE_DOOR` diera error al compilar, basta con quitar esa línea del constructor.

## 1.9.1 · Conversaciones estables, barra de reputación y asaltos por mala fama

### Corregido
- **El aldeano se quedaba andando durante la charla** (`village/VillagerHold`): al abrir la conversación el aldeano seguía su rutina (cama,
  puesto de trabajo, campana) y se alejaba hasta que la pantalla se cerraba sola. Ahora, mientras la pantalla está abierta, **se queda
  quieto y te mira**: se le cancelan el camino y el movimiento cada tick, sin tocar su cerebro, así que al terminar retoma lo que hacía. Se
  libera al instante al cerrar la pantalla (paquete nuevo `VillagerTalkClosePacket`), al pasar a comerciar, si le hacen daño, se duerme,
  tú te alejas más de 10 bloques, mueres o te desconectas. Un seguro de 45 s sin señales de la pantalla evita que quede congelado por un
  paquete perdido (la pantalla avisa cada 10 s mientras sigue abierta).

### Nuevo
- **Lista de encargos con tecla y «Retirarse»** (`client/QuestLogScreen`, `client/ClientKeys.QUESTS`, `village/VillagerFavors`, paquetes nuevos
  `QuestListRequestPacket`, `QuestListPacket` y `QuestAbandonPacket`): una tecla nueva, **ñ por defecto** (reasignable en Controles →
  «Ver mis encargos»), abre desde cualquier lugar la lista de lo que has aceptado y aún no entregaste (traer objetos con lo que llevas,
  cazar con el progreso, mensajes con su destino), quién lo pidió, cerca de qué coordenadas y cuánto tiempo queda. Cada encargo tiene un
  botón **Retirarse** (pide confirmación con un segundo clic: «¿Seguro?»). Abandonar cuesta -2 de reputación en esa aldea (igual que
  dejarlo expirar) y el aldeano tarda en volver a pedirte algo. La misma tecla cierra la pantalla. El protocolo de red pasa a la versión 8.

### Cambiado
- Protocolo de red subido a **7** (dos paquetes nuevos): cliente y servidor deben tener la misma versión.
- `mod_version` pasa a **1.9.1**.

### Limitaciones conocidas
- Sin acceso a los repositorios de Forge no se pudo compilar ni probar en el juego: la sintaxis está comprobada con `javac`, pero hay que
  compilar con `gradlew build` y probar en un mundo nuevo.
- La barra solo aparece en aldeas de estructura (las mismas que reconoce `VillageKeeper`), no en aldeanos sueltos fuera de una aldea.
- Los umbrales están en `VillageStanding.HATED_AT` / `ADORED_AT` (±90) y en `WolfwalkerRaid.ANGRY_STANDING`, por si quieres ajustarlos.

## 1.9.0 · Niños que responden, favores a los aldeanos y reputación

### Nuevo
- **Diálogos infantiles** (`village/KidTalk`): antes un niño contestaba una de 4 frases fijas pregunte lo que se preguntara. Ahora
  cada pregunta tiene su respuesta, según la **edad** (la primera mitad de la infancia es «pequeño»: palabras sueltas y repeticiones;
  la segunda es «niño»: frases completas) y la **personalidad**, fija por niño y sacada de su UUID: curioso, tímido, juguetón o
  valiente. «¿Qué tal el día?» responde por hora del día, «el tiempo» por el clima real del lugar, «novedades» con noticias de
  niño (un escarabajo, una oveja suelta, el gólem, la aldea vacía), «trabajo» con lo que hace un niño (ayudar, jugar, crecer),
  «caminantes lobo» según la opinión de su casa (5 grados) y «¿Puedo ayudarte?» enviando al jugador con un mayor. Unas 96 frases
  por idioma (antes 4).
- **Favores a los aldeanos** (`village/VillagerFavors`): botón nuevo «¿Puedo ayudarte?» en la pantalla de conversación (pasa a
  «Sobre tu encargo» mientras llevas uno de ese aldeano). Tres tipos de encargo, con 2 días de plazo y hasta 4 a la vez:
  **traer objetos** de su oficio (13 oficios con su propia lista), **cazar** zombis, esqueletos, arañas o creepers cerca de la aldea
  (se cuenta mientras lo haces, con aviso en la barra de acción) y **llevar un recado** a un vecino (se entrega al hablar con él,
  con Shift + clic, y hay que volver). Todos se entregan al aldeano que los dio.
- **Disposición dinámica:** la probabilidad de que un aldeano te pida algo depende de SU opinión de los caminantes lobo (hostil 10 %,
  receloso 35 %, dudoso 60 %, amistoso 80 %, devoto 92 %), de tu reputación en su aldea (hasta ±30 %) y de la confianza que ya ganaste
  con él. Un «no» o un encargo reciente lo hacen esperar (7 min un hostil, 1,5 min un devoto). Un jugador-lobo tiene la mitad de
  probabilidades con los hostiles y los recelosos.
- **Aldeanos hostiles:** nunca superan el 40 % de probabilidad, esperan más entre favores, no dan esmeraldas, necesitan 10 puntos de
  confianza (frente a 7, 5 y 6) para dar un paso y **olvidan** 1 punto por día (los recelosos, 1 cada 2). Además pasar de hostil a
  receloso exige reputación ≥ 10. Los predicadores nunca cambian de opinión.
- **Confianza individual y opinión** (`WwTrust` en el aldeano): cada favor suma confianza (más rápido con buena reputación, más lento con
  mala); al llegar al tope la opinión sube un paso y el aldeano lo dice. También da un descuento de comercio (rumor, como en vanilla).
- **Reputación en la aldea** (`village/VillageStanding`, datos guardados `wolfwalkers_standing`): de -100 a 100 por jugador y aldea
  (misma clave que `VillageKeeper`; sin aldea, celdas de 64 bloques). Se muestra en la conversación como Rechazado / Mal visto /
  Forastero / Conocido / Apreciado / Querido. **Sube** con favores (+4 por punto de esfuerzo), con recados entregados y con charlas
  (hasta 20). **Baja** al golpear a un aldeano (-3, una vez cada 5 s), matarlo (-15), matar al gólem de la aldea (-10, salvo defensa
  propia) o dejar caducar un encargo (-2). Se enfría sola: lo bueno pierde 1 punto cada 2 días, lo malo se perdona a 1 por día.
- **Influencia en el pueblo:** con reputación «Apreciado» o más, hasta 2 vecinos por favor (30 %, 50 % si eres «Querido») mejoran un paso
  su opinión de los lobos (sólo hasta amistoso, nunca los hostiles). Si un jugador-lobo ataca aldeanos, los testigos pueden empeorar
  su opinión de los caminantes lobo. Un «Rechazado» no recibe encargos de hostiles, recelosos ni dudosos.
- **Libro de la Luna: 30 páginas.** 7 nuevas (hablar con aldeanos, opiniones, niños, favores, reputación, confianza y asaltos) con
  ilustraciones nuevas (`generate_book_village.py`). El texto de la página derecha admite 16 líneas (antes 14, y cortaba páginas largas).
- Textos nuevos en los 8 idiomas: `lang_villagefavors.py` (mezcla claves, se puede repetir sin riesgo; quita las 4 frases `baby` obsoletas).

### Cambiado
- La pantalla de conversación es más alta (250 px): caja de diálogo de 5 líneas, línea de reputación y botón ancho de favor.
- Los niños ya no hacen el sonido de «no» de un aldeano hostil.
- `VillagerTalk` comparte con `KidTalk` el periodo del día, el clima y las noticias especiales (sin duplicar lógica).
- Protocolo de red subido a **6** (`OpenVillagerTalkPacket` y `VillagerReplyPacket` llevan reputación y estado del encargo).
- `mod_version` pasa a **1.9.0**. (Las etiquetas 1.9.x de antes eran etapas internas; esta es la primera versión pública con ese número.)

### Limitaciones conocidas
- Sin acceso a los repositorios de Forge no se pudo compilar ni probar en el juego: está revisado por sintaxis y por coherencia de
  claves de idioma (184 textos nuevos en 8 idiomas). Compila con `gradlew build` y prueba en un mundo nuevo.
- Los encargos viven en el jugador (NBT persistente) y se copian al morir; el enfriamiento y la confianza, en el aldeano.

## 1.8.0 · Vida de aldea: conversaciones, Predicador de Ambos Caminos, asaltos y aldeas salvajes más escasas

### Nuevo
- **Conversar con los aldeanos** (`village/VillagerTalk`, `client/VillagerTalkScreen`): **Shift + clic derecho** a un aldeano de
  aldea vanilla abre una pantalla con seis preguntas: «¿Qué tal el día?», «¿Alguna novedad?», «¿Cómo va el trabajo?»,
  «¿Qué tal el tiempo?», «¿Y los caminantes lobo?» y «Comerciar». Lo que responde depende de la hora, el clima, su oficio
  (15 oficios con 2 frases cada uno), si es niño, quién vive cerca (gólem, pocos vecinos) y su opinión de los caminantes lobo.
  El clic derecho normal sigue comerciando como en vanilla. Una charla amable sube un poco su aprecio (rebaja pequeña de
  precios, como mucho cada 2 minutos por aldeano). Los hostiles siguen rechazando a los jugadores-lobo.
- **Predicador de Ambos Caminos** (`Preacher.DUAL`): tercer predicador de cada aldea vanilla (aparece si quedan 3 vecinos sin
  nombre). Defiende un bando y luego el otro, o habla con palabras propias (6 frases). Oír las dos voces genera duda: acerca a
  un vecino un paso hacia el centro.
- **Barra de opinión de la aldea** (`village/VillageMood`): cerca de cualquier predicador aparece arriba una barra con el
  porcentaje de la aldea que **«no son malos»** frente al que **«sigue al odio»** (hostil 0 %, receloso 25 %, dudoso 50 %,
  amistoso 75 %, devoto 100 % de un voto; los predicadores no cuentan). La misma barra sale en la pantalla de conversación.
- **Asaltos a los caminantes lobo** (`village/WolfwalkerRaid`) = primera misión secundaria. Cada 30 s, a quien esté junto a 3 o más
  caminantes lobo, con enfriamiento de 30 min y 10 % de probabilidad (30 % la primera vez), llega un grupo de 3-7 **aldeanos
  furiosos**. Los caminantes lobo se transforman y pelean, y barra roja + título avisan al jugador. Si caen todos los atacantes y
  sobrevive algún caminante lobo hay recompensa; si caen todos los caminantes o pasan 5 minutos, los atacantes se van.
  Recompensas (cada una se tira por separado, suman más de 100 %): libro encantado 10 %, 4-12 esmeraldas 50 %, lobo compañero
  domesticado 20 %, 30 % diamantes y/o un objeto valioso del comercio de los supervivientes (o del mod). Nunca se termina con
  las manos vacías (esmeraldas de consuelo). Comando para operadores: `/wolfraid start|cancel`.
- Textos nuevos en los 8 idiomas: `lang_villagelife.py` (mezcla claves, se puede repetir sin riesgo).

### Cambiado
- **Aldeas salvajes más escasas:** `spacing 40 / separation 14 / frequency 0.85` (antes 14 / 6), unas 8 veces menos. Solo afecta
  a chunks nuevos. Para ajustarlo edita `data/wolfwalkers/worldgen/structure_set/wild_village.json`.
- Protocolo de red subido a **5** (3 paquetes nuevos).

### Limpieza y rendimiento
- Un solo oyente de `LivingTickEvent` para aldeanos y gólems (el evento se publica para TODA entidad viva en cada tick; antes
  había dos).
- `VillageKeeper` guarda en caché qué estructuras son aldeas (antes consultaba el registro por cada estructura de cada chunk
  cada 20 s).
- Eliminados 11 imports sin uso.
- Los asaltos, la barra y las conversaciones no hacen nada mientras no haya un asalto, un predicador cerca o una pantalla abierta.

## 1.7.0 · Manadas, Tótem de la Sabiduría, armaduras, guardia y aldeas vivas

### Acabados de armadura y diálogos legibles
- **Las armaduras de lobo aceptan plantillas de armadura.** Las seis están en el tag `minecraft:trimmable_armor`, así que las
  recetas de herrería de vanilla (las 16 plantillas × los 10 materiales) funcionan sin recetas nuevas. El acabado se guarda en
  el ítem (etiqueta `Trim`, como en vanilla), sobrevive a la mejora de diamante a netherita, sale en el tooltip y se dibuja sobre el
  lobo (`WolfArmorLayer` + `WolfTrims`) y sobre el icono (predicado `wolfwalkers:trimmed`). Los 16 dibujos son máscaras blancas en
  el UV del lobo (`textures/entity/wolf_armor/trims/`) teñidas con el color del material; como en vanilla, un acabado del mismo
  material que la armadura se dibuja más oscuro. Se generan con `generate_wolf_armor.py`.
- **Armadura de oro sin amatista y de netherita sin oro**, para que los acabados se lean sobre una base neutra. La receta de
  oro ya no lleva amatista (7 lingotes de oro). Se renombró en los 8 idiomas.
- **Diálogos de aldeanos siempre legibles.** Todo texto que el servidor manda al chat (opiniones, predicadores, rechazos, lobos,
  manada, tótem) pasa por `util/Lang.tr`, que añade el texto en inglés como alternativa (`translatableWithFallback`). Si el cliente
  no tiene los idiomas del mod (mod solo en el servidor, paquete de recursos que los pisa) ya no ve claves como
  `opinion.wolfwalkers.line.3.2`: ve la frase en inglés; con los idiomas cargados sigue viendo su idioma.

### Corregido en la revisión final de la 1.7.0
- **Los aldeanos hostiles avisan a los golems de los aldeanos caminantes lobo.** Un aldeano hostil (o el Predicador del Odio)
  que ve a un caminante lobo NPC **ya transformado en lobo** (de noche o amenazado) manda a hasta 2 golems de hierro tras él y
  grita la alarma a los jugadores cercanos. De día, en forma humana, nadie lo reconoce. El Predicador de la Compasión lo calma
  (reintento a los 10 s). El golem lo suelta si el NPC vuelve a ser persona, muere o se aleja más de 30 bloques
  (`VillagerOpinions.accuseNpc` / `onGolemTick`).
- **Aldeas subterráneas más ricas** (`generate_cave_village.py`, hay que regenerar las plantillas con `python3 generate_cave_village.py`):
  - **Salón del canal** (`canal_hall`): canal de agua de 2 bloques de profundidad con tres puentes, nenúfares, bancos y dos
    vecinos; entrada por el norte y tres salidas que llevan a más habitaciones (casas, jardín, cubil).
  - **Sala del pesebre** (`nativity_room`): habitación propia, con el establo, María, José, el Niño, la vaca y el burro
    (decorado, como en la aldea salvaje) y bancos para las visitas.
  - La plaza viva ahora tiene el salón al norte, la sala del pesebre al oeste, cuatro casas y dos vecinos junto al estrado.
    La estructura crece a 4 niveles de profundidad y 64 bloques de radio.
  - **Ruinas subterráneas** (`cave_ruin`, estructura nueva y más rara): plaza oscura, casas y salón vacíos con telarañas y el
    tótem sin dueño, para que el jugador la reclame como guarida. `VillageKeeper` las ignora a propósito (no las repuebla).
- **Postura forzada del jugador-lobo (cámara pegada al suelo en pasillos bajos).** Vanilla elige de pie / agachado / gateo
  probando si caben las cajas HUMANAS (1,8 / 1,5 / 0,6) y esa prueba no pasa por `EntityEvent.Size`: en un pasillo de menos de
  1,8 bloques el lobo (0,85) quedaba agachado (lento, cámara baja) y en uno de menos de 1,5 gateando (cámara a 0,4), aunque
  cabe de sobra. `WolfFormEvents.onPlayerPose` corrige, al final del tick y en cliente y servidor, toda postura forzada cuando
  la caja del lobo cabe. No toca nadar, planear ni dormir.
- **Los aldeanos recelosos u hostiles ahora sí se alejan de los caminantes lobo.** Los aldeanos piensan con un Brain que
  pisaba el camino del `AvoidEntityGoal`, así que seguían acercándose. `VillagerOpinions.onVillagerTick` (una vez por segundo
  por aldeano) le da al Brain un destino propio lejos del caminante lobo más cercano, sea un jugador en forma de lobo o un
  aldeano caminante lobo en forma de lobo.
- **Cámara y hitbox del jugador-lobo.** En 1.20.1 un efecto solo aplica sus atributos en el servidor, así que el servidor
  medía al jugador como lobo pero el cliente conservaba el tamaño anterior hasta que cambiaba la postura: la cámara se quedaba
  a altura humana en forma de lobo (o a altura de lobo al volver a ser humano) y el cliente chocaba con una caja distinta de
  la del servidor. Ahora el cliente vuelve a medir a cada jugador en el instante en que aparece o desaparece la forma de
  lobo (`WolfFormClient.onClientTick`), también tras cambiar de dimensión.
- **Hitbox = lobo dibujado.** Antes era 0,6 × 0,7 y el modelo mide 0,85, así que la cabeza del lobo quedaba fuera de la caja
  (golpes y flechas la atravesaban). Ahora es 0,6 × 0,85 como un lobo vanilla, con la cámara a 0,68 (0,55 agachado). Los
  caminantes lobo (NPC) usan la misma caja.
- **Los golems de hierro sí golpean.** Mientras hubiera un Predicador de la Compasión en la aldea, el código soltaba cada dos
  segundos a *cualquier* golem que persiguiera a un jugador-lobo: el golem llegaba hasta ti y nunca atacaba. Ahora solo se
  retira a los golems que envió el propio mod (llevan una marca), la Sopa de la Paz los calma siempre, el predicador solo los
  calma si aún están a más de 8 bloques, y un golem al que golpeaste (o que ya te perseguía por su cuenta) nunca se toca.
- **María, José y el Niño del pesebre son decorado.** Eran aldeanos vanilla con nombre y hablaban («<María (Receloso)> …»),
  opinaban, se negaban a comerciar y contaban como habitantes de la aldea (impedían que se repoblara). Ahora
  `VillagerOpinions.isDecoration` los reconoce (sin IA, o con nombre `nativity.wolfwalkers.*`) y quedan mudos e ignorados por
  opiniones, predicadores, acusaciones, saludos y el contador de la aldea.
- **Diálogos de los aldeanos vanilla más coherentes:** solo comentan los que están despiertos, no comercian en ese momento y
  **ven** al jugador (antes hablaban a través de paredes o dormidos).
- **Armaduras de lobo:** se revisó el mapeo UV de las seis texturas sobre el modelo del lobo (render 3D de comprobación) y
  cada placa cae en su cara; la armadura se dibuja sobre cualquier lobo, el Lobo Espíritu, el Lobo Salvaje y el guardia.

### Parte «2.0.0 · Armaduras, guardia, aldeas vivas y Tótem como hogar»
#### Armaduras para lobos (`item/WolfArmor*`, `client/WolfArmorLayer`)
- 6 armaduras: **cuero** (se tiñe con tintes, como la de cuero normal), **cobre**, **hierro**, **oro**, **diamante** y **netherita** (mejora de la de diamante en la mesa de herrería con plantilla de netherita + lingote). Armadura 3/4/6/5/9/11, con dureza (oro 1, diamante 2, netherita 3 + resistencia al empuje). Recetas en `data/wolfwalkers/recipes/*_wolf_armor.json`.
- **Se pone** con clic derecho a tu lobo domesticado y **se quita con tijeras**. Vive en la ranura de pecho del lobo, así que se guarda, se sincroniza y se suelta al morir (siempre, sin daño) por el código normal del juego. Se desgasta con los golpes y se repara en el yunque con su material.
- Se dibuja sobre cualquier lobo (vanilla, Lobo, Lobo Espíritu y lobos de aldeanos). `generate_wolf_armor.py` dibuja texturas e iconos.
#### Guardia Caminante Lobo (`WolfwalkerRole.GUARD`)
- Nuevo oficio: **doble de vida (40, 60 de lobo), doble de daño (8), armadura 4 + dureza 2 + resistencia al empuje 50 %** y una armadura de lobo puesta (hierro, oro o diamante) que se ve cuando se transforma. Lucha en las dos formas. Vende armaduras de lobo, flechas y compra hierro. Huevo propio en la pestaña creativa. Skin nueva (`generate_villager_skins.py guard`).
#### IA de los caminantes lobo
- Amenazados (un monstruo a 10 bloques, o heridos por quien sea) **se transforman en lobo aunque sea de día** y vuelven a ser personas unos segundos después. Herir a uno hace que **toda la aldea** responda. Los lobos ya no huyen al ser heridos (antes el pánico ganaba al ataque). Evitan acercarse a los creepers. El **Chamán cura** a heridos cercanos (aldeanos, lobos domesticados, jugadores-lobo). Los productos se reponen en el primer amanecer tras una noche, no tras cada pelea.
#### Aldeas vivas (`village/VillageKeeper`)
- Aldeas vanilla y de caminantes lobo (salvajes y de cueva): si pasan **3 minutos sin ningún aldeano** mientras alguien las tiene cargadas, llegan nuevos (3 / 4). Las de caminantes lobo siempre tienen **un guardia**: llega uno tras 2 minutos sin él. No repuebla aldeas zombi.
#### Opiniones de los aldeanos vanilla (`village/VillagerOpinions`)
- Cada aldeano vanilla piensa distinto de los caminantes lobo (de hostil a devoto, guardado en él): los hostiles se niegan a comerciar con jugadores-lobo y avisan a los golems, los recelosos huyen y cobran más, los amistosos dan descuento. Cada aldea tiene un **Predicador del Odio** y un **Predicador de la Compasión** que hablan a quien pasa y van inclinando las opiniones del vecindario; la Compasión calma a los golems.
#### Tótem de la Sabiduría (`totem/`, `client/TotemScreen`)
- **Hogar = el Tótem**, en 3D. Un lobo vinculado ya no toma como hogar el sitio donde le ordenas Deambular (tu casa): su hogar es la posición exacta del Tótem, en cuevas o a otra altura. Si el Tótem se rompe, el lobo queda libre. Un lobo sin Tótem no puede recibir «Volver a casa».
- **Regreso** (`HomeWanderGoal`): cerca (16 bloques) camina a un hueco libre junto al Tótem (busca también ±2 bloques en vertical); lejos avanza por tramos de ~14 bloques hacia el Tótem (el buscador de rutas solo ve ~16); si no avanza en 4 tramos y el Tótem está cargado, **aparece a su lado**.
- **Localizador:** el Tótem recuerda la última posición de cada lobo y la muestra en vivo (distancia 3D, rumbo, arriba/abajo respecto a ti). «Buscar» lo hace **brillar 15 s a través de las paredes**; «A casa» lo manda de vuelta; hay botones para toda la manada.
- **Interfaz** rediseñada: tarjetas por lobo (estado En casa / Volviendo / Fuera / Sin ver hace X, 5 barras, ubicación y botones), paginación con rueda del ratón y tooltip con coordenadas.
#### Limpieza
- Eliminados `generate_totem_art.py` y `tools/generate_mother_wolf_statue.py` (obsoletos: regeneraban la estatua vieja y pisaban el cubo) y dos páginas del libro sin uso (`page_11.png`, `page_14.png`).

### Parte «1.9.4»
- El Tótem de la Manada pasa a llamarse **El Tótem de la Sabiduría** (en inglés, *The Totem of Wisdom*) en el bloque, mensajes, vara, menú y libro de la luna.

### Parte «1.9.3 · El tótem ahora es un cubo»
- El Tótem de la Manada deja de ser una estatua y pasa a ser un **cubo de madera con esquinas de piedra**: cara frontal y trasera con la Madre Loba abrazando al cachorro, laterales con la luna y el lobo aullando, y arriba la cuadrícula 3x3 de gemas y lingotes. Texturas de 64x64 (arte actualizado: Madre Loba con túnica azul y verde) (`pack_totem_top/mother/moon/bottom.png`).
- Colisión de bloque completo y sin `noOcclusion`; ya no se ven huecos entre bloques.
- Se eliminan las texturas de la estatua (`pack_totem_face/hair/wolf/pup/snout/base/plinth`). `generate_totem_art.py` y `tools/generate_mother_wolf_statue.py` quedan obsoletos: no los ejecutes o regenerarán la estatua vieja.

### Parte «1.9.2 · Los lobos beben de verdad»
#### Corregido
- **Los lobos no encontraban agua bajo techo (cuevas, aldeas subterráneas).** La búsqueda por anillos solo veía agua de superficie y el respaldo eran 20 puntos al azar. Ahora `WaterFinder` recorre todo el volumen alrededor del lobo (±5 bloques de altura) y elige el agua más cercana con orilla libre.
- **Los lobos que te siguen casi nunca bebían** (solo con sed < 15, o con agua a 4 bloques). Ahora beben con sed < 45 si estás a menos de 20 bloques (radio 10) y de pasada con sed < 65 si el agua está a 6 bloques.
- Llegada a la orilla más tolerante (2,5 bloques) y hasta 3 reintentos de ruta si el camino termina corto.
- La barra de sed del tótem se actualiza al terminar de beber.
#### Nuevo
- **Dar agua a mano:** clic derecho a tu lobo con un cubo de agua (+70 sed) o una botella de agua (+40 sed, devuelve la botella vacía).

### Parte «1.9.1 · Madre Loba nueva y vara que reconoce el agua»
#### Corregido
- **La vara no reconocía el agua.** `WaterFinder.validate` exigía una orilla *a la misma altura* que el bloque de agua, algo que casi nunca ocurre en un lago o estanque normal (el suelo de la orilla está en la misma capa que el agua, así que el lobo se para un bloque más arriba). Ahora acepta la orilla al nivel del agua o un bloque encima, comprueba el espacio de cabeza y reconoce los nenúfares. También se buscaba desde 2 bloques de distancia, de modo que el agua pegada al jugador nunca se veía.
- **La vara usa el agua a la que apuntas**: el rayo del jugador incluye fluidos, así que un clic sobre una fuente de agua (incluso un solo bloque) la elige directamente (`WaterFinder.spotAt`). Si no apuntas al agua, busca la más cercana con más muestras para cuevas.
- Los lobos también se benefician: encuentran sitios de beber que antes descartaban.
#### Cambiado
- **Madre Loba rehecha** (`pack_totem.json`): niña arrodillada que abraza a un cachorro de lobo con hocico y nariz, pelo con mechones y cortina larga, pedestal con paneles. Las caras ahora llevan `uv` completo (antes se recortaban y no se veían los ojos). Texturas nuevas: `pack_totem_plinth`, `pack_totem_pup`, `pack_totem_snout`. Se regenera con `tools/generate_mother_wolf_statue.py`.
- Texto de ayuda de la vara: «Clic derecho (al aire o apuntando al agua)».

### Parte «1.9.0 · Cuidados, cría y aldeas subterráneas»
#### Nuevo
- **Cama de paja** (`straw_bed`, 6 de trigo): los lobos cansados la buscan, se acuestan y recuperan energía y algo de vida. (`UseBedGoal`)
- **Criar / No criar** en el menú del lobo cuando tiene corazones.
- **Aldeas subterráneas de adobe** (`generate_cave_village.py`): plaza con la Madre Loba, estanques, pilares, casas, jardín y cobijo de lobos. Solo ladrillos de adobe y adobe compactado.
- **Vara de la Manada guía** al agua y a la comida más cercanas (clic derecho al aire) y envía allí a los lobos con sed o hambre. (`StaffGuide`, `WolfGuide`, `GuidedGoal`)
- Libro de la Luna: páginas de cama de paja, criar y aldeas subterráneas (23 páginas).
#### Cambiado
- La guía de agua **ya no es de la Madre Loba**: pasó a la vara.
- `WolfMenuDataPacket` con el campo `inLove`; menú del lobo más alto.

### Parte «1.8.0 · Madre Loba, vara y diálogos»
#### Nuevo
- **Madre Loba** (antes "Tótem de la Manada"): estatua con 5 niveles según los lobos vivos de la manada (hasta 20), poderes automáticos y poderes que se reclaman, llamada de lobos caídos, pestaña *Lobos* con las necesidades de los vinculados.
- **Vara de la Manada** (hierro, 2 lingotes de cobre y 2 palos): vincula lobos a la Madre Loba como hogar.
- **Hablar** con el lobo desde su menú: dice qué necesita según su personalidad (6 voces, 96 líneas nuevas).
- **Saludos:** los lobos vinculados saludan al dueño cuando vuelve a casa; los aldeanos saludan a quien llega en forma humana.
- **Libro de la Luna** como libro abierto, con ilustraciones y recetas dibujadas como cuadrícula de crafteo con los objetos reales.
- Agua: detección por anillos, memoria del último sitio, beber de pasada y animación de beber.
#### Cambiado
- Protocolo de red subido a "4".

### Parte «1.7.0 · Manadas, necesidades y órdenes»
#### Nuevo
- **Manadas** de lobos (vanilla, Wild Wolf, Spirit Wolf), guardadas con el mundo: sentarse, descansar, deambular, aullar y responder, proteger a los compañeros. Las 30 personalidades dan 5 rasgos de comportamiento. (`pack/`)
- **Necesidades:** hambre, sed, energía y compañía; salud real; alerta «¡Un miembro de tu manada necesita ayuda!».
- **Órdenes** para lobos domesticados: seguir, sentarse, proteger, deambular y volver a casa.
- **Menú del lobo** (clic derecho con la mano vacía) y comandos `/wolforder`, `/wolfstatus`, `/wolfpack`.
- Dar carne a un lobo con hambre también sacia su hambre.
#### Cambiado
- Shift + clic derecho conserva el comportamiento vanilla (sentar / levantar).
- Protocolo de red subido a "3".

## 1.6.0 · Base del mod
Versión anterior al ecosistema de lobos: transformación humano/lobo, aldeanos con personalidades y diálogos, Aldea Salvaje, ungüento, sopa de paz, Pan de Pascua y galletas, Libro de la Luna con texto.

---
### Cómo mantenerlo
- Cada entrega nueva añade una sección arriba; al publicar, pon la fecha y sube `mod_version`.
- Las texturas, textos y estructuras se regeneran con los scripts de la raíz: `generate_totem_art.py`, `generate_pack_dialogues.py`, `generate_cave_village.py` (y los anteriores). Al reorganizar carpetas habrá que actualizar sus rutas.

- Chat messages are now hidden while the player is sleeping (client only, in SleepCamera).
