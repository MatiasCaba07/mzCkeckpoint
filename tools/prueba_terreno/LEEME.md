# Prueba de terreno v2 — NO validada en Minecraft (solo sintaxis JSON; las funciones no se ejecutaron)

## Cambios respecto a v1
- Se borró `structure_set/terrain_test.json` → **sin generación natural** (la estructura sigue en el registro: `/place structure mzcheckpoint:terrain_test` funciona).
- `terrain_adaptation`: `beard_box` → `none` (no deforma el terreno).
- `start_height`: `0` → `-5`. **Causa probable de la entrada elevada (leída del NBT):** `p02_01` es una losa de 5 capas (suelo hasta y=4 local, edificio hasta y=10–12); con 0 la losa queda 5 bloques sobre el suelo. Hipótesis a confirmar en juego.
- Nuevo evaluador por funciones (`function/`, `predicate/estructura_vanilla.json`), generado por `generar_funciones.py`. NBT original sin cambios.

## Instalar
Copiar la carpeta `datapack/` (o el ZIP) a `<mundo>/datapacks/` en un mundo nuevo 1.21.11 y `/reload`.
## Comandos (ejecutar de pie sobre el terreno a evaluar)
- `/function mzcheckpoint:probar` → solo mide y dice VALIDA/RECHAZADA.
- `/function mzcheckpoint:colocar` → mide y, solo si es válida, hace `place structure` en el chunk actual.
- `/place structure mzcheckpoint:terrain_test` → colocación directa sin evaluar (comparación).
## Cómo mide
49 puntos (rejilla 7×7, offsets −24…23) alrededor del centro del chunk donde estás (supone que la pieza se centra en el centro del chunk: **hipótesis**). Con `positioned over ocean_floor` / `motion_blocking_no_leaves` lee el suelo; rechaza si: desnivel > 2, algún punto con agua (motion_blocking > ocean_floor), algún punto dentro de aldea u otras estructuras listadas, o chunks sin cargar.
## Qué observar
En sitios llanos VALIDA y la entrada a ras de suelo, sin flotar. En montaña, agua o aldea RECHAZADA. Si VALIDA pero queda alta/baja, anotar cuánto (ajustar `start_height`) y si la huella real coincide con la medida.
## Limitaciones
Los heightmaps no ven cuevas ni voladizos; troncos de árboles cuentan como suelo (rechaza de más); la lista de estructuras es parcial (minas no); la posición real y rotación del start en `/place` es hipótesis; la ruta de `/place` no usa el chequeo de biomas/generación natural. Un datapack **no** puede rechazar ubicaciones durante la generación natural: eso exigiría Java.
