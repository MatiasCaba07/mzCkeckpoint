# Sistema de exploración, estructuras y mazmorras (ZeroCheckpoint)

**Estado: Compila en CI (`9c4b3a9`, 29-dic-2026); sin probar en el juego.** Nada de lo de abajo está verificado en ejecución.

## 1. Auditoría (qué había y qué faltaba)
| Sistema existente | Uso en esto |
|---|---|
| `encyclopedia/` (`Encyclopedia.discover`, `EncyclopediaState`, catálogo y fichas) | Se reutiliza tal cual. Se AÑADEN 8 entradas de historia (aditivo en `EncyclopediaCatalog` y `EncyclopediaSheets`). |
| `BlockJournal` + `Rewind` (`PLAYER_STATE`) | Los cambios de bloques de puertas se revierten con Return by Death por el diario normal; la construcción usa `BlockJournal.unrecorded`. El estado de recompensas físicas se registra en `Rewind.PLAYER_STATE`. |
| Adjuntos persistentes de Fabric (patrón de la enciclopedia) | `ExploreState` (conocimiento) con `copyOnDeath`. |
| `MapZones`, `ValdoriaSite`, `CaveSite`, `StructureService.lecternPos` | Protecciones del constructor (no se construye dentro). |
| `worldgen/RezeroCommand.allowed` | Permiso de los comandos. |
| Cueva de Petelgeuse (`cave/`), Priestella, Valdoria, Mathers, templo de Petelgeuse (REZERO MAP) | NO se tocan ni se duplican. |
| Sistema de misiones | **No existe.** Solo hay puntos de enganche (`ExploreListener`). |
| Sistema de mazmorras con estado | **No existía** (la cueva de Petelgeuse es generación fija sin estado de exploración). Es la carencia real que cubre esto. |

## 2. Arquitectura (`com.mzcheckpoint.explore`)
- `SiteDef` (puro): lee `data/mzcheckpoint/explore/sites/<id>.json` y lo **valida**: exige la historia completa (quién la construyó, para qué, quién vivió, qué ocurrió, por qué explorarla), referencias consistentes, que cada secreto reúna **al menos 2 pistas** (no se revela por entrar a una sala) y que las condiciones existan. Un sitio inválido se descarta y queda en el registro.
- `SiteBuilder`: plantilla controlada. Cajas de salas y pasillos (con `extra` para salas irregulares), escaleras (pasos de 1 bloque), puertas, rasgos de arquitectura (`features`: `fill`/`carve` para pilares, balcones, derrumbes, estanques…), props, bloques de pistas e interruptores. Se niega a construir sobre casas, caminos, cofres, etc., sobre chunks sin cargar, o dentro de zonas protegidas (mapa, Valdoria, cueva de Petelgeuse, radio de 200 del Santuario).
- `ExploreWorld`: ancla por sitio en `<mundo>/mzcheckpoint/exploracion.properties`. **El ancla la elige el administrador** (`/zeroexplorar construir`), por eso no hay ninguna coordenada inventada. Solo Overworld, sin rotación.
- `ExploreService`: pistas (clic derecho), secretos (se revelan al reunir pistas), interruptores, secuencias, placas, puertas de conocimiento, eventos ambientales, recompensas, comandos.
- `ExploreState`: conocimiento (persistente) y recompensas físicas reclamadas (reversible).
- `ExploreListener`: ganchos para misiones, Od Lagna, cinemáticas, Culto (sin implementar nada encima).

## 3. Return by Death
| Categoría | Comportamiento |
|---|---|
| Pistas, secretos, salas visitadas, entradas de enciclopedia | **Persisten** (no se tocan al reiniciar ni al morir). |
| Puertas, interruptores, placas (bloques) | **Se revierten** con el diario de bloques. |
| Puertas "de conocimiento" (`requires` / `secret.opens`) | Se vuelven a abrir solas cuando se acerca quien sabe lo que hay que saber: los atajos ganados siguen ganados. |
| Progreso de una secuencia de interruptores | Se borra con el reinicio (solo en memoria). |
| Objetos de recompensa | El "ya reclamado" se restaura con el punto de control; si el reinicio te quita el objeto, se te vuelve a entregar al acercarte (el secreto ya conocido no se pierde). |
| Eventos que reaccionan a quien murió | `requires: ["deaths>=N"]` (usa el libro de memorias existente). |
| Criaturas derrotadas | Hay dos criaturas (ver §8): vuelven a poder aparecer tras un reinicio. |

## 4. Los 5 sitios (contenido original de ZeroCheckpoint)
Planos desde arriba en `docs/exploracion/planos/` (se regeneran con `python3 tools/exploracion/planos.py`).

