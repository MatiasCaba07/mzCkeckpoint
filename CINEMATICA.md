# Cinemáticas: Return by Death y Jardín

Requieren el mod en cliente y servidor. Un cliente sin el mod ve la muerte, la entrada y la salida normales.

## Return by Death (`cinematic/`, `client/cinematic/ReviveCinematic`)
El servidor avisa al morir (solo si hay checkpoint y el mundo no es extremo). La restauración no cambió.

| Nivel | Cuándo | Duración aprox. |
|---|---|---|
| Corto | cualquier muerte | ~1 s, control apenas reaparecés |
| Completo | tras 5 min sin morir (y la primera muerte) | 10,7 s |
| Bucle | 10 muertes en 3 min | 16 s |

**Audio original del mod:** corto `death_sfx` al reaparecer; completo `death_chime` al reaparecer; bucle `loop_break`
durante la animación y `death_chime` al reaparecer.

Corto: solo un parpadeo (los ojos se cierran, reaparecés y se abren), sin sangre ni efectos. En las versiones completa y bucle, manos y miasma siguen visibles durante los recuerdos.
Completo y bucle: silencio, color que se va, miasma y manos de la Bruja (3 o 7 brazos animados) → recuerdos oscuros
(en bucle, al revés) → negro hasta que el servidor restaura → regreso sin rebobinado. La causa cambia el inicio:
caída, ahogo, fuego o enemigo (las manos entran desde su lado). El respawn es automático. ESC salta.
Protección de daño mientras dura (con límite de tiempo). Con Respawn Recap instalado, su repetición se cierra.
La disposición en pantalla está en `cinematic/ShadowFx`; vista previa sin juego: `tools/.../ShadowPreview`.

## Entrada al Jardín: "El pecho se hunde" (rediseño completo, ~14 s)
Canon (wikis de Re:Zero): Subaru se desmaya, le hunden el pecho y despierta sentado en una silla blanca frente a Echidna.
Adaptaciones (no canon): todo lo visual, el colgante que late, la luz que cubre la pantalla y el iris.
1. 0–2,6 s tercera persona por encima del hombro, silencio, respiración y pulso.
2. 2,6–5,2 s la cámara rodea al jugador hasta el pecho; el colgante late cada vez más rápido; el jugador se agacha y baja la cabeza.
3. 5,2–7,6 s la cámara cae con el cuerpo al piso mirando una columna de luz; un disco de luz nace del pecho y cubre todo (sin negro).
4. El servidor traslada y sienta al jugador en su silla mientras la pantalla está en luz.
5. 6 s en primera persona sentado: un iris se abre desde el centro sobre el Jardín, la cabeza se levanta, entra el viento y el tintineo de porcelana. Termina en la vista exacta del asiento; empieza el saludo de Echidna.
Tiempos en `cinematic/GardenEntryTimeline`; cliente `GardenIntroClient`.

## Salida del Jardín: "El precio saldado" (~13 s; silla agachado o `/zerogarden leave`)
Canon (novela, arco 4 cap. 48): Echidna cobra su "precio", lo declara saldado y hace una reverencia; él la devuelve; una luz
blanca llena la sala y despierta en el piso frío. Adaptaciones: no se quita nada del inventario (el gesto es solo visual) y el
jugador despierta en la sala del Santuario (mismo destino de antes).
1. 0–9 s primera persona fija, sentado, mirando a Echidna: deja la taza, se inclina y extiende la mano hacia tu pecho, se reacomoda y hace una reverencia (animaciones nuevas `G_REACH` y `G_CURTSY` de su modelo); tu cámara responde con una pequeña reverencia; desde 7 s una luz nace en la mesa.
2. Blanco total → teletransporte (sin negro).
3. 3,4 s a ras del piso frío con bruma y tos; el jugador se levanta; termina en la pose normal exacta.
Tiempos en `cinematic/GardenExitTimeline`; cliente `GardenExitClient`; gestos del servidor en `GardenIntro#directExit`.
Si otro jugador está en la ceremonia, Echidna no hace los gestos de salida. Las partículas y la cámara son locales de cada jugador.

## Recursos
Sonidos `sounds/cine/*.ogg` y texturas `textures/cinematic/*` son originales:
`python3 tools/generar_cinematicas_assets.py`. Tiempos en `RbdTimeline`, `GardenEntryTimeline` y `GardenExitTimeline`.

## Checkpoints (sin cambios)
Historial de 10 por jugador (autoguardado cada 60 s). Una muerte normal vuelve al más reciente; en bucle de muertes
se descarta y se vuelve uno más atrás. Viven en memoria.
