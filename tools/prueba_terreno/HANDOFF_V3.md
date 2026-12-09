# HANDOFF prueba de terreno v3 (estado al cortar por tokens)
Repo `MatiasCaba07/mzckeckpoint`, rama `feature/worldgen-regiones`. Todo en `tools/prueba_terreno/`. NADA probado en Minecraft.

## Hecho
- v1 (beard_box) y v2 (start_height -5, sin structure_set) ya publicadas y probadas por el usuario (resultados en el megaprompt v3 del usuario).
- **v3 generada** con `python3 generar_v3.py` (regenera `datapack/data/mzcheckpoint/{function,predicate,tags,worldgen/structure}`; NBT original intacto, copia identica de p02_01).
  - Estructuras `terrain_test_h0..h6` (start_height = H-5, terrain_adaptation none, sin structure_set => sin generacion natural).
  - `probar` / `colocar` (ancla = centro del chunk del jugador) -> `medir` (macro) -> `evaluar` (169 puntos rejilla 15x15 + margen de estructuras a +-54/66) -> categoria 1 (sin terraformar, H=max(0,hc)), 2 (terraformacion limitada, H=max(2,hc-2), H<=5-(c-flo)), 3 rechazo. Imprime todos los contadores.
  - Terraplen por funciones: `colocar_todo` coloca la losa (`colocar_est`) y programa `etapa_1..3` (schedule 1t) que ejecutan `terra_{a,b}_N` (~2000 columnas con descenso s baked por ruido de valor suave, 2 variantes por paridad de chunk). `col` mide el suelo y `col_fill`/`fill_1..5` rellena SOLO bloques `#mzcheckpoint:reemplazable` (lista blanca), con material segun bioma del ancla (1 hierba, 2 arena, 3 badlands, 4 nieve, 5 montana).
  - `huella` (verifica cuantos puntos caen dentro de la pieza tras colocar), `reiniciar` (limpia marcadores/scores/schedules; NO deshace bloques).
- `simular_v3.py`: interprete minimo de los comandos generados + terreno sintetico. Resultados en `resultados_simulacion_v3.txt` (SIMULACION, no Minecraft).

## Diagnostico v2 (por que rechazaba siempre) — hipotesis, sin numeros del usuario
1. Umbral desnivel<=2 sobre 48x48: casi nunca se cumple en terreno real.
2. Defecto real: `ocean_floor` INCLUYE hojas (blocksMotion), asi que bosques/copas inflaban el rango. v3 usa `motion_blocking_no_leaves` y cuenta copas aparte.
3. No hay error de logica demostrable en las funciones v2; no se pudo reproducir sin Minecraft. Pedir al usuario que pegue la linea de contadores de v3.

## Pendiente / ideas
- Releer resultado de `simular_v3.py` (se corrigio el interprete: faltaba `scoreboard players remove`; el caso "ondulado" daba H=4 por eso, no por el datapack). Revisar que los 5 escenarios den: llanura cat1, desniveles pequenos cat1, ladera moderada cat2, montana rechazada, aldea rechazada.
- Metrica "salto max entre columnas" del simulador cuenta mal el borde de la huella (no incluye la losa): excluir columnas dentro de la huella.
- Hipotesis SIN VERIFICAR en juego: start del jigsaw en el centro del chunk (huella ancla-24..ancla+23); `place structure` ignora beard; sintaxis `execute if biome`, tags `#minecraft:replaceable`, `#minecraft:is_mountain`, `structures` en predicados; no hay control de que la losa no pise subsuelo no natural mas alla de 2 muestras (-3,-5).
- Limitaciones: heightmaps no ven cuevas/voladizos; solo muestrea biome en el ancla; rotacion aleatoria del start no afecta (huella cuadrada) pero la entrada queda en lado desconocido (esta dentro de la losa plana, apron ~8-12 bloques); solo 2 formas de terraplen; el datapack NO puede rechazar durante la generacion natural (requiere Java).
- Entregables aun por hacer: actualizar `LEEME.md` (instalar, comandos probar/colocar/huella/reiniciar, 5 escenarios, que observar), ZIP del datapack, pruebas reales del usuario.
