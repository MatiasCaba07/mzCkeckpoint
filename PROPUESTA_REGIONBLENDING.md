# Propuesta técnica — RegionBlending (transiciones orgánicas)

## Cómo funciona hoy (inspección)
- `RegionFeature` corre por chunk (paso de decoración). Orden: `RegionTerrain.shape` (corta/rellena y rampa de 48 bloques) → `trimVegetation` (vecinos) → `RegionCleanup.run` → plantillas. Todo escribe solo en la zona 3x3 y con `UPDATE_KNOWN_SHAPE`.
- `RegionTerrain.clearAbove` borra TODO lo natural sobre el bloque más alto de una construcción; la rampa borra todo lo natural sobre la nueva superficie. Por eso: (a) copas de árboles cuyo tronco está fuera quedan con un corte plano; (b) en la rampa, la superficie toma el "cover" de la propia columna, sin mirar a los vecinos, así que aparecen bordes secos arena/césped.
- `RegionCleanup` ya elimina lo que perdió soporte (plantas, troncos huérfanos, hojas sin tronco a 6 pasos) solo en la huella; usa la máscara de huella cacheada por chunk (`mask`) y la zona protegida "a o bajo el bloque más alto de la construcción".
- `RegionPlanner` no se toca: las ubicaciones y las reglas de protección quedan igual.

## Diseño
Una sola etapa nueva, `RegionBlending`, dentro del mismo paso por chunk, con trabajo acotado y sin relojes (determinista):
1. **Foto previa** (antes de `shape`): hojas naturales no persistentes de la banda (huella + 8) → mapa pos→estado. Es la "identidad" del árbol: especie, forma y estado exactos.
2. **Árboles incompletos** (después de `RegionCleanup`): se restauran las hojas de la foto que hoy son aire si (a) están a ≤6 pasos de un tronco natural que sobrevivió (mismo criterio que la caída vanilla y que `RegionCleanup`, así no se contradicen), (b) están fuera de columnas de construcciones, o sobre ellas con ≥4 bloques de holgura sobre el bloque más alto (voladizo, nunca atraviesa un edificio), (c) su chunk no está completo. No se crean troncos ni árboles nuevos: solo se devuelve lo que la obra cortó, con la misma especie. Troncos: no se reconstruyen (un tronco restaurado podría quedar colgando donde se bajó el terreno).
3. **Transición de biomas** (superficie): cuadrícula de clases de superficie (arena, arena roja, césped/tierra, grava, piedra) leída ANTES de escribir; cada columna propia de la banda (huella + ZONA, 16–32, por defecto 24, distancia euclídea aproximada) mira sus vecinos a radio 6 y se convierte a la clase vecina dominante con probabilidad = fracción de esa clase × fuerza (decae con la distancia) × ruido de baja frecuencia; en la franja intermedia aparecen parches de tierra gruesa. Solo cambia bloques de superficie conocidos (3 de profundidad); nunca otros. Las plantas que ya no sobreviven se quitan (`canSurvive`); se añade vegetación compatible (hierba/flores sobre césped, arbusto seco sobre arena, helechos sobre tierra gruesa).
4. **Bordes de estructura** (distancia 2–14 a columnas de construcción): rocas sueltas (arenisca/arenisca roja/roca según suelo, musgosas sobre césped), tierra gruesa/podzol alrededor de troncos (raíces aproximadas), y pequeños montículos de 1 bloque solo donde los 4 vecinos están a la misma altura o más. Topes por chunk (6 rocas, 20 montículos), sin patrones: probabilidad = ruido blanco × ruido de valor fbm.
5. **Zona configurable**: `-Dmzcheckpoint.blendZone=16..32` (24), `-Dmzcheckpoint.blend=false` lo apaga.
6. **Seguridad**: nunca se escribe en columnas con construcción (salvo hojas ≥4 sobre el tope), ni en chunks `FULL`; solo clases de bloque conocidas; no hay retroactividad: una región cuyo primer chunk ya se generó antes de esta versión queda sin blending (bandera por región en `rezero_regions.properties`).

## Límites asumidos
- El resultado depende, como lo existente, del orden en que se generan los chunks vecinos (las decisiones usan hash del bloque + estado vecino ya presente).
- Los troncos cortados por una construcción no se reconstruyen; las raíces visibles son parches de tierra, no troncos.
- No probado en el juego.
