# Integración de todas las ramas en `main`

Fecha: 26-dic-2026. Rama temporal de integración: `integracion/todas-las-ramas` (parte del `main` anterior, `99dcb09`).

## 1. Auditoría (estado de partida)

`main` tenía solo 2 commits (`82cf2fb` estructuras de REZERO MAP y `99dcb09` CLAUDE.md) y es **ancestro común** de todas las ramas: ninguna rama tiene nada «detrás» de `main`; todas están por delante. No hubo que decidir entre versiones: la integración suma commits sobre un historial común.

| Rama | Commits sobre `main` | Aporta (exclusivo respecto del tronco) |
|---|---|---|
| `feature/jardin-cinematicas` | 75 | Es **ancestro** de todas las demás: ya incluida. |
| `feature/worldgen-regiones` | 200 | Tronco: regiones/worldgen, Jardín y su ceremonia del té (voces, subtítulos, menú de diálogo), Ballena Blanca (combate, Cuña/Cuna de Resonancia, árbol de Flugel), Return by Death, checkpoints, recuerdos, Culto de la Bruja, Mabeasts, Lifaus, Santuario, etc. |
| `feature/motor-cinematico` | +9 sobre el tronco | Motor cinematográfico (`direct/`, `client/direct/`), `/zerocine`, ocultar HUD/mano/bloquear controles, A/B de cámara del Jardín y la Ballena, `MOTOR_CINEMATICO.md`. |
| `feature/montanas-continuas` | +1 | `MountainSlope`: laderas cortadas por el recorte continúan fuera de la construcción (`RegionLayout`, `RegionTerrain`). |
| `feature/hahueuh` | +2 | Port del sistema de poderes y **Guiltywhip** (látigo, gancho, mobs armados), `PlayerStateRegistry`, enganche aislado en `Rewind`. |
| `feature/video-jardin` | +2 | Prototipo de vídeo del Jardín: `/zerovideo`, 48 fotogramas a 24 FPS (`VIDEO_JARDIN.md`). No cambia la entrada actual. |
| `priestella` | +20 | Capital Priestella (P0–P7: terreno, canales, esclusa, edificios, palacio, Compañía Muse), integración con el modpack (BWG, configuración), niebla de Lifaus sobre Sodium. |
| `test/video-jardin-cliente` | +5 | **No integrada** a propósito (ver §4). |

Backups previos de todas las ramas y de `main`: `backup/integracion-main-<rama>-<sha>` (9 ramas), además de los backups que ya existían.

## 2. Orden de integración y conflictos

Orden: `worldgen-regiones` (avance directo) → `motor-cinematico` → `montanas-continuas` → `hahueuh` → `video-jardin` → `priestella`. Ninguna entrada se eliminó ni se simplificó.

Conflictos de texto encontrados (solo 2 archivos):
- `CAMBIOS.md` (en 4 de las fusiones): es un registro de cambios al final del archivo; se **conservaron ambas partes** de cada conflicto.
- `src/main/resources/mzcheckpoint.mixins.json`: `motor-cinematico` agregaba `DirectorCameraMixin`, `DirectorFovMixin`, `DirectorHandMixin` y `video-jardin` agregaba `GardenVideoCameraMixin`, `GardenVideoCaptureMixin`, en el mismo lugar de la lista. Se conservaron **los cinco**.

Fusiones automáticas sin conflicto en archivos compartidos: `fabric.mod.json` (puntos de entrada de `hahueuh`, `video-jardin` y `priestella`), `sounds.json`, `lang/en_us.json`, `lang/es_es.json`, `build.yml`, clases de `worldgen/` tocadas por `montanas-continuas` y `priestella`.

## 3. Verificación realizada (sin juego)

- Todas las clases de `fabric.mod.json` (main y client) y todos los mixins de `mzcheckpoint.mixins.json` existen; no hay duplicados en esas listas.
- Todos los JSON de recursos son válidos y no tienen claves duplicadas.
- Registros de worldgen con ids distintos (`overworld`, `overworld_regions`, `priestella_proto`, `petelgeuse_slice`, `region_slice`, `priestella_terrain`).
- Pruebas puras: `python3 tools/run_pure_tests.py` → 55/57 OK; los 2 fallos son los **heredados** (WhaleSounds `MUSIC_*`, `CHARGE_ROAR`, `HOWL`, de la rama de la Ballena) y 0 fallos nuevos. `verificar_proyecto.py`: 910 correctas, 2 fallos (los mismos).
- Compilación: solo es posible en GitHub Actions (resultado en el reporte final del commit de integración).

**No se probó dentro de Minecraft.** Nada de lo anterior afirma que funcione en el juego.

## 4. Decisiones y puntos a vigilar

- `test/video-jardin-cliente` queda sin integrar: sus propios commits dicen «PRUEBA … (no fusionar)»; agrega un cliente de pruebas (`videotest.yml`, `src/gametest`, cambios en `build.gradle`) que no es contenido del mod. Su único código de producto (`17890ac`, prototipo de vídeo) **ya está** vía `video-jardin`. La rama sigue intacta.
- Dos ganchos de cámara conviven: el del motor (`DirectorCameraMixin`, activo solo con una escena del motor o `/zerocine`) y el del prototipo de vídeo (`GardenVideoCameraMixin`, activo solo con `/zerovideo`). Si se usan a la vez habría que revisar la prioridad; no se probó.
- Las cámaras del motor para el Jardín y la Ballena son **opt-in** (`/zerocine jardin motor`, `/zerocine ballena motor`); por defecto sigue la cámara clásica.
- Las restricciones del proyecto se mantienen: no se tocó `REZERO MAP`; la Ballena Blanca viene tal cual de `worldgen-regiones`.
- Ramas originales intactas; no se borró ninguna ni se usó `--force`.
