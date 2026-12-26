# P1 — Modelo geométrico puro (24/12/2026)

## Archivos (todos nuevos; ningún archivo existente cambió)
- `src/main/java/com/mzcheckpoint/worldgen/priestella/PriestellaPlan.java`: zonas, cotas, canales, vías radiales, puente, distritos, franja y parcelas. No genera nada en el juego.
- `tools/com/mzcheckpoint/worldgen/priestella/PriestellaPlanSim.java`: pruebas (las toma `tools/run_pure_tests.py`).

## Probado
- `python3 tools/run_pure_tests.py Priestella`: 96.038 comprobaciones, 0 fallos.
- Radios, cotas, anchuras, 4 escalones de 4 bloques (z = 174, 334, 502, 662), distritos, franja de 496 chunks y parcelas (frente 5–11, fondo 12–16, sin solapes en cada fila).
- **No probado:** nada dentro de Minecraft ni el `build` de Gradle (maven bloqueado aquí; CI no corre en `priestella`).

## Criterios propios (revisar)
- Muelle de 5 junto a cada canal, calle de 5 entre filas, callejón de 4 cada 8 parcelas, puente de 12.
- El centro no tiene parcelas: el diseño no fija el tamaño del jardín.
- Las calles son arcos regulares; las calles sinuosas quedan para P4.
- Con nivel del mar 63 el bloque de agua más alto es Y=62, así que no se desplazaron las cotas.

## Dudas abiertas
1. **Edificios: salen 10.679 parcelas en los anillos, no 5.500–7.000.**

   | Anillo | Diseño (sección 5) | Modelo |
   |---|---|---|
   | 1 | ~770 | 1.352 |
   | 2 | ~1.800 | 2.332 |
   | 3 | ~2.100 | 3.295 |
   | 4 | ~1.850 | 3.700 |

   El modelo aún no descuenta plazas, parques, emblemáticos ni patios. Opciones: (a) reservar cerca de un 40 % para ellos; (b) fachadas más anchas que 11; (c) aceptar más edificios, con más trabajo de interiores y peso. Hay que decidirlo antes de P4.
2. La sección 16 dice que el agua radial coincide con el canal del borde **interior**, pero su tabla da la del borde **exterior**. Se siguió la tabla.
3. Las filas de la franja y las 4 esclusas salen del modelo; el mecanismo de esclusas sigue sin elegir (P5).

## Ajuste aceptado (24/12/2026)
La duda 1 se resolvió reservando ~40 % de las parcelas de cada anillo (manzanas enteras, `Parcel.reserved`) para plazas, parques, patios y emblemáticos. Quedan **6.351 casas en los anillos** (794 · 1.389 · 1.964 · 2.204); con las ~110 del centro, unas 6.460. Qué va en cada reserva se decide en P4.
