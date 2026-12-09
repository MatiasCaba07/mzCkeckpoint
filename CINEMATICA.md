# ZeroCheckpoint 2.0.0 - cinematica de muerte y reaparicion

Fases (todo en `com.mzcheckpoint.client.cinematic`, tiempos en `CinematicTiming`):

1. MEMORIAS 13,351 s - capturas reales al azar (`MemorySelector`, una sola seleccion al iniciar), look del video
   de referencia (`ReviveFilter`), cortes secos, curva de exposicion (`MemoryReel` + `CinematicTiming.envelope`).
   El video de referencia dura 4,04 s y se estira entero sobre los 13,351 s (que nunca cambian). Proporciones medidas:
   negro 6,2 % -> rampa oscura con dominante verde hasta ~31 % -> tramo medio verde hasta ~62 % (con un bache oscuro
   cerca del 45 %) -> meseta brillante con dominante calida (magenta / violeta / ambar) hasta ~84 % -> un ultimo plano
   que se hunde en negro. ~60 cortes de 1 a 3 fotogramas de referencia (1 fotograma = 0,138 s aqui).
2. ESPERA - negro hasta que el servidor confirma la restauracion y el jugador esta de vuelta (max 25 s).
3. ESCENA 6,4 s - modelo real del jugador en tercera persona (`CameraRig` + `CameraCinematicMixin`, que fuerza `detached`).
4. PARPADEO 1,8 s - cierre de parpados, cambio a primera persona con los ojos cerrados, apertura, control devuelto.

Cancelacion: la logica de Recap no se toco (ESC / shouldSkip -> `ReviveCinematic.cancel`). Cancelar nunca reproduce la escena final.
Toda salida pasa por `ReviveCinematic.release`: camara, HUD, controles, grabadora, texturas, hilo y estado de Recap.

Audio: el suspiro de Recap (`RecapSounds.tick`) solo se activa en el plano del rostro; el chime `death_chime` empieza
`CHIME_DELAY_S` despues. Ajustes en `CinematicTiming` / `ReviveAudio`.

## Checkpoints (servidor)

Historial de 10 checkpoints por jugador (autoguardado cada 60 s, `HISTORY_SIZE`). Una muerte normal vuelve al mas
reciente y no consume nada. Bucle de muertes (10 muertes en 3 min, `DeathLog`): el mas reciente es una trampa, se
descarta y se vuelve UNO mas atras; cada bucle nuevo retrocede otro paso, hasta quedar el mas antiguo, que nunca se
descarta. El historial no se vacia nunca (`CheckpointPolicy`). Los checkpoints viven en memoria: se descartan al
cerrar el mundo (`ServerLifecycleEvents`) y se crea uno nuevo al entrar.

Pruebas sin Minecraft: `tools/` (ver `CAMBIOS.md`).


## Colgante de cristal (requisito del Jardin)
Sin el colgante `mzcheckpoint:garden_pendant` (en cualquier parte del inventario) el Jardin no se abre: aviso en la barra de acciones. No se consume. Receta: SLS/S S/ D (string, lapis, diamante) y pestana Herramientas. En la cinematica, fase GLOW (2.2 s, solo cliente): el colgante sube, pulsa y estalla en luz azul; luego el flash lleva a la caida/desmayo. Sin compilar: probar con gradlew build.


## Sala del Colgante (reemplaza el portal)
El nicho del portal ya no existe. Al fondo del salon (lz -17..-10) hay una sala oscura de pizarra: puerta con runas en lz -9, 4 pilares con banda de runas, suelo con incrustaciones y vano trasero enmarcado. Apagada para todos; con el colgante y siendo digno (realm), al entrar se enciende en 4 pasos (bloques chamber_rune / chamber_floor, GLOW 0-3), luego arranca la cinematica (colgante brilla -> desmayo). El atril paso a (0,-5). SanctuaryPlan.VERSION=3: el santuario se reconstruye solo. StructureSim: 29/0.
