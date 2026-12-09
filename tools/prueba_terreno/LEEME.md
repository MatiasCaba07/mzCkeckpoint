# Prueba de terreno v3 — NO validada en Minecraft (solo simulación y análisis estático)
Construcción 48×13×48 (NBT original `p02_01`, sin cambios). Sin generación natural (sin `structure_set`). Rama `feature/worldgen-regiones`.

## Instalar (Minecraft 1.21.11, **usa una copia del mundo**)
1. Copia `prueba_terreno_v3.zip` (o la carpeta `datapack/`) a `<mundo>/datapacks/`.
2. En el mundo: `/reload` y comprueba con `/datapack list` que aparece activo. Si dice formato incompatible, anótalo (el `pack_format` de `pack.mcmeta` es hipótesis).
3. Cheats activados. Permisos de operador nivel 2+.

## Comandos (de pie en el terreno; el ancla es el centro del chunk donde estás)
- `/function mzcheckpoint:probar` — solo mide; imprime contadores y categoría.
- `/function mzcheckpoint:colocar` — mide y, si no es rechazado, coloca la losa y terraforma en 3 etapas (1 tick entre etapas). **Modifica bloques.**
- `/function mzcheckpoint:huella` — tras colocar: cuántos puntos de control caen dentro de la pieza (esperado 25/25 dentro, 0 fuera).
- `/function mzcheckpoint:reiniciar` — limpia marcadores, scoreboard `mz` y tareas programadas. **No deshace bloques.**

## Categorías
1: sin terraformar. 2: terraformación limitada (solo bloques de la lista blanca `#mzcheckpoint:reemplazable`; material según bioma del ancla). 0/3: rechazado (montaña, agua, aldea/estructura cercana, árbol en la huella, suelo/subsuelo no natural, chunks sin cargar).

## Escenarios de prueba y qué observar
1. **Llanura plana** → `probar`: categoría 1. `colocar`: entrada a ras, sin plataforma ni flotación.
2. **Desniveles pequeños (1–2 bloques)** → categoría 1. Revisar que la losa no quede enterrada ni elevada más de ~1.
3. **Ladera moderada / terreno ondulado** → categoría 2. Observar el terraplén: transición suave, sin escalones de más de ~1–2, sin huecos bajo la losa, material coherente con el bioma, y que no toque bloques de jugadores/árboles.
4. **Montaña pronunciada** → rechazado; `colocar` no debe colocar nada ni cambiar bloques.
5. **Cerca de aldea o agua** (o con árbol en la huella) → rechazado con el contador correspondiente (`estr`, `agua`, `copa_i`).
En cualquier caso con colocación, correr `huella` y comprobar a ojo que la pieza coincide con la zona evaluada y que la entrada es accesible (no enterrada ni suspendida).

## Cómo informar
Por cada escenario pega: (a) la línea de contadores que imprime `probar`/`colocar`, (b) la línea de `huella`, (c) captura vista desde el lado de la entrada y otra lateral, (d) bioma, coordenadas, versión exacta y errores del log (`latest.log`) al hacer `/reload`.

## Hipótesis SIN verificar en juego
Start del jigsaw centrado en el chunk (huella ancla−24…ancla+23); sintaxis `execute if biome`; tags `#minecraft:replaceable` e `is_mountain`; predicados `structures`; alineación real huella evaluada ↔ pieza colocada; `place structure` ignora beard.

## Limitaciones
Heightmaps no ven cuevas ni voladizos; solo se muestrea bioma en el ancla; solo 2 formas de terraplén; la entrada queda en lado desconocido (dentro de la losa plana, apron ~8–12 bloques); un datapack no puede rechazar durante la generación natural (requiere Java).

## Simulación
`python3 simular_v3.py` (terreno sintético; resultados en `resultados_simulacion_v3.txt`). Valida la lógica de las funciones, **no** las APIs de Minecraft. Regenerar datapack: `python3 generar_v3.py`.
