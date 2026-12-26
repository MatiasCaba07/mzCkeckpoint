# P3 — Agua estable y cascadas (25/12/2026)

## Qué hace
En cada escalón de las vías radiales (radios 174, 334, 502 y 662) el tabique de P2 se reemplaza por una cascada de 4 bloques en los dos cauces:
- labio: piedra hasta un bloque bajo el agua alta, con agua corriente de nivel 1;
- borde del canal inferior: lámina de nivel 2 y agua cayendo (nivel 8) hasta el agua baja.

Es el estado en que el agua vainilla queda quieta, así que se escribe directamente al generar, sin esperar a que fluya.

## Probado
- `PriestellaTerrainSim` aplica a cada bloque de agua de la franja y sus bordes las reglas vainilla (no cambia al recalcularse y no tiene adónde fluir), con terreno natural a Y=30, 62, 70 y 120. Las reglas son **mi modelo** del juego, escrito en la prueba; no es el código de Minecraft.
- CI `build`: ver el historial de la rama.

## No probado
**Nada dentro de Minecraft.**

## Cómo probarlo (mundo nuevo, «Priestella (prototipo)»)
1. `/tp 5 60 180`, `/tp 5 64 340`, `/tp 5 68 508`, `/tp 5 72 668` y mirar al norte.
2. Poner y romper un bloque junto a cada cascada, arriba y abajo: el agua debe volver a quedar igual.

## Para tener en cuenta
- Las cascadas cortan el paso en barca hasta las esclusas (P5). Ahí se decide qué cauce pasa a ser esclusa.
- En biomas fríos el juego puede congelar el agua con el tiempo.
- Los chunks ya generados con P2 conservan el tabique: hace falta un mundo nuevo.
