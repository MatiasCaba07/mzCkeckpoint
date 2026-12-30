# Colocación de los sitios de exploración (IMPLEMENTADA, sin compilar ni probar)

> Estado: las decisiones del 29-dic-2026 están implementadas; ver `EXPLORACION.md` §9 para lo que hace el código de verdad. Lo que sigue es el diseño original; las preguntas del §4 ya están respondidas (modo manual en el mapa, automático en mundos normales, baja densidad, ante la duda se cancela, únicos y repetibles).

Hoy los 5 sitios se construyen a mano con `/zeroexplorar construir`. Este documento propone cómo colocarlos solos, sin romper nada. No hay código de esto: hace falta tu decisión en las preguntas del final antes de escribirlo (`CLAUDE.md` pide que la generación por regiones sea una tarea confirmada).

## 1. Precedentes que se reutilizan (ya existen)
- `CaveSite`: elige el sitio **una vez** (con semilla y terreno), **solo sobre chunks nunca generados**, lo guarda en `<mundo>/mzcheckpoint/*.properties` y registra si no hubo sitio adecuado. Se separa de la huella de Mathers con una distancia mínima y expone `contains(x, z)` para las exclusiones del Culto.
- `RegionLayout.placement(grupo)`: dónde cayó cada región en mundos RezeroMap (relativo a Mathers).
- `MapZones` / `MapGuard`: zonas protegidas y detección de construcciones.
- `SiteBuilder.check`: ya rechaza zonas protegidas, chunks sin cargar y construcciones de jugadores.
- `ExploreWorld`: ancla persistente por sitio.

## 2. Propuesta
1. **Especificación de colocación por sitio** (campo nuevo `placement` en el JSON, no coordenadas): grupo de referencia (por ejemplo `mathers_group`), distancia mínima y máxima a él, biomas o etiquetas permitidas, y tipo de terreno (colina, ladera, llanura). Así no se inventa ninguna coordenada y vale para mundos RezeroMap y de otro tipo.
2. **Elección única y determinista** al primer arranque del mundo, con la semilla: se prueban candidatos en anillos (como `CaveSite.choose`) hasta que uno pase todos los filtros. Se guarda `status=pending|placed|blocked` por sitio junto al ancla.
3. **Filtros** (todos ya existentes o triviales): fuera de `MapZones`, Valdoria, cueva de Petelgeuse, radio del Santuario, huella de Mathers y de cada región; separación mínima entre sitios (propongo 300 bloques); sin agua ni lava en la superficie del ancla; que `MapGuard.humanMade` dé falso.
4. **Construcción diferida**: no se construye al elegir, sino cuando un jugador se acerca (por ejemplo a 96 bloques) y los chunks de la huella ya están cargados. Se repite `SiteBuilder.check`; si encuentra una construcción nueva marca `blocked` y no toca nada.
5. **Presupuesto por tick** para que los sitios grandes no den lag (el constructor actual escribe todo de una vez; con 8.000 a 26.000 bloques es tolerable, pero conviene un tope por tick como `BlockJournal.apply`).
6. **Return by Death**: la construcción ya va fuera del diario (`unrecorded`), así que un reinicio no la borra. El estado `placed` es de mundo, no de jugador.
7. **Multijugador**: elección y construcción en el hilo del servidor, una sola vez por mundo; el estado se lee del archivo, no de memoria.

## 3. Riesgos conocidos
- Los sitios se tallan en terreno ya generado; si el terreno es muy irregular puede quedar algún asomo de pared. Hay que mirar en el juego uno por uno.
- En el mundo base REZERO MAP (no regiones) casi todo es zona construida: ahí lo seguro es dejar la colocación manual.
- Sin sistema de misiones, los sitios aparecen pero nada empuja al jugador hacia ellos. Una pista en la enciclopedia o un mapa en otro sitio podría hacerlo.

## 4. Decisiones que necesito de ti
1. ¿Los sitios deben aparecer solos o prefieres seguir construyéndolos a mano (mundo curado)?
2. Si solos: ¿en qué regiones o biomas y con qué densidad (por ejemplo uno cada N bloques)?
3. ¿Se permite construir sobre chunks **ya generados** pero sin construcciones (generación retroactiva), o solo en chunks nuevos como la cueva de Petelgeuse?
4. ¿Cada sitio es único por mundo, o puede repetirse?
