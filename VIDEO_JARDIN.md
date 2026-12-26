# Video de entrada al Jardín: prototipo de 48 fotogramas

No cambia la entrada actual al Jardín. Es un comando de cliente aparte, dentro del Jardín y cerca de Echidna:

| Comando | Qué hace |
|---|---|
| `/zerovideo` | Filma 48 fotogramas al ritmo de 24 FPS (el mundo se mueve a velocidad real) y los reproduce |
| `/zerovideo rapido` | Filma un fotograma por imagen dibujada |
| `/zerovideo repetir` | Reproduce otra vez el último |
| `/zerovideo borrar` | Libera la memoria |

Cada filmación deja `zerovideo/<fecha>/` en la carpeta del juego: `f000.png` a `f047.png` e `informe.txt`.
Para armar un MP4: `ffmpeg -framerate 24 -i f%03d.png -c:v libx264 -pix_fmt yuv420p video.mp4`

## Archivos
Nuevos: `client/video/GardenVideoClient`, `cinematic/VideoShot` (+ `VideoShotSim`), `mixin/GardenVideoCameraMixin`,
`mixin/GardenVideoCaptureMixin`. Modificados: una línea en `fabric.mod.json` y dos en `mzcheckpoint.mixins.json`.

## Probado (23-dic-2026)
Cliente real 1.21.11 en GitHub Actions (render por software, 854x480, skin por defecto), rama `test/video-jardin-cliente`:

| Medida | A 24 FPS | Rápido |
|---|---|---|
| Generación total | 2,28 a 2,38 s | 1,10 s |
| Fotogramas en memoria (sin comprimir) | 75,1 MB | 75,1 MB |
| Aumento de heap de Java | 11 a 23 MB | 11 MB |
| Los 48 en JPEG (solo medición) | 2,6 MB | 2,6 MB |

Reproducción: 2,01 s; 47 o 48 de 48 fotogramas mostrados.

## Sin probar
Skin propia, modelo slim, capa, armadura, otras resoluciones, mods de skins o shaders, cancelaciones,
dos jugadores y filmación estando sentado.
