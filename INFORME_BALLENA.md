# INFORME_BALLENA.md — Ballena Blanca, fases 2→5 (2026-12-07)

**Estado honesto:** NO compilado (sin red: Gradle, Maven y Fabric bloqueados; `gradlew` falla al descargar) y NADA probado dentro de Minecraft. Lo único ejecutado: pruebas de lógica pura (`FinaleSim` 102/102, `MapSim` 35/35) y verificación estática (`verificar_proyecto.py` 473/473).

## Conservado sin cambios (verificado leyendo el código)
Modelo y hitbox (`LeviathanLayout`, `LeviathanHitboxes`, `LeviathanPart`), aparición (`LeviathanIntro`), niebla, ataques de fases 1 y 2, mecánicas de fase 1, sistema y comportamiento de clones (`LeviathanClones`; clones sin daño/vida/barra propia: `hurtServer` con `real<=0` solo reacciona), transición 1→2 (60%), asalto al lomo (`LeviathanRide`). Único cambio en código existente de combate: lo mínimo para conectar las nuevas fases (listados abajo).

## Implementado (nuevo)
| Fase | Qué hace | Dónde |
|---|---|---|
| Transición 2→3 (30%) | Clones se retiran (`retire`, y `clear` a los 3 s: ninguno sobrevive); cámara presenta a la original (`IntroCamPayload` existente); ventana de 30 s (tras 5 s de presentación) para herir el ojo. **A) distancia:** cualquier proyectil de un jugador que impacte la cabeza. **B) cuerpo a cuerpo:** golpe a la cabeza estando en el aire (salto); en el suelo avisa "¡Salta!". Sin objetos especiales. Si nadie actúa → resolución asistida (nunca se traba). Ambas dan el mismo resultado. Impacto: cámara, rugido, partículas, reacción violenta (100 ticks). | `WhaleFinale` (EYE, EYE_HIT) |
| Fase 3 (30–20%) | Solo la original; textura sangrante (`leviathan_bloody.png`, ya existía) + partículas de sangre/humo en el ojo perdido; usa el combate agresivo de "stage 6" ya existente (pausas 60–110 ticks, ataque LOW, jinetes). Piso de vida 20% (antes 15% provisional). | `LeviathanEntity`, `LeviathanCombat`, `LeviathanRenderer` |
| Fase 4 (20–5%) | La ballena abre las fauces (cámara), se construye una cámara elipsoidal en el cielo (24×14×24, sin dimensión nueva) por cortes, los participantes son llevados dentro. **Mecánica:** 3 válvulas luminosas (5 golpes cada una) → exponen el núcleo → 24 golpes (cada uno baja la vida de 20% a exactamente 5%). Romper/colocar bloques está bloqueado; contracciones cada 15 s (aviso a los 13 s; hay que agacharse o recibir 4 de daño). Latido sonoro. Sin la mecánica no se avanza: atacar paredes no sirve. | `WhaleFinale` (ENTRY, INSIDE), `FinaleGeometry` |
| Cuña de Resonancia de Flugel | Fragmento de amatista con nombre y dato `mz_wedge` (sin registrar un ítem nuevo). Una copia por participante, se reentrega si la pierden, se purga de todos los inventarios (y del suelo) al colocarla y al entrar si el paso ya pasó. | `WhaleFinale` |
| Fase 5 (5–0%) | A 5% la ballena es inmune (stage 8). Los jugadores son expulsados a la base del árbol; clic derecho con la Cuña en la base (radio 8, una sola vez, aunque dos jugadores lo intenten) → QTE cooperativo de 5 rondas (saltar / agacharse / correr, 1,5 s de margen + 3 s de ventana; si falla se repite sin penalización, el reloj espera si no hay nadie) → `MapTreeFall.start` → mientras cae el árbol la vida baja de 5% a 0 → la ballena muere por la vía normal (`finaleKill`) → cámara de cierre. | `WhaleFinale`, `MapTreeFall` |
| Tocón permanente | La caída por capas ya no quita madera a Y ≤ 79 (raíces/base); las hojas sí a toda altura. Solo bloques del árbol dentro de su caja. | `MapTree.removeInFall`, `MapTreeFall` |

