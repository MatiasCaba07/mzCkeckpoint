# Od Lagna y almas — estado (28-12-2026)

**Nada de esto está compilado ni probado.**

## Conceptos (no son una reserva de energía)
Alma (identidad), Od (componente propio; solo su estado), Od Lagna (sistema del mundo), Puerta y maná (sin sistema de magia: la Puerta solo se deriva), Factor de Bruja (altera, no se transfiere).

## Código (`src/main/java/com/mzcheckpoint/soul/`)
| Archivo | Función |
|---|---|
| SoulModel | naturalezas, estados, alteraciones, marcas, reglas |
| SoulProfile | datos por jugador (attachment) |
| SoulReading | foto para diálogo y sistemas |
| SoulService | API, eventos, persistencia, `/zeroalma estado\|protagonista\|reiniciar` |
| SoulSource / SoulSources | fuentes de alteración (Factor, maldición, reliquias, lugares, tumba propia, marcas, Culto) |
| OdLagnaRecord | registro del mundo (claro, borroso o no anotado) |
| OdLagnaPhenomena | rastros, búsqueda, espíritus menores |
| SoulObservation | lo que el jugador nota y qué ficha abre |

La investigación de Echidna está en `echidna/SoulInvestigation`.

## Cómo conectar sistemas futuros
- **Magia / maná / Puertas:** leer `SoulService.reading(p).gate()` y `od()`; registrar consecuencias con `SoulService.addSource`.
- **Factores y Autoridades:** `SoulService.disturb` o una `SoulSource` propia; las reglas de cada Autoridad quedan en su sistema.
- **Espíritus y contratos:** `SoulModel.Nature.SPIRIT`, `SoulService.bonds` (agregar el vínculo derivado).
- **Bendiciones y maldiciones:** `SoulModel.Mark` / `Alteration` y una `SoulSource`.

## Canon decidido por el autor (28-12-2026) e implementado
| Decisión | Implementación (`soul/`) |
|---|---|
| La Cuña produce una resonancia de reconocimiento | `SoulAnomalies.wedge`: tres etapas |
| El Gran Árbol produce anomalías más profundas en los registros | `SoulAnomalies.tree`: anota sin nombre y contradice |
| La niebla de la Ballena distorsiona sin borrar | `OdLagnaRecord.Distortion`: borroso, corrido, sin nombre, contradicho |
| Satella sabe quién es; reacciones sutiles | `SoulAnomalies.envy`: tres etapas sin palabras |
| Reacciones de Puck, Beatrice, Emilia, Rem, Ram y Reinhard | `SoulCharacters`: clic derecho o estando cerca; sin tocar sus modelos ni clases |

Ningún texto relaciona la Cuña o el Árbol con Flugel, ni entre sí.

## Implementado, pendiente de verificar en el juego
- Ya compila en CI (`9c4b3a9`); todo lo demás está sin probar.
- Que la Cuña del final se reconozca por su modelo y que el clic sobre los personajes no choque con otras interacciones.
- Radio del Gran Árbol (40 bloques) y de la niebla (96), y la espera de 5 minutos entre etapas.
- Que la Ballena y Petelgeuse disparen el evento de muerte.
- Menú de Echidna con hasta 9 opciones.

## Pendiente
Voces, Puertas y magia (cuando existan), reacciones a las Manos Invisibles de Petelgeuse, las tres pruebas de Echidna (no se desarrollan todavía).
