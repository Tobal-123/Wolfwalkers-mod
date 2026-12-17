# Actualización 1.10 «Over the Hedge» — informe de la fusión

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
