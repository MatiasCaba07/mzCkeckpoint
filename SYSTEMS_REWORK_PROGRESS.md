# Rework de sistemas sobrenaturales: progreso

El orden aprobado es M1 → M3 → M2 → M4 → M6 → M5. Hay que trabajar solo en `feature/worldgen-regiones`.

No se tocan: `leviathan/`, `garden/`, las cinemáticas (`cinematic/`, `client/cinematic/` y sus mixins), el Santuario ni la generación del mapa.

| Módulo | Estado |
|---|---|
| M1 Olor de la Bruja | **Implementado.** Pruebas puras en verde. Sin compilar con Gradle y sin probar en Minecraft. |
| M3 Mabeasts y ecosistema | **Hecho** (maldicion, cristales, Rewind, ojos, animacion; ecosistema antiguo apagado). Pendiente opcional: poblacion lejana abstracta, dia/noche y caza (adaptaciones). Compila en CI; sin probar en juego. |
| M2 Manifestaciones (canónicas y adaptaciones, separadas) | **Hecho** (mano de la Envidia + silueta de sombra en 3 modos, integradas al director M4). Tabu (castigo real) pendiente de aprobacion. Compila en CI; sin probar en juego. |
| M4 Acontecimientos | **Hecho** (EVENTOS_M4.md). Compila en CI; sin probar en juego. |
| M6 Audio | Parte 1 hecha (presencia de la Bruja + sombras). Pendiente: ambiente del bosque y equilibrio de mabestias (requieren escucha en juego). |
| M5 Recuerdos | **No iniciado**: toca cinematicas/MemoryFrameRecorder (otra instancia); falta coordinacion. |

## M1: Olor de la Bruja (11-dic-2026)

**Base:** HEAD 8de3a93. El backup es la etiqueta local `backup/pre-m1-8de3a93` más un `.tgz` fuera del repositorio. Detalle en `OLOR_DE_LA_BRUJA.md`.

**Archivos nuevos:**
- `witch/ScentModel.java`
- `witch/ScentPayload.java`
- `client/witch/WitchClient.java`
- `textures/gui/witch_shadow.png`
- `tools/generar_sombra_olor.py`
- `tools/.../witch/ScentSim.java`

**Archivos modificados:**
- `memory/MemoryBook.java` (capas del olor)
- `memory/MemoryCodec.java` (registro `w2` y migración)
- `memory/MemoryService.java` (una línea en la muerte)
- `witch/WitchModel.java`
- `witch/WitchService.java`
- `tools/.../witch/WitchSim.java`

**Archivo compartido:** `fabric.mod.json`. Solo se añadió la línea `com.mzcheckpoint.client.witch.WitchClient` en `client`.

**Pruebas:**

| Prueba | Resultado |
|---|---|
| `python3 tools/run_pure_tests.py` | 32/36 OK. Los fallos son los 3 heredados y `RbdSim`, que ya fallaba en 8de3a93 (ver abajo). |
| `ScentSim` | 19 comprobaciones, 0 fallos |
| `WitchSim` | 25 comprobaciones, 0 fallos |
| `MemorySim` | 166 comprobaciones, 0 fallos |
| Cult, Divergence, Echidna, Realm y Sanctuary, que leen el olor | Sin cambios en sus resultados |

**APIs sin verificar en compilación:**
- `HudElementRegistry.attachElementAfter` y `VanillaHudElements.MISC_OVERLAYS`. Se comprobaron contra el código fuente de Fabric API en la rama 1.21.11.
- La variante de 13 argumentos de `GuiGraphics#blit`, la misma que ya usa `ReviveCinematic`.

## M1, aclaraciones (11-dic-2026)
- **Vida media del olor fresco:** es configurable por mundo (`witch.properties`, `freshHalfLifeMinutes`) y está documentada como adaptación, no como canon. Pruebas nuevas en `ScentSim`.
- **Sombra revisada según las pautas del usuario** (presencia sutil en segundo plano):
  - opacidad máxima del 16 %;
  - centro despejado;
  - imagen fija, sin movimiento;
  - debajo del HUD;
  - se retira en combate, en cinemáticas y cuando la visión es difícil;
  - regulable o desactivable con `/zerosombra`, sin afectar al servidor.

  Las reglas están en `witch/ShadowVeil.java`, con pruebas en `ScentSim` (37 comprobaciones, 0 fallos, incluida una sesión simulada de 4 h).
