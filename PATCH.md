# Wolfwalkers 1.9.1 · Parche de hitboxes (jugador + NPC)

Nombres en **Mojang mappings** (los del código fuente). El jar que subiste está en SRG (`m_6210_`…);
la equivalencia está al final.

> **Estado:** no se ha compilado contra Forge/Minecraft (solo recibí el `.jar`). Lo único compilado es
> `WolfForm.java` contra stubs, y `add_lang_key.py` probado sobre los lang del jar. Todo lo demás
> está revisado leyendo el jar descompilado, pero hay que probarlo en juego.

## 0. Qué ya existía (no se toca)

| Pieza | Dónde | Estado |
|---|---|---|
| Hitbox lobo del jugador 0,6×0,85 | `WolfFormEvents.onSize` (`EntityEvent.Size`) | ✔ ya funciona |
| `refreshDimensions` al poner/quitar el efecto | `WolfFormEffect` (add/removeAttributeModifiers) | ✔ ya funciona (servidor) |
| Refresco en cliente al quitarse el efecto | `WolfFormClient.onClientTick` | ✔ necesario: el cliente no ejecuta los hooks de *remove* |
| Pose forzada para pasar por 1 bloque | `WolfFormEvents.onPlayerPose` | ✔ se conserva |
| Hitbox lobo del NPC 0,6×0,85 + sync | `WolfwalkerNpc.getDimensions` + `onSyncedDataUpdated` | ✔ ya funciona |

## 1. Qué faltaba (y qué arregla este parche)

1. **Ninguna comprobación de espacio al volver a humano.**
   - Jugador: pasa a 1,8 dentro de un túnel de 1 bloque → ojos dentro del bloque → daño por asfixia.
   - NPC: vanilla (`Entity#refreshDimensions`) *teletransporta* a los mobs que crecen dentro de bloques
     (`findFreePosition`). Ese es el "teletransporte / atasco" que describes.
2. **Constantes duplicadas** (`WOLF_SIZE` en `WolfFormEvents`, `WOLF_DIMENSIONS` en `WolfwalkerNpc`) → ahora una sola (`WolfForm`).
3. **NPC humano = 1,95** en `ModEntities`; la especificación dice 1,8.
4. Ruta de navegación del NPC calculada antes de transformarse seguía activa tras el cambio.

## 2. Archivos

### 2.1 NUEVO `util/WolfForm.java`
Copiar tal cual desde `src/main/java/com/example/wolfwalkers/util/WolfForm.java`.

### 2.2 `util/WolfLook.java` — `set(...)`
El cambio de pelaje quita y vuelve a poner el efecto en el mismo tick; ese refresco no debe pasar por el veto.
```java
// ANTES
if (ModEffects.isWolf(player)) {
    player.removeEffect(ModEffects.WOLF_FORM.get());
    player.addEffect(new MobEffectInstance(ModEffects.WOLF_FORM.get(), -1, amplifier(player), false, false, true));
}
// DESPUÉS
if (ModEffects.isWolf(player)) {
    WolfForm.withoutHumanGuard(() -> player.removeEffect(ModEffects.WOLF_FORM.get()));
    player.addEffect(new MobEffectInstance(ModEffects.WOLF_FORM.get(), -1, amplifier(player), false, false, true));
}
```

### 2.3 `item/WolfwalkerBroochItem.java` — `use(...)`
```java
// ANTES
if (isWolf) {
    player.removeEffect(ModEffects.WOLF_FORM.get());
    player.displayClientMessage(Lang.tr("message.wolfwalkers.human"), true);
}
// DESPUÉS
if (isWolf) {
    if (WolfForm.blocksHumanForm(player)) {            // sin sitio: se queda en lobo, avisa en la action bar
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.fail(stack);
    }
    player.removeEffect(ModEffects.WOLF_FORM.get());
    player.displayClientMessage(Lang.tr("message.wolfwalkers.human"), true);
}
```
(Importante: este `return` sale **antes** de las partículas/sonido/cooldown de 40 ticks, para que un intento fallido no parezca una transformación.)

### 2.4 `event/WolfFormEvents.java`
a) Borrar `WOLF_SIZE`, `WOLF_EYES`, `WOLF_EYES_SNEAKING` y usar `WolfForm`:
```java
// onSize
event.setNewSize(WolfForm.WOLF_SIZE);
event.setNewEyeHeight(pose == Pose.CROUCHING ? WolfForm.WOLF_EYES_SNEAKING : WolfForm.WOLF_EYES);

// onPlayerPose: sustituir las 3 líneas del wolfBox por
if (WolfForm.fits(player, WolfForm.WOLF_SIZE)) {
    player.setPose(wanted);
}
```
b) Añadir el veto para el resto de vías que quitan el efecto (leche, etc.). Import: `net.minecraftforge.event.entity.living.MobEffectEvent`.
```java
@SubscribeEvent
public static void onWolfFormRemove(MobEffectEvent.Remove event) {
    if (event.getEffect() == ModEffects.WOLF_FORM.get() && WolfForm.blocksHumanForm(event.getEntity())) {
        event.setCanceled(true);
    }
}
```
> `blocksHumanForm` devuelve `false` en el cliente a propósito: el cliente debe seguir lo que decida el servidor.

