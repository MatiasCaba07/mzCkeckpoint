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

## Entrada al Jardín
Sala del Colgante → silencio y polvo suspendido → colgante → desmayo → negro y tintineo de taza → ojos sobre el
pasto → de pie → la cámara se aleja y muestra la colina, la sombrilla y a Echidna → control y saludo.

## Salida del Jardín (silla agachado o `/zerogarden leave`)
Viento y pétalos, la cámara se eleva, blanco desde los bordes → teletransporte (mismo destino de antes) → ojos que
se abren en la sala, runas apagándose. La sala no vuelve a responder hasta que salgas de ella.

## Recursos
Sonidos `sounds/cine/*.ogg` y texturas `textures/cinematic/*` son originales:
`python3 tools/generar_cinematicas_assets.py`. Tiempos en `RbdTimeline` y `GardenIntroTimeline`.

## Checkpoints (sin cambios)
Historial de 10 por jugador (autoguardado cada 60 s). Una muerte normal vuelve al más reciente; en bucle de muertes
se descarta y se vuelve uno más atrás. Viven en memoria.