- **Tabú:** la propuesta está ampliada con referencias en la sección 6 de `OLOR_DE_LA_BRUJA.md`. **No está implementado.**
- **Coordinación:** no hay ninguna otra sesión alcanzable desde esta. La coordinación con la instancia de cinemáticas (`MemoryFrameRecorder`, `RbdSim`) queda pendiente y pasa por el usuario.

## M1, rediseño visual de la sombra (11-dic-2026)
Se hizo a pedido del usuario.
- **Cambio:** tres capas procedurales con movimiento lento en lugar de la imagen fija.
- **Archivos:**
  - `client/witch/WitchClient.java` (dibujo);
  - `witch/ShadowVeil.java` (reglas puras);
  - `tools/generar_sombra_olor.py`;
  - texturas `witch_shadow_rim.png`, `witch_shadow_front.png` y `witch_shadow_haze.png`; se elimina `witch_shadow.png`.
- **Pruebas:** ScentSim 46/46. Sin validación visual en Minecraft.

## Notas de coordinación
- **`RbdSim` falla en el HEAD recibido:** "SHORT: la muerte termina en negro". La instancia de cinemáticas cambió la muerte común a un solo parpadeo en 8de3a93 y no actualizó la prueba. No toqué ni la prueba ni `run_pure_tests.py`.
  - El paso "Pruebas puras" del CI corta antes de Gradle mientras esto siga así.
- **`MemoryFrameRecorder` a 640×360 (tarea aprobada, todavía no aplicada):**
  - `ReviveCinematic.buildFrames` pide el fotograma 0 a 1280 px de ancho en la muerte común, y los demás a 480 px.
  - Bajar todo el búfer a 640×360 degradaría solo ese fotograma, que ocupa toda la pantalla.
  - Propuesta compatible: búfer de 134 fotogramas a 640×360, más una única ranura del último fotograma en resolución completa, que se devuelve como índice 0. Con eso, la API (`copyNewestFirst`, `frameCount`, `freeze`, `resume`) queda idéntica.
  - Memoria: unos 127 MB en lugar de unos 494 MB.
  - Se aplicará en un commit aparte y avisando, porque `ReviveCinematic` depende de este archivo.
- **Agujeros de los cristales detectados en la auditoría (se cierran en M3):**
  - los refuerzos de `PackHunt` no respetan los perímetros;
  - `spawnCave` no comprueba la protección;
  - en los eventos del ecosistema, el sitio solo se comprueba en su centro.

  El objetivo de `WitchService` sobre los monstruos ya se quitó en M1.

## M3 parte 1 (maldicion del Wolgarm, cristales, Rewind) — en curso
- Hecho (sin compilar en Gradle, sin probar en juego): CurseBook/CurseService (CurseSim 26/26), cableado en Wolgarm, hook Rewind + RewindAware, cierre de huecos de cristales. Detalle y canon/adaptacion en `MABEASTS_M3.md`.
- Pendiente de M3: reacciones al olor, actividad lejana abstracta, dia/noche y caza, `spawnCave` por ticks.

## M2 (apariciones) — hecho como retirada de lo no canon
Director ambiental apagado por defecto (`ambientManifestations`), ver `MANIFESTACIONES_M2.md`. El tabú (mano negra) sigue esperando aprobación.

## Criterio de diseño (aclarado por el usuario, 2026-12-12)
Respetar el canon, pero **se aceptan y se buscan mecánicas propias que hagan el juego más vivo y más parecido a Re:Zero**, marcadas como adaptación (nunca presentadas como oficiales). Lo que se descarta no es lo "no canon" sino lo que suena a terror genérico y no a Re:Zero. Consecuencia: M2 se amplía con más tipos de manifestación propios (sombra que cruza, silueta lejana, presencia que desaparece al mirarla, alteración momentánea del sonido) y el ecosistema/eventos pueden crecer con adaptaciones coherentes.
