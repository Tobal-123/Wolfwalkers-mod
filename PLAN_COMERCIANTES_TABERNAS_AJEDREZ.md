# Plan de implementación: comerciantes errantes, tabernas y ajedrez de las dos culturas

> Documento histórico de planificación. El estado publicado (1.11.0) está en `CHANGELOG.md` y `ACTUALIZACION_1.11.md`.

Estado: **Las cinco fases escritas** (solo la 1 verificada por ejecución; 2 y 4 sin compilar contra Forge).  El resto está dividido en fases que se pueden compilar y probar por separado.
Nada de lo existente se reemplaza: todo es código y datos nuevos, más enganches mínimos en `ModEntities`, `ModBlocks`,
`ModItems`, `ModNetwork` (los paquetes siguen desde el id 17 y el `PROTOCOL` sube de "11" a "12") y los archivos de idioma.

## Fase 1 — Motor de ajedrez (HECHA)
`src/main/java/com/example/wolfwalkers/chess/`
- `Position`: reglas completas (movimiento de cada pieza, jaque, enroque con sus restricciones, captura al paso, promoción, FEN).
- `ChessGame`: partida con turnos, historial, jaque mate, ahogado, tablas (material insuficiente, 3 repeticiones, 50 movimientos),
  rendición, reiniciar, guardar/restaurar (FEN inicial + jugadas de 16 bits, ideal para NBT y paquetes).
- `ChessAI`: 3 niveles (novato, casual, hábil), con tope de nodos para no frenar el servidor (~30 ms por jugada en el nivel alto).
- `src/test/.../ChessSelfTest.java`: perft en 5 posiciones de referencia (coinciden con los valores oficiales) + 30 pruebas de reglas e IA.
  Se ejecuta sin Forge: compilar la carpeta `chess` y el test, y correr `ChessSelfTest`.

## Fase 2 — Tablero como bloque + interfaz
- `ChessBoardBlock` + `ChessBoardBlockEntity`: se coloca, se recoge conservando la partida (FEN + jugadas en el ítem) y guarda
  modo (jugador vs jugador / vs IA / NPC vs NPC), nivel de IA y quién juega cada color.
- `ChessScreen` (cliente): casillas clicables, resaltado de movimientos legales, última jugada, rey en jaque, selector de promoción,
  botones Reiniciar / Rendirse / Tablas. Cerrar con Esc **no** pierde la partida (vive en el bloque, no en la pantalla).
- Paquetes: abrir tablero, mover, comandos (reiniciar, rendirse, modo), sincronización de estado. El servidor valida todo con `ChessGame`.
- Animación suave: interpolación de la pieza entre casillas en la pantalla y en el bloque.

## Fase 3 — Piezas 3D (12 estatuillas)
- Modelos `.json` de bloque (cubos estilo Minecraft) por pieza y bando, renderizados sobre el tablero con un `BlockEntityRenderer`.
- Blancas Wolfwalkers: chamán, chamana madre, guardianes, jinete-lobo, torre defensiva, lobo. Negras: rey aldeano, gólem, sacerdotes,
  caballero a caballo, torre aldeana, aldeano con espada. Cada una es una pieza distinta; hay que diseñarlas y revisarlas a ojo en el juego.

## Fase 4 — Comerciantes errantes
- Dos entidades nuevas (`WanderingVillagerTrader`, `WanderingWolfwalkerTrader`) con carpa propia, estados VIAJAR / DESCANSAR / COMERCIAR.
- Viaje real por rutas (navegación, sin teletransporte) con límite de 3 días de Minecraft; descanso nocturno en la carpa; puesto temporal al llegar.
- Control de población: un comerciante por aldea a la vez, enfriamiento global y tope por mundo; todo con un único pase por segundo, como `PackBrain`.
- Mercancías propias de cada cultura; el comerciante aldeano de rutas largas puede ofrecer el tablero de ajedrez.

## Fase 5 — Tabernas errantes
- Estructuras `.nbt` (aldeana y Wolfwalker) con `tools/generate_structures.py`, registradas como `structure` + `structure_set` muy poco frecuentes.
- Mesas, bancos, barriles, chimenea/fogata, iluminación. Los asientos usan un bloque-asiento propio para que los NPC y el jugador se sienten.
- NPC de taberna: charlan (rumores sobre aldeas cercanas), descansan, comercian y juegan ajedrez entre ellos usando `ChessAI`.

## Aviso importante de compilación
Como en la 1.10, el entorno de trabajo no tiene Forge ni un JDK con acceso a los repositorios de Minecraft, así que **solo el motor
de ajedrez está verificado por ejecución**. Todo lo que toque Minecraft (fases 2-5) hay que compilarlo con `gradlew build` y probarlo en
`runClient`/`runServer`.
