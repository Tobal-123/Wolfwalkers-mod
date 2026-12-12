# Changelog — Wolfwalkers Mod

Autor: **Tobal Studio**. Formato: una sección por versión; dentro, lo nuevo, lo cambiado y lo corregido.
Las versiones 1.7.0, 1.8.0 y 1.9.0 son la propuesta de agrupar lo desarrollado hasta ahora; `mod_version` en
`gradle.properties` sigue en 1.6.0 hasta que decidas publicar y compilar.

## Sin publicar — 1.9.4
- El Tótem de la Manada pasa a llamarse **El Tótem de la Sabiduría** (en inglés, *The Totem of Wisdom*) en el bloque, mensajes, vara, menú y libro de la luna.

## Sin publicar — 1.9.3 · El tótem ahora es un cubo
- El Tótem de la Manada deja de ser una estatua y pasa a ser un **cubo de madera con esquinas de piedra**: cara frontal y trasera con la Madre Loba abrazando al cachorro, laterales con la luna y el lobo aullando, y arriba la cuadrícula 3x3 de gemas y lingotes. Texturas de 64x64 (arte actualizado: Madre Loba con túnica azul y verde) (`pack_totem_top/mother/moon/bottom.png`).
- Colisión de bloque completo y sin `noOcclusion`; ya no se ven huecos entre bloques.
- Se eliminan las texturas de la estatua (`pack_totem_face/hair/wolf/pup/snout/base/plinth`). `generate_totem_art.py` y `tools/generate_mother_wolf_statue.py` quedan obsoletos: no los ejecutes o regenerarán la estatua vieja.

## Sin publicar — 1.9.2 · Los lobos beben de verdad
### Corregido
- **Los lobos no encontraban agua bajo techo (cuevas, aldeas subterráneas).** La búsqueda por anillos solo veía agua de superficie y el respaldo eran 20 puntos al azar. Ahora `WaterFinder` recorre todo el volumen alrededor del lobo (±5 bloques de altura) y elige el agua más cercana con orilla libre.
- **Los lobos que te siguen casi nunca bebían** (solo con sed < 15, o con agua a 4 bloques). Ahora beben con sed < 45 si estás a menos de 20 bloques (radio 10) y de pasada con sed < 65 si el agua está a 6 bloques.
- Llegada a la orilla más tolerante (2,5 bloques) y hasta 3 reintentos de ruta si el camino termina corto.
- La barra de sed del tótem se actualiza al terminar de beber.
### Nuevo
- **Dar agua a mano:** clic derecho a tu lobo con un cubo de agua (+70 sed) o una botella de agua (+40 sed, devuelve la botella vacía).

## Sin publicar — 1.9.1 · Madre Loba nueva y vara que reconoce el agua
### Corregido
- **La vara no reconocía el agua.** `WaterFinder.validate` exigía una orilla *a la misma altura* que el bloque de agua, algo que casi nunca ocurre en un lago o estanque normal (el suelo de la orilla está en la misma capa que el agua, así que el lobo se para un bloque más arriba). Ahora acepta la orilla al nivel del agua o un bloque encima, comprueba el espacio de cabeza y reconoce los nenúfares. También se buscaba desde 2 bloques de distancia, de modo que el agua pegada al jugador nunca se veía.
- **La vara usa el agua a la que apuntas**: el rayo del jugador incluye fluidos, así que un clic sobre una fuente de agua (incluso un solo bloque) la elige directamente (`WaterFinder.spotAt`). Si no apuntas al agua, busca la más cercana con más muestras para cuevas.
- Los lobos también se benefician: encuentran sitios de beber que antes descartaban.
### Cambiado
- **Madre Loba rehecha** (`pack_totem.json`): niña arrodillada que abraza a un cachorro de lobo con hocico y nariz, pelo con mechones y cortina larga, pedestal con paneles. Las caras ahora llevan `uv` completo (antes se recortaban y no se veían los ojos). Texturas nuevas: `pack_totem_plinth`, `pack_totem_pup`, `pack_totem_snout`. Se regenera con `tools/generate_mother_wolf_statue.py`.
- Texto de ayuda de la vara: «Clic derecho (al aire o apuntando al agua)».