| Sitio | Tipo | Idea |
|---|---|---|
| `refugio_cartografos` | Complejo subterráneo de expedición | Dos diarios que se acusan; un contrato mágico que sellaba el archivo solo; túnel sin cartografiar. Rompecabezas de marcadores en orden. 2 pisos, atajo secreto. |
| `casa_de_postas` | Asentamiento abandonado | Mensajeros que no volvían; correo retenido para no perder la licencia. Placa de presión en el establo abre la bodega; cámara cerrada por conocimiento. |
| `taller_herbolario` | Laboratorio / invernadero | Una enredadera que aprendió a seguir a la gente. Interruptor oculto que solo funciona si leíste las notas. |
| `capilla_manantial` | Santuario hermoso, sin combate | Un sello que regula, no encierra. Ofrendas en orden estacional. El agua reacciona distinto si ya moriste. |
| `mansion_alder` | Mansión abandonada | Cena de doce lugares que nadie sirvió. Un estudio atrancado desde dentro y un pasaje de servicio. Solo queda una carta. |

Todos: sin Flugel, Satella ni Pandora; sin Echidna. El misterio no se entrega entero: las entradas de enciclopedia son progresivas (hipótesis primero, versión completa al revelar el secreto).

## 5. Uso
- `/zeroexplorar sitios` lista los sitios y dónde están construidos.
- `/zeroexplorar construir <sitio>` (administrador, en el Overworld, parado en el punto de entrada). El suelo de la primera sala queda a la altura de los pies.
- `/zeroexplorar reservar <sitio>` (administrador): reserva la ubicación donde estás; se construye sola, con comprobación estricta, cuando un jugador se acerca a menos de 96 bloques.
- `/zeroexplorar colocacion` muestra el modo del mundo y cada instancia (RESERVED / BUILT / BLOCKED, descubierta o no, motivo de cancelación).
- `/zeroexplorar quitar <sitio>` olvida el ancla y la instancia (no borra bloques).
- `/zeroexplorar estado` muestra tus pistas y secretos.
- Clic derecho en un bloque de pista lo lee; sin Mayús.

## 6. Agregar un sitio nuevo
Crear `data/mzcheckpoint/explore/sites/<id>.json` y añadir el id a `index.json`. Ver `SiteDef` para los campos y `tools/exploracion/generar_sitios_*.py` para ejemplos reales.

## 7. Pendiente de verificar (no se pudo comprobar)
- Comportamiento en ejecución de estas APIs (ya compilan): `BuiltInRegistries.*.getValue(Identifier)`, `DataComponents.CUSTOM_NAME`, `SharedSuggestionProvider.suggest`, `Level#getGameTime`, `UseBlockCallback` con `InteractionResult`.
- Que `BlockJournal` capture `Level#setBlock` de puertas (se asume por el uso de `unrecorded` en `SanctuaryDoor`).
- Escaleras: pasos de 1 bloque con techo que baja; comprobar que se camina bien.
- Agua de los estanques a nivel del suelo (se colocó por debajo del suelo para que no se desborde).
- Que los bloques elegidos existan en 1.21.11 (si alguno no existe, el constructor aborta antes de tocar el mundo y lo informa).
- Encuadre estético de cada sitio (no se vio en el juego).

## 8. Criaturas y cinemáticas (añadidas después)
- **Criaturas** (`creatures` en el JSON): cada una exige un motivo escrito y estar dentro de su sala. Aparece la primera vez que alguien entra en esa sala en cada ciclo; se encuentra por etiqueta (no se duplica) y, tras un reinicio, puede volver a aparecer. Solo hay dos: una rata de alas negras en el túnel sin cartografiar del refugio, y un wagpig asilvestrado en el establo de la casa de postas. Los otros tres sitios no tienen criaturas a propósito. Si el servidor se reinicia, la criatura puede reaparecer una vez más (la marca es de memoria).
- **Cinemáticas cortas** (efecto `cinematic` de un evento): una mirada de 2 a 6 segundos hacia una puerta que cambió, con el motor `direct/` existente (`ExploreCinePayload` + `client/explore/ExploreCineClient`, que solo llama a `DirectorClient.play`; no se modificó el motor). Se usa al revelar el secreto de la capilla y de la mansión Alder. El jugador puede cortarla con las 3 pulsaciones del motor.