## Persistencia y multijugador
- Estado en `mzcheckpoint/whale_finale.txt` (escritura atómica, solo si cambió): paso, método del ojo, golpes de válvulas/núcleo, cuña, interior construido, participantes (≤16). Cada paso solo se entra desde su predecesor y una sola vez (`FinaleState.advance`); archivo corrupto/editado = NONE o valores acotados, nunca un paso posterior.
- Reinicio: cada paso se reanuda (la ventana del ojo/ENTRY/QTE reinician su temporizador; válvulas/núcleo/cuña se conservan; el interior se reconstruye de forma idempotente; la caída del árbol se reanuda y se re-reintenta si faltó).
- Corregido de paso un bloqueo real: una ballena guardada exactamente en un piso de vida (60/30/20%) nunca disparaba su transición (el daño se recorta a 0). Ahora `LeviathanCombat.tick` la dispara.
- Muerte/desconexión/Return by Death: el estado no depende de quién esté conectado; cada segundo un guardián reentra a los participantes al interior (INSIDE) y rescata a cualquiera que quede dentro de la cámara fuera de ese paso (checkpoints viejos incluidos). Los bloques del interior van por `BlockJournal.unrecorded` (la muerte no los revierte). No se modificó Return by Death.
- Servidor autoritativo: vida, fases, daño, invulnerabilidad y progreso. Cliente: cámara (`IntroCamPayload` existente), textura, partículas. Sin esperas bloqueantes (todo por ticks; construcción de 1 corte por tick).
- Chunks: la cámara fuerza sus chunks solo mientras se construye/desmonta y los libera (también en `SERVER_STOPPING`, porque se guardan con el mundo); `MapTreeFall` igual.
- Comandos solo admin: `/zeroleviathan finale estado|saltar`; `/zeromap arbol caer|estado`. Ninguna fase se activa por comando de jugadores.

## Limitaciones declaradas (no ocultar)
1. **No compilado.** APIs sin verificar contra 1.21.11 (ver COMPILAR_EN_PC.md): `AttackBlockCallback`/`UseBlockCallback` (retorno `InteractionResult`), `DataComponents.CUSTOM_DATA`/`CustomData.contains`, `ServerLevel#setChunkForced`, `Inventory#add`, `ServerPlayer#teleportTo(...)`, `DamageSource#getDirectEntity`.
2. El ojo es la **zona de cabeza** de la hitbox (no hay cubo de ojo en el modelo y no se tocó el modelo); la pérdida del ojo se muestra con textura sangrante + partículas, no con un modelo sin ojo.
3. La caída es **por capas** (colapso desde la copa), no una rotación; la "colisión con la ballena" es narrativa (la vida baja con la caída y la ballena queda sobre la copa), no física.
4. El QTE final usa entradas vanilla leídas en el servidor (salto/agacharse/sprint), no el sistema de teclas de `RidePackets`.
5. Sitio del interior: mapa → (270,250,-1230), dentro de la caja de la estatua ya limpiada; si encuentra un bloque ajeno (p. ej. estatua sin limpiar) se omite y el núcleo "cede solo" (se documenta en pantalla). Mundos sin mapa: sitio relativo al centro de Lifaus, no probado.
6. Sonidos: solo vanilla (no hay audios propios de la ballena).
7. En mundos sin mapa la caída del árbol usa `LifausService.beginFall/completeFall` (sin animación de capas).
8. Fases 1–2 ni sus ataques fueron modificados; el equilibrio de dificultad de fase 3 es el ya existente de "stage 6".

## Cuadro final
| | Implementado | Compilado | Probado automático | Probado en Minecraft |
|---|---|---|---|---|
| Máquina de estados/persistencia (`FinaleState`) | Sí | No | Sí (102 checks) | No |
| Geometría interior, tocón, reglas del árbol | Sí | No | Sí | No |
| Combate: transiciones 30/20%, recuperación de piso | Sí | No | No | No |
| Cinemática y ataque al ojo (A/B) | Sí | No | No | No |
| Interior (construcción, válvulas, núcleo, contracción) | Sí | No | Solo lógica pura | No |
| Cuña, QTE, caída, muerte de la ballena | Sí | No | Solo lógica pura | No |