## Sin publicar — 1.9.0 · Cuidados, cría y aldeas subterráneas
### Nuevo
- **Cama de paja** (`straw_bed`, 6 de trigo): los lobos cansados la buscan, se acuestan y recuperan energía y algo de vida. (`UseBedGoal`)
- **Criar / No criar** en el menú del lobo cuando tiene corazones.
- **Aldeas subterráneas de adobe** (`generate_cave_village.py`): plaza con la Madre Loba, estanques, pilares, casas, jardín y cobijo de lobos. Solo ladrillos de adobe y adobe compactado.
- **Vara de la Manada guía** al agua y a la comida más cercanas (clic derecho al aire) y envía allí a los lobos con sed o hambre. (`StaffGuide`, `WolfGuide`, `GuidedGoal`)
- Libro de la Luna: páginas de cama de paja, criar y aldeas subterráneas (23 páginas).
### Cambiado
- La guía de agua **ya no es de la Madre Loba**: pasó a la vara.
- `WolfMenuDataPacket` con el campo `inLove`; menú del lobo más alto.

## Sin publicar — 1.8.0 · Madre Loba, vara y diálogos
### Nuevo
- **Madre Loba** (antes "Tótem de la Manada"): estatua con 5 niveles según los lobos vivos de la manada (hasta 20), poderes automáticos y poderes que se reclaman, llamada de lobos caídos, pestaña *Lobos* con las necesidades de los vinculados.
- **Vara de la Manada** (hierro, 2 lingotes de cobre y 2 palos): vincula lobos a la Madre Loba como hogar.
- **Hablar** con el lobo desde su menú: dice qué necesita según su personalidad (6 voces, 96 líneas nuevas).
- **Saludos:** los lobos vinculados saludan al dueño cuando vuelve a casa; los aldeanos saludan a quien llega en forma humana.
- **Libro de la Luna** como libro abierto, con ilustraciones y recetas dibujadas como cuadrícula de crafteo con los objetos reales.
- Agua: detección por anillos, memoria del último sitio, beber de pasada y animación de beber.
### Cambiado
- Protocolo de red subido a "4".

## Sin publicar — 1.7.0 · Manadas, necesidades y órdenes
### Nuevo
- **Manadas** de lobos (vanilla, Wild Wolf, Spirit Wolf), guardadas con el mundo: sentarse, descansar, deambular, aullar y responder, proteger a los compañeros. Las 30 personalidades dan 5 rasgos de comportamiento. (`pack/`)
- **Necesidades:** hambre, sed, energía y compañía; salud real; alerta «¡Un miembro de tu manada necesita ayuda!».
- **Órdenes** para lobos domesticados: seguir, sentarse, proteger, deambular y volver a casa.
- **Menú del lobo** (clic derecho con la mano vacía) y comandos `/wolforder`, `/wolfstatus`, `/wolfpack`.
- Dar carne a un lobo con hambre también sacia su hambre.
### Cambiado
- Shift + clic derecho conserva el comportamiento vanilla (sentar / levantar).
- Protocolo de red subido a "3".

## 1.6.0 · Base del mod
Versión anterior al ecosistema de lobos: transformación humano/lobo, aldeanos con personalidades y diálogos, Aldea Salvaje, ungüento, sopa de paz, Pan de Pascua y galletas, Libro de la Luna con texto.

---
### Cómo mantenerlo
- Cada entrega nueva añade una sección arriba; al publicar, cambia «Sin publicar» por la fecha y sube `mod_version`.
- Las texturas, textos y estructuras se regeneran con los scripts de la raíz: `generate_totem_art.py`, `generate_pack_dialogues.py`, `generate_cave_village.py` (y los anteriores). Al reorganizar carpetas habrá que actualizar sus rutas.
