# P2 — Terreno analítico (24/12/2026)

## Qué hace
Preset **«Priestella (prototipo)»** (`mzcheckpoint:priestella_proto`): mundo vainilla en el que la franja x −64…63, z 0…989 (centro de la ciudad en 0,0) se genera con cuenca, terrazas, canales, cauces, muralla maciza hasta Y=65 y lago. No usa `*.col.gz`.

## Archivos
Nuevos, en `worldgen/priestella/`: `PriestellaTerrain` (puro), `PriestellaFeature`, `PriestellaBiomeSource`, `PriestellaWorldgen`; 3 JSON de worldgen; `PriestellaTerrainSim`.
Existentes (una línea cada uno): `fabric.mod.json` (entrada), `world_preset/normal.json` (aparece en la lista), `es_es.json` y `en_us.json` (nombre). Además `build.yml` compila `priestella` (commit aparte). `rezero_map` y `rezero_proto` no se tocaron.

## Probado
- Pruebas puras: sin fugas de agua en el modelo, cotas por tramo, dique y rampa con terreno natural a Y=30, 62, 70 y 120.
- CI `build` sobre `09f2c9e`: correcto.
- `tools/verificar_proyecto.py`: 843 correctas, 2 fallos en sonidos de la ballena (no relacionados).

## No probado
**Nada dentro de Minecraft.** El criterio de aceptación («sin costuras entre chunks ni sobre terreno natural») falta comprobarlo en el juego.

## Cómo probarlo
1. Descargar `mzcheckpoint-jars` de la ejecución de `build` en GitHub Actions.
2. Crear un mundo **nuevo** de pruebas con el tipo «Priestella (prototipo)», en creativo.
3. Recorrer: `/tp 0 80 0` (centro), `/tp 0 90 400`, `/tp 0 90 808` (muralla), `/tp 0 90 900` (lago), y los bordes x = ±64.
4. Revisar: agua que se mueva o se escape, paredes o huecos en límites de chunk, árboles cortados, unión de la rampa.

## Criterios propios (revisar)
- Cauces y canales de 3 de profundidad; fondo del lago en Y=52.
- Fuera de la franja: dique de 4 bloques hasta Y≥63 y rampa hasta 48 bloques. Junto al centro (suelo 49) el dique se ve como una pared alta.
- Un tabique de un bloque en z = 174, 334, 502 y 662 separa los niveles de agua hasta P3/P5.
- El puente, los muelles y la muralla de Y=88 llegan en P4.

## Riesgos
- En el mundo de pruebas los demás sistemas del mod actúan como en un mundo normal; en particular `LifausService.java:451` solo evita nivelar terreno en los presets `rezero_*`.
- Las estructuras vainilla dentro de la franja quedan cortadas.
- Tiempo y peso por chunk siguen sin medirse (P8).
