# M3 — Mabeasts, ecosistema y cristales (parte 1: maldición del Wolgarm, cristales, Rewind)

Estado: **escrito, NO compilado con Gradle (solo CI), NO probado en Minecraft.** Pruebas puras: `CurseSim` 26/26.

## Canon vs adaptación
| Elemento | Canon confirmado | Adaptación (no canon) |
|---|---|---|
| Maldición | El Wolgarm maldice por contacto y se alimenta del maná de la víctima a través de la maldición; se activa cuando el Wolgarm repone su maná (~medio día). Maldiciones "entrelazadas" no se deshacen: solo matando a los lanzadores. | "Medio día" = 12 000 ticks (medio día de Minecraft). Una maldición por lanzador y jugador, tope 8. El drenaje es daño mágico periódico + Debilidad/Hambre (cada 10 s). Un lanzador no visto 3 días con la maldición activa se da por perdido y la rompe (evita un bloqueo sin salida). |
| Return by Death | Vuelve a antes del mordisco: la maldición no existe. | Se borran las lanzadas después del checkpoint y se vuelven a ligar las rotas después de él (el Rewind recrea al lobo). |
| Aullido | — | El lanzador aúllase de lejos (1/3 de los drenajes, <96 bloques) para que el jugador pueda rastrearlo. |
| Despawn | — | Un Wolgarm con maldiciones ligadas no desaparece, para que se lo pueda encontrar y matar. |

Corrección a la auditoría: la Rata Alada Negra y el Wagpig **sí** son mabestias canónicas (la afirmación contraria de la auditoría era errónea). Sus conductas no están detalladas en las fuentes: cualquier comportamiento que se les dé es adaptación. Tampoco es canon que el Wolgarm sea nocturno.
El diseño de activación cambió respecto a mi propuesta anterior ("noche + cercanía") al canon: medio día después del mordisco, mientras el lanzador vive.
No se implementa "morir dormido" ni el desvío de Beatrice (no hay NPCs).

## Cambios
- `mabeast/CurseBook` (lógica pura), `mabeast/CurseService` (tick, drenaje, guardado `<mundo>/mzcheckpoint/curses.zwc`, `/zerocurse status|clear` solo admin; suspendida en creativo/espectador y en el Jardín), cableado en `Wolgarm` (mordisco, muerte, `casterSeen`, sin despawn de lanzadores) e `init` desde `MabeastEntities`. Se reemplaza el efecto Hambre del mordisco por la maldición.
- `Rewind`: ahora `public`; gancho `Listener` (se avisa al restaurar con jugador y tiempo del checkpoint); interfaz `RewindAware` para guardar/restaurar estado propio de un mob (Wolgarm: líder/manada/retirada; Wagpig: hogar). Los guardados antiguos no se ven afectados.
- Cristales: `PackHunt.trySpawn` respeta perímetros protegidos; `EcosystemService.place()` rechaza colocaciones dentro de zona protegida (margen 2) y los eventos de sitio usan margen 12.
- `Wagpig` ahora persiste su hogar en NBT.

## Pendiente de M3 (no hecho)
Reacciones de especies al olor (Wolgarm atraído [canon]; Rata centinela y Wagpig territorial [adaptaciones]), simulación abstracta de actividad lejana, ciclo día/noche y caza como adaptaciones documentadas, repartir `spawnCave` en ticks.

## Parte 2 (2026-12-11)
- Las reacciones de especies al olor ya existian en el codigo (Wolgarm: deteccion 14-50 bloques y rastreo desde nivel 3 [canon: los mabestias perciben el miasma]; Rata: curiosidad desde nivel 2; Wagpig: aviso territorial a 7 bloques). No se reescribieron.
- Nuevo (ADAPTACION, no canon): la Rata Alada Negra que ve a un jugador con olor nivel >= 3 atrae hacia el a los Wolgarm ociosos a <= 32 bloques (solo los hace caminar; cazar sigue exigiendo que la manada lo note). `MabeastRules.ratAlarmRadius`, prueba en `MabeastSim`.
- Sin hacer y que requiere tu decision (mecanica importante): simulacion abstracta de actividad lejana del ecosistema (contadores de poblacion/hambre por sitio que se materializan al acercarse), ciclo dia/noche de los Wolgarm (NO canon) y caza de animales. `spawnCave` por ticks queda tambien pendiente.

## Parte 3: retirada del ecosistema antiguo (2026-12-11, orden del usuario: "no usar sistemas antiguos, todo fiel a Re:Zero")
- **Apagado por defecto (no borrado):** el ecosistema construido (guaridas/cuevas de Wolgarm, nidos de rata, territorios de Wagpig) y su director de eventos por jugador (`EcosystemService.tick`). Era invencion del mod: el canon no describe guaridas construidas ni eventos programados de mabestias. Se reactiva con `legacyEcosystem=true` en `config/mzcheckpoint-ecosystem.properties`. Los sitios ya construidos en mundos existentes no se tocan. Los comandos `/zeroeco` y `/zeronido` siguen siendo herramientas de admin.
- **Lo que queda activo:** aparicion natural por bioma (bosques, taiga), manadas, maldicion canonica, olor de la Bruja, cristales (el pueblo protegido por barrera es canon).
- **Limite honesto:** el canon casi no describe la conducta de la Rata Alada Negra ni del Wagpig, ni la ecologia de los mabestias; "100 % fiel" solo es verificable para lo confirmado (ver tabla de la parte 1). Lo no confirmado queda marcado como adaptacion.
- Sin compilar en Gradle ni probar en juego.

## Parte 4: ojos rojos emisivos (acabado visual)
Canon: el Wolgarm y la Rata Alada Negra tienen ojos rojos. Nueva capa `client/mabeast/MabeastEyesLayer` los dibuja a brillo máximo (se ven en la oscuridad) con una respiracion muy lenta del brillo, sin parpadeo. Texturas `wolgarm_eyes.png` (12 px) y `black_winged_rat_eyes.png` (2 px: los ojos de la rata son diminutos en la textura base, el brillo sera pequeno), generadas por `tools/generar_ojos_mabestias.py` a partir de la textura base (no se modifica). Wagpig sin capa (no hay ojos rojos canonicos). Sin compilar en Gradle ni validar en juego.

## Parte 5: animacion (acabado AAA, solo cliente)
`MabeastModel.setupAnim`: Wolgarm con trote y **galope** (pares de patas en fase, columna que se flexiona), rodillas que se pliegan, cola con ondulacion retardada por tramos, melena que respira, mandibula que **se abre en el ataque** con cabeza hacia adelante, orejas pegadas al morder y barrido de cabeza al estar quieto; Wagpig con balanceo pesado, rodillas, embestida de cabeza al atacar y cola/melena; Rata con puntas de ala retrasadas, patas recogidas en vuelo y cola en tres tramos. Basado en `attackTime` y la velocidad de caminata del estado de render. Sin compilar con este cambio en Gradle ni validar en juego.
