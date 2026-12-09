# Guía de rendimiento (Ryzen 5 3450U, 8 GB RAM, Vega 2 GB integrada)

Windows solo deja ~5.9 GB usables y la gráfica integrada comparte esa memoria, así que no conviene darle
a Minecraft más de 3-4 GB.

## Argumentos de Java (launcher > Instalaciones > tu perfil de Forge > Más opciones > Argumentos de JVM)
Solo este mod (o con mods ligeros):

    -Xms2G -Xmx3G -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -XX:+DisableExplicitGC

Si agregas mods pesados como Ice and Fire: sube solo `-Xmx` a 4G (no más).

## Opciones dentro del juego
- Distancia de renderizado: 8-10. Distancia de simulación: 6-8.
- Gráficos: Rápidos. Partículas: Reducidas. Distancia de entidades: 75 %.
- Mezcla de biomas: 1-3. Nubes: apagadas. Iluminación suave: mínima. Límite de FPS: 60 (VSync activado).

## Mods que ayudan (Forge 1.20.1)
Embeddium, FerriteCore, ModernFix, Entity Culling. Instálalos de uno en uno y comprueba que el juego abre.

## Qué hace este mod por rendimiento
- Lo pesado (buscar lobos cercanos, transformaciones) corre una vez por segundo, no cada tick.
- Los aldeanos buscan monstruos en 24 bloques (antes 48), con la mitad de frecuencia.
- Rango de seguimiento de entidades reducido y aldea más compacta (menos trabajo al generar el mundo).
- El brillo de ojos solo se dibuja cuando eliges un color de ojos.
