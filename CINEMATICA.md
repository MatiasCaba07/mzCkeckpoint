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

## Entrada al Jardín: "El pecho se hunde" (~49 s, cuatro planos con corte al latido)
Canon (wikis de Re:Zero): Subaru se desmaya, le hunden el pecho y despierta sentado en una silla blanca frente a Echidna.
Adaptaciones (no canon): todo lo visual, el colgante que late, el destello de cada corte, la luz que cubre la pantalla y el iris. Sin texto en pantalla.
1. 0–6 s CONFUSIÓN: grúa baja y lenta detrás del hombro; el mundo calla, un zumbido grave, el color se va; la viñeta respira.
2. 6–12 s MIEDO: corte (destello frío) a primer plano del pecho desde el frente; el colgante despierta y late, lento y luego más rápido; empieza a doblarse.
3. 12–18 s VÉRTIGO: corte a un plano alto sobre el hombro mirando el piso; la vista se bambolea cada vez más; respiración corta; los latidos se aceleran.
4. 18–32 s una sola toma: órbita lenta casi congelada mientras la luz se junta hacia adentro; a los 25,2 s el golpe (el pecho se hunde, silencio); la cámara cae con el cuerpo al piso mirando una columna de luz; un disco nace del pecho y cubre todo (sin negro).
5. El servidor traslada y sienta al jugador en su silla mientras la pantalla está en luz.
6. 8 s sentado en primera persona: un iris se abre sobre el Jardín, la cabeza se levanta despacio, la vista se acerca ~0,7 bloques a la cara de Echidna y vuelve; vapor, pétalos y tintineo. Termina en la vista exacta del asiento; empieza el saludo.
Barras de cine al entrar y salir de la escena. El colgante se ve en la mano. Tiempos en `cinematic/GardenEntryTimeline`; cliente `GardenIntroClient`.

## Salida del Jardín: "El precio saldado" (~34 s, tres planos; silla agachado o `/zerogarden leave`)
Canon (novela, arco 4 cap. 48): Echidna cobra su "precio", lo declara saldado y hace una reverencia; él la devuelve; una luz
blanca llena la sala y despierta en el piso frío. Adaptaciones: no se quita nada del inventario (el gesto es solo visual) y el
jugador despierta en la sala del Santuario (mismo destino de antes).
1. 0–10 s plano A, tu asiento: casi quieto, empuje lento hacia su cara, deja la taza (1 s), silencio, zumbido, su mirada.
2. 10–17 s plano B (corte con destello): vista amplia de lado a través de la mesa, tu cuerpo sentado y ella; se inclina y extiende la mano hacia tu pecho (10,2 s); la cámara se desplaza despacio.
3. 17–26 s plano C (corte): de vuelta a tu asiento, más cerca; ella se reacomoda y hace la reverencia (19 s), su silla se retira, tu cámara responde con una pequeña reverencia; desde 22 s una luz nace en la mesa y llena todo.
4. Blanco total → teletransporte (sin negro).
5. 7 s a ras del piso frío con bruma, tos, frío; tras un largo momento el jugador se levanta; termina en la pose normal exacta.
Tiempos en `cinematic/GardenExitTimeline`; cliente `GardenExitClient`; gestos y silla en `GardenIntro#directExit`.
Si otro jugador está en la ceremonia, Echidna no hace los gestos de salida. Las partículas y la cámara son locales de cada jugador.

## Recursos
Sonidos `sounds/cine/*.ogg` y texturas `textures/cinematic/*` son originales:
`python3 tools/generar_cinematicas_assets.py`. Tiempos en `RbdTimeline`, `GardenEntryTimeline` y `GardenExitTimeline`.

## Checkpoints (sin cambios)
Historial de 10 por jugador (autoguardado cada 60 s). Una muerte normal vuelve al más reciente; en bucle de muertes
se descarta y se vuelve uno más atrás. Viven en memoria.