## 9. Colocación por tipo de mundo (implementada, SIN COMPILAR NI PROBAR)
Diseño y decisiones: `docs/exploracion/DISENO_COLOCACION.md`. Código: `PlacementService`, `PlacementStore`, `SiteBuilder`.
- **Modo MANUAL** (`RezeroMap.active()`, presets de generación natural del mod, prototipo de Priestella): el sistema **nunca elige un lugar**. Solo se construye por `/zeroexplorar construir`, `/zeroexplorar reservar` o con `<mundo>/mzcheckpoint/exploracion_ubicaciones.properties` (`sitio=x,y,z`, ancla exacta). Una ubicación reservada o predefinida pasa igual por la comprobación estricta al acercarse un jugador.
- **Modo AUTOMÁTICO** (cualquier otro mundo): cada sitio declara su `placement` en el JSON (rareza, biomas, pendiente máxima, enterrado y pozo de entrada, paletas). Los sitios **únicos** (`narrativo`: refugio de los cartógrafos, capilla del manantial, mansión Alder) reservan una sola ubicación a partir de la semilla del mundo (dirección y distancia dentro de `min_dist`..`max_dist` del origen) y la guardan. Los **repetibles** (`secundario`: casa de postas, taller del herbolario; máximo 2 por mundo, celdas de 1500-1800 bloques con 30-35 % de probabilidad) se reservan perezosamente cuando un jugador se acerca a una celda. Los sitios sin `placement` son solo manuales.
- **Al acercarse un jugador** (menos de 96 bloques, chunks cargados) se busca un terreno cercano (±48 bloques, paso 8): sin agua ni océano/río, bioma pedido, pendiente dentro del límite, enterrado solo si el techo queda bajo la superficie. Luego `SiteBuilder.check` en modo estricto: rechaza mapa, Valdoria y cueva de Petelgeuse (si ya fueron elegidas), radio de 200 del Santuario, cualquier bloque de construcción, cualquier bloque con datos (cofres, carteles...) y chunks donde un jugador pasó más de 3 minutos de juego. **Ante la duda se cancela** (BLOCKED, con el motivo guardado) y no se reintenta; si solo faltan chunks cargados, se reintenta más tarde sin cambiar el estado.
- **Un sitio construido no se vuelve a tocar.** Los sitios enterrados llevan un pozo con escalera (de la sala al aire libre) y los edificios sobre terreno desigual llevan cimientos de hasta 6 bloques.
- **Estados** (`exploracion_colocacion.properties`): RESERVED (lugar elegido), BUILT, BLOCKED, más la marca "descubierto" (el primer jugador que entra; la comparte todo el servidor). La ubicación no cambia al reiniciar ni al cargar chunks desde otra dirección.
- **Variantes**: los repetibles eligen una de sus paletas por instancia (casa de postas y taller tienen 2). La estructura es la misma; solo cambian materiales. El conocimiento (pistas, secretos) se guarda por sitio, no por instancia: dos copias comparten lo descubierto.
- **Dependencias reales**: no existe sistema de misiones (no se enlaza nada); las únicas criaturas son el wagpig y la rata de alas negras; las cinemáticas usan el motor `direct/` sin modificarlo; Od Lagna no está enlazado a propósito.
- **Límites conocidos**: `ValdoriaSite` y `CaveSite` se consultan con `cached()` (sin efectos secundarios): si aún no fueron elegidas en ese mundo, no protegen; Priestella no tiene huella consultable y por eso sus mundos son MANUAL; el bioma y la altura usan APIs sin verificar (ver cabecera de `PlacementService`).

## 10. Pendiente de implementar
- Criaturas no hostiles que reaccionen al jugador, supervivientes e investigadores: no hay entidades para ello todavía.
- **Od Lagna / almas**: sin conexión (a propósito; las anomalías deben ser excepcionales y otra parte del mod ya los toca).
- Misiones (no existe el sistema).
- Más sitios y más variantes estructurales (hoy solo cambian materiales); rotación de sitios.
- Pruebas: ninguna escrita ni ejecutada, por indicación.

## 11. Complejos del Culto de la Bruja (SIN COMPILAR NI PROBAR)
- 6 sitios grandes generados con `tools/exploracion/culto_complejos.py` (ver `CAMBIOS.md`): atalaya (36x28), peaje (45x33), convento (64x57), cantera hundida (75x79), fortaleza de los Velos (122x95) y catacumbas del Ojo (145x128). Planos en `docs/exploracion/planos/culto_*.png`.
- Campos JSON nuevos: `chests: [{pos, facing, tier}]`; criaturas del Culto con `activity` y `look`; modificadores de bloque `@top`, `@x`, `@z`.
- Colocación: menores y secundarios repetibles en celdas; fortaleza y catacumbas únicos (narrativos). Sitios >80 usan búsqueda ampliada. Modo estricto rechaza chunks habitados y zonas cercanas a sitios del Culto.
- Para regenerar: editar `culto_sitios_*.py`, correr `culto_complejos.py` desde la carpeta `explore` y luego `tools/exploracion/planos.py`.
