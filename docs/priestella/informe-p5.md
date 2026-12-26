# P5 — Esclusas a prueba (25/12/2026)

Los dos mecanismos están en los 4 escalones de la vía sur (z = 174, 334, 502, 662) para compararlos. **Falta elegir uno.**

| | Cauce este (x 2…10): esclusa | Cauce oeste (x −11…−3): ascensor |
|---|---|---|
| Cómo se usa | Entrar en la cámara y quedarse quieto 1 s; al otro lado de la compuerta se la llama esperando 1 s delante | Quedarse 1 s al pie o arriba de la cascada |
| Qué pasa | Se cierran las compuertas, el agua sube o baja un bloque por segundo y se abre la otra | La barca salta al otro lado |
| A favor | Se ve como una esclusa | Simple, pocas cosas pueden fallar |
| En contra | Unos 6 s; cambia bloques | No parece una esclusa |

Los cambios de la esclusa no entran en el diario de Volver por la Muerte (`BlockJournal.unrecorded`).

## Probado
- Pruebas puras: el agua queda quieta en los 28 estados de las esclusas, el estado generado es el de partida y el ascensor no rebota.
- CI `build` sobre `d0efc39`: correcto.

## No probado
**Nada dentro de Minecraft**: ni el movimiento de la barca con el jugador encima, ni los tiempos, ni la corriente al pie de la cascada. El criterio de aceptación (recorrer las 4 sin atascarse) está pendiente.

## Cómo probarlo
Mundo nuevo «Priestella (prototipo)», con una barca: `/tp 6 48 165` (esclusa) y `/tp -7 48 165` (ascensor), navegar hacia el sur.

## Decisión (25/12/2026)
Se eligió la **esclusa**. El ascensor se quitó; el cauce oeste conserva la cascada (la de la captura 2) y el este es la vía navegable.
