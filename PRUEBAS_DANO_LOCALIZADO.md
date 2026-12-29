# Pruebas — daño localizado (rama `feature/dano-localizado-implementacion`)

Todas son de **lógica pura** (sin Minecraft). Ninguna prueba se ejecutó dentro del juego ni con un servidor real.

Resultados reales de `python3 tools/run_pure_tests.py` (28-dic-2026, Java 21 local):

| Prueba | Comprobaciones | Resultado |
|---|---|---|
| `body.BodyCoreSim` (partes, daño, ventana, pérdidas, sangrado, movimiento, puerta, códec, balance) | 101 | OK |
| `body.BagSim` (capacidad, entrega parcial, datos ilegibles, política A11, conservación con RbD) | 35 | OK |
| `body.RestoreSim` (registro en disco, reinicio, FALLIDA/COMPLETA/DEGRADADA, simulados) | 68 | OK |
| `body.LifecycleSim` (recorrido completo: guardado, herida, pérdida, muerte, reinicio, restauración interrumpida, registro corrupto, multijugador) | 48 | OK |
| `PlayerStateRegistrySim` (API aditiva D2) | 9 | OK |
| Resto de la suite existente | — | ver abajo |

Suite completa: 63/66 OK, 2 fallos heredados conocidos (`LifausPlainsSim`, `FinaleSim`) y 1 fallo no listado: `worldgen.priestella.PriestellaBuildSim` (1 fallo de 273 944). **Confirmado heredado**: falla igual (273 943 ok, 1 fallo) sobre `origin/main` sin ninguno de los cambios de esta rama. Habría que añadirlo a `KNOWN_FAILING` o arreglarlo aparte.

Errores que las pruebas encontraron en mi propio código durante el desarrollo (corregidos): un comentario al final de línea en `.properties` se leía como parte del valor (el archivo por defecto no era válido).

**No cubierto**: conexión con Minecraft (`BodyService`, ganchos de `ZeroCheckpoint`), persistencia real de attachments, reinicio real, multijugador real, cliente incompatible, `FakePlayer` real, todo lo visual.
