# Changelog — Wolfwalkers Mod

Autor: **Tobal Studio**. Formato: una sección por versión; dentro, lo nuevo, lo cambiado y lo corregido.
Todo lo desarrollado desde la 1.6.0 (manadas, Madre Loba → Tótem de la Sabiduría, cuidados y aldeas subterráneas,
armaduras, guardia, aldeas vivas y opiniones de los aldeanos) forma **una sola versión: la 1.7.0**. Los números
1.8.0, 1.9.x y 2.0.0 que aparecían antes eran etapas internas de esta misma entrega y ya no son versiones.
`mod_version` en `gradle.properties` está en **1.8.0**.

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

### Libro de la Luna: de 23 a 31 páginas
- **8 páginas nuevas** con lo que faltaba desde la 1.7.0: **El Guardia**, **Armaduras de lobo** (con la receta de la de hierro),
  **Acabados** (plantillas de armadura), **Ruinas subterráneas**, **Conversar** con los aldeanos, **Opiniones**,
  **Predicadores** (y la barra de opinión de la aldea) y **Asaltos**. Cada una tiene su ilustración de 64x64
  (`generate_book_art.py`, mismo estilo nocturno que las anteriores).
- **Textos corregidos o ampliados:** Aldea Salvaje (bosques, taigas y praderas, es rara, 8 oficios), manadas (dar agua con
  cubo o botella), Vara de la Manada (errata «Tocal Tótem»), aldeas subterráneas (salón con canal y sala del pesebre) y hogar
  (el localizador del Tótem: «Buscar» y «A casa»).
- **Cada página nombra su propio texto** (`MoonBookScreen.Page.text`), así una página nueva se puede colocar en medio sin
  renumerar los 8 idiomas. El texto de la página derecha ahora cabe en 16 líneas (antes 14) y es 6 px más ancho.
- Textos en `lang_book.py` (se ejecuta DESPUÉS de `lang_extra.py` y `generate_pack_dialogues.py`, que aún guardan textos viejos
  del libro) y comprobación de que todo cabe con `check_book_text.py`.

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