---
## Corrección final de seguridad y persistencia (2026-12-08)
**1. Propiedad de los bloques del árbol.** El Gran Árbol del mapa NO se genera por código: viene ya construido en los archivos de región del mapa original (sin generador ni registro). El único registro fiable es el mapa original, así que se creó un **manifiesto**: `data/mzcheckpoint/great_tree.bin` (58 KB, zlib + SHA-256), generado por `tools/generar_manifiesto_arbol.py` desde las regiones originales. Contiene solo los bloques `oak_wood` / `oak_leaves` / `dark_oak_leaves` dentro de la caja **y conectados (26 vecinos) al tronco**: 44.848 de madera y 152.738 de hojas. Las 37 hojas sueltas del mapa original que no se pudieron demostrar conectadas NO entran (regla: si no se puede demostrar, se conserva). `MapTreeFall` ahora borra únicamente si la posición está en el manifiesto **y** el bloque actual tiene el material de ese conjunto (madera solo sobre el tocón, Y>79; hojas a toda altura). Si el manifiesto falta o está corrupto, la caída no arranca (o se detiene) sin borrar nada y la Ballena termina sola (error en el log). El material + la caja ya no se usan como prueba de propiedad (se eliminó `MapTree.removeInFall`).
**2. Persistencia segura.** Nuevo `FinaleStore`: antes de reemplazar `whale_finale.txt` se guarda el último estado válido como `whale_finale.bak` (escritura atómica, fsync, un principal corrupto nunca pisa un respaldo bueno); archivos v=2 con CRC-32 (uno truncado no pasa); los v=1 de la entrega anterior siguen siendo válidos. Carga estricta (sin recortar ni adivinar): principal válido → OK; sin ningún archivo → FRESH (un archivo solo existe si el final ya empezó); principal corrupto/ausente + respaldo válido → RECOVERED (mismo paso del respaldo, **no avanza**, se conserva el corrupto como `*.corrupt-N`); ambos inválidos → **MODO SEGURO**: no se inicia pelea, no se guarda ni borra nada, la Ballena es inmune desde stage 6, se saca a todos de la cámara y se loguea un error claro cada 10 min. Un admin lo resuelve con `/zeroleviathan finale recuperar <PASO>` (camina solo transiciones legales; INSIDE se restaura como ENTRY para reconstruir el interior). Además `tickExit` re‑otorga la Cuña de forma idempotente (una otorgación perdida ya no puede dejar el final sin Cuña).
**Auditoría final** (por código + pruebas, nada en Minecraft): sin bloques borrados fuera del árbol (prueba con madera/hojas ajenas, cofre, camino, lana, tronco, piedra); caída reanudable (prueba de reinicio desde la copa: idempotente); tocón entero tras la caída y tras un segundo recorrido; progreso de la Ballena no se pierde por corrupción (9 variantes de corrupción + respaldo); chunks forzados liberados al terminar, al detenerse y al arrancar sin caída (código, no probado); Cuña: una por jugador, `placeWedge` una sola vez (prueba), purga al colocar; transiciones de vida en límites exactos (recuperación de piso, código); sin cambios en los sistemas anteriores salvo los listados en CAMBIOS.md.
**No verificado:** compilación (sin red), todo lo que requiere Minecraft.

## Cinemáticas
Las escenas de cámara/sonido de las fases 1–5 están en INFORME_CINEMATICAS.md. Cambios de constantes en WhaleFinale: EYE_OPEN=300, EYE_TIMEOUT=900 (ventana de 30 s tras la escena), HIT_LEN=250, EXIT_LEN=120, FALL_MIN=420.

# Corrección integral (2026-12-08) — NO compilado, NO probado en Minecraft
Causas raíz: (1) la copa del árbol (Y69..207) contaba como suelo/techo: ataques cancelados por canSeeSky y la ballena forzada sobre Y207 -> `LeviathanArena`; (2) el unload del "stand-in" de clones llamaba a endFight: borraba clones, terminaba el encuentro y repetía la escena -> guard `isCine` + `begunFor`; (3) `guard()` expulsaba al jugador del interior en <1 s a un punto sobre ramas.
Cambios: LeviathanArena/ArenaMath (nuevos), WhaleAftermath (nuevo, clima/niebla), LeviathanCombat, LeviathanEntity, LeviathanRide (montar clones), LeviathanClones, LeviathanService, WhaleFinale (tronco, expulsión, comandos /zerowhale), SceneBuilder (ojo, tragar, expulsión, caída 12 tomas), SceneClient + CameraCinematicMixin, MapTreeFall.restore, LifausService/LifausData/LeviathanIntro (clima persistente, encounterOver).
Pruebas lógicas ejecutadas: ArenaSim 60049 OK, SceneSim 551694 OK. gradlew NO ejecutado (sin red).
Pendiente: Santuario (2.1-2.4), cadáver y árbol caído permanente (11.1), corte del estómago como escena propia (9.2), pruebas en juego.