### 2.5 `entity/WolfwalkerNpc.java`
```java
// ANTES
private static final EntityDimensions WOLF_DIMENSIONS = EntityDimensions.scalable(0.6F, 0.85F);
// DESPUÉS: borrar la constante y
@Override
public EntityDimensions getDimensions(Pose pose) {
    return this.isWolfForm() ? WolfForm.WOLF_SIZE : super.getDimensions(pose);
}

// transform(boolean wolf): añadir al inicio
if (!wolf && WolfForm.blocksHumanForm(this)) {
    return; // sin sitio: sigue en lobo; el chequeo de cada 20 ticks de customServerAiStep lo reintenta solo
}
// ... y al final del método, tras applyForm/partículas:
this.getNavigation().stop(); // descarta la ruta calculada con la hitbox anterior
```
No hace falta tocar el bucle de `customServerAiStep`: ya compara `wantWolf != isWolfForm()` cada segundo,
así que el reintento es automático y solo cuesta un `noCollision` por segundo mientras haya discrepancia.

### 2.6 `registry/ModEntities.java`
```java
// WOLFWALKER:  .sized(0.6F, 1.95F)  ->  .sized(0.6F, WolfForm.HUMAN_HEIGHT)
```
Se hace en el registro (y no solo en `getDimensions`) para que *todas* las rutas de carga/spawn partan de 1,8
y no haya NPC humanos con 1,95 hasta el primer refresco.
**Efecto visible:** el modelo de aldeano mide ≈1,95; la caja baja 15 cm. Si prefieres conservar 1,95, deja la
línea como estaba y pon `HUMAN_HEIGHT = 1.95F` en `WolfForm` (el resto del parche sigue valiendo).

### 2.7 Idioma
```
python tools/add_lang_key.py src/main/resources/assets/wolfwalkers/lang
```
Añade `message.wolfwalkers.no_room` a los 8 idiomas (EN/ES). Idempotente.

## 3. Pruebas en juego (lista corta)
1. Túnel de 1 de alto: transformarse en lobo, entrar, intentar volver a humano con el broche → mensaje, sigue lobo, sin daño.
2. Mismo túnel, beber leche como lobo → debería vetarse (ver aviso 4.1).
3. Salir a campo abierto → el broche funciona y la caja vuelve a 1,8 (F3+B).
4. Cambiar pelaje/ojos con K como lobo en el túnel → debe aplicarse (por el bypass de 2.2).
5. NPC lobo de noche que entra a una casa/túnel de 1 bloque; al amanecer no debe teletransportarse; sale cuando hay hueco.
6. Multijugador: otro jugador ve la caja de lobo del primero (F3+B) y el cambio al salir del túnel.

## 4. Avisos
1. **Veto por `MobEffectEvent.Remove`:** creo que Forge 47 lo dispara también en `curePotionEffects` (leche),
   pero no lo he podido comprobar sin el código de Forge. El broche **no depende de eso** (tiene su propia
   comprobación). Si la leche no dispara el evento, el efecto se quitaría igualmente en un túnel.
2. **Pose:** `onPlayerPose` sigue siendo el parche que pelea con `Player#updatePlayerPose` (vanilla calcula
   las poses con la caja humana). No lo he cambiado; si notas parpadeo de pose en túneles, ese es el sitio,
   y la solución limpia sería un Mixin (el mod hoy no usa Mixin).
3. **Altura de ojos del NPC humano:** pasa de 1,66 a 1,53 al ser `0,85 × alto`. Si molesta, override de
   `getStandingEyeHeight` devolviendo 1,62.
4. Los jugadores en espectador / `noPhysics` quedan exentos del veto.

## 5. Equivalencias SRG ↔ Mojang usadas
`m_6210_`=`refreshDimensions` · `m_6972_`=`getDimensions` · `m_45756_`=`noCollision` · `m_20393_`=`makeBoundingBox` ·
`m_20395_`=`EntityDimensions.scalable` · `m_21195_`=`removeEffect` · `m_7292_`=`addEffect` · `m_5661_`=`displayClientMessage` ·
`m_20124_`=`setPose` · `m_21573_`=`getNavigation` · `m_9236_`=`level` · `f_46443_`=`isClientSide`
