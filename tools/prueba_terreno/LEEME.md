# Prueba de terreno v3.1 — diagnóstico por condición. NADA validado todavía en Minecraft.

## Qué está validado y qué no
| Nivel | Estado |
|---|---|
| JSON (pack.mcmeta, predicados, tags, estructuras) | validado con script (`lint_v3.py`) |
| Referencias internas (funciones, tags, predicados) y JSON de `tellraw` | validado con `lint_v3.py` (lint propio, **no** es el parser de Minecraft) |
| Sintaxis de comandos | **no validada**. Indicio: en tu prueba V3 `probar` se ejecutó y llegó a su línea final, así que `evaluar` cargó. No prueba la semántica |
| Simulación (`simular_v3.py`) | solo lógica de contadores sobre terreno sintético; **no** demuestra nada de Minecraft |
| Prueba real | solo lo que tú ejecutes y me pegues |

## Instalar (1.21.11, copia del mundo)
Copia `prueba_terreno_v3.zip` a `<mundo>/datapacks/`, `/reload`, `/datapack list`. Cheats y OP.

## Comandos (de pie sobre el terreno)
- `probar`: mide e imprime **un informe por condición** (valor, límite, `[ok]`/`[FALLA]`, primer punto que incumple como desplazamiento respecto al ancla). Nunca coloca.
- `colocar`: igual, y si hay categoría 1/2 ejecuta `place structure` e informa si tuvo éxito; solo terraforma si se colocó.
- `huella`: de pie **sobre la losa**, mide la pieza real con el predicado `structures` y la compara con lo evaluado.
- `reiniciar`: limpia marcadores/scoreboard/schedules (no deshace bloques).
- `diag_todo`: ejecuta todos los diagnósticos aislados. Individuales: `diag_coord`, `diag_carga`, `diag_altura`, `diag_agua`, `diag_natural`, `diag_copa`, `diag_estructuras`, `diag_tags`, `diag_bioma`.

Todos son `/function mzcheckpoint:<nombre>`.

## Qué distingue cada diagnóstico
| Tipo de fallo | Dónde se ve |
|---|---|
| Ejecución de comandos | "Unknown function"/error rojo al ejecutar, o `diag_bioma`/`diag_carga` no existen (no cargaron) |
| Coordenadas | `diag_coord` (jugador→chunk→ancla→posición real tras `positioned`); `coord` en el informe |
| Evaluador | línea `[!!] rechazo SIN condición identificada` o `[FALLA] H necesaria...` |
| Predicados/tags | `diag_tags` (SI/NO por tag y predicado en el ancla), `diag_estructuras` (aldea/otras/propia separadas) |
| Carga de chunks | `diag_carga` (no cargados / marcador no creado / lectura fallida) |
| Colocación | `[colocar] ERROR DE COLOCACION` y mensaje rojo de Minecraft; luego `huella` |

## Escenarios (cada uno: `probar`, y si es apto `colocar` + `huella`)
1. Llanura plana → esperado cat 1. 2. Desniveles pequeños → cat 1. 3. Ladera moderada/ondulado → cat 2 (mirar transición, huecos, material). 4. Montaña → rechazo. 5. Cerca de aldea/agua/árbol en huella → rechazo con su línea `[FALLA]`.

## Cómo informar
Pega **todas** las líneas `[v3.1]`/`[diag]`/`[huella]` (copia del chat o `latest.log`) de: `probar`, `diag_todo` y, si colocó, `huella`. Indica bioma y si hay agua/árboles cerca. Con eso se ve qué condición rechaza sin adivinar.

## Hipótesis SIN verificar
- Inicio del jigsaw: la huella evaluada asume pieza centrada en el chunk (ancla−24…+23). Sospecha fuerte (de memoria del código de vanilla, no verificada aquí): el origen está en la **esquina** del chunk y la rotación es aleatoria alrededor de ese punto. `huella` imprime la posición medida relativa a la esquina (centrado → −16..31; esquina sin rotar → 0..47).
- Sintaxis `execute if biome`, `execute if loaded`, tags `#minecraft:replaceable`/`is_mountain`, predicados `structures`, granularidad del predicado (se asume caja de la pieza).
- El predicado `structures` solo ve la pieza si estás dentro de su caja.

## Archivos
`generar_v3.py` regenera el datapack; `simular_v3.py`, `lint_v3.py`; `DIAGNOSTICO_V3.md` (análisis).
