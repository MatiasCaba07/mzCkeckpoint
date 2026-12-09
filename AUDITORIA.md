# Etapa 1 - Auditoria de ZeroCheckpoint 2.0.0

## Estado de partida (lo que existe y NO se toca)
| Sistema | Donde | Notas |
|---|---|---|
| Checkpoints | `ZeroCheckpoint`, `CheckpointPolicy`, `DeathLog`, `Rewind`, `BlockJournal` | Historial de 10 por jugador en memoria, autoguardado 60 s, bucle de muertes (10 en 3 min) retrocede un checkpoint. Se descartan al cerrar el mundo. |
| Return by Death | La muerte real + `AFTER_RESPAWN` -> `restore()` | Se teletransporta y se revierten bloques/mobs/items/hora/clima. |
| Cinematica | `client/cinematic/*`, `ReviveFilter`, `MemoryFrameRecorder` + 8 mixins | MEMORIAS 13,351 s -> ESPERA -> ESCENA 6,4 s -> PARPADEO 1,8 s. Cancelacion y `release()` unificados. |
| Compat Respawn Recap | `compat/*`, `RecapBridge`, mixins `Recap*` | Accessors y mixins sobre clases de Recap. |
| Red | `RestoreDonePayload` (S2C) | Unico paquete actual. |

## Lo que NO existe todavia
Memorias persistentes, ciclos como registro, Bruja/olor, Pereza, divergencias, NPC, Santuario, configuracion, progresion, eventos. No hay sistema de NPC propio ni configuracion; no hay persistencia en disco de nada (los checkpoints viven en RAM por diseno).

## Hallazgos
1. `build.gradle` exige `libs/respawnrecap-fabric-1.2.1-1.21.11.jar` y `libs/mzcheckpoint-1.4.0-classes.jar`, **que no vienen en el ZIP**. Sin ellos no compila.
2. `src/main/resources/com/mzcheckpoint/*.class` son clases precompiladas (WorldRewind, StateRewind, SfxPlayer, ClientPolicy, ReplayGuard, ZeroCheckpointClient) metidas como *recursos*. `fabric.mod.json` registra `ZeroCheckpointClient` y `ReplayGuard` como entrypoints cliente: funcionan por estar dentro del JAR, pero no hay su codigo fuente. No se tocaron.
3. Los checkpoints se reinician al cerrar el mundo; los ciclos/memorias (nuevo) se guardan **por mundo y jugador** y si persisten.
4. El estado del servidor se limpia en `SERVER_STARTING/STOPPED` (patron que el sistema nuevo copia).

## Decision de arquitectura
El sistema nuevo **solo escucha** los mismos eventos de Fabric; no modifica `ZeroCheckpoint.java`, ni la cinematica, ni los mixins, ni Recap. Si falla, captura y registra la excepcion y los checkpoints siguen igual.

## Entorno de esta entrega
Sin acceso de red a `maven.fabricmc.net` / Mojang, asi que **no se pudo compilar contra Minecraft ni generar JAR**. Lo puro Java se compila y prueba aqui.
