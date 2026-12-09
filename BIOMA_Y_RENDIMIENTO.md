# BIOMA_Y_RENDIMIENTO.md (2026-12-04)
**Estado: código + pruebas puras. NO compilado con Gradle ni probado en Minecraft** (aquí no hay jars de Minecraft). Copia de seguridad previa: carpeta `backup_ZeroCheckpoint` (no incluida en el ZIP).

## Error de compilación corregido
`LeviathanPart.hurtServer`: `isInvulnerableTo(ServerLevel,DamageSource)` no existe en 1.21.11 → `isInvulnerable()`.

## Sistema antiguo eliminado
- `LifausService`: generación del Gran Árbol (`buildUnit`), pradera (`dressChunk`), arena (`dressArena`), `preflight`, listas `treeUnits/meadowChunks/arenaChunks`, modelo del árbol en memoria, `/zerotree info|status|reset|tp`.
- Clases borradas: `LifausMeadow`, `LifausArena`; pruebas `LifausSim`, `LifausFixSim` (probaban lo borrado).
- **Conservado a propósito** (no borrar datos/mundos): `GreatTreeModel` y `LifausBlocks` (bloques registrados que pueden existir en mundos), `LifausData` (formato de `lifaus.zlf`, estado INTACT/FALLEN, `fallen.flag`), `LifausTerrain`, `LifausSite`, niebla (`LifausFog*`, mixin). El combate no dependía del árbol (ninguna clase fuera de `lifaus` lo usaba).

## Archivos modificados
`lifaus/LifausService` (reescrito en gran parte), `leviathan/LeviathanPart`, `LeviathanEntity`, `LeviathanEntities`, `LeviathanService`; docs.

## Cómo se genera el bioma
Sitio único por mundo (`LifausSite`, cualquier área seca ~400x400, **no depende de Plains**), guardado en `<mundo>/mzcheckpoint/lifaus/lifaus.zlf`. Cada chunk del cuadrado (+32 de falda) se nivela y se pinta con `mzcheckpoint:bruma_de_la_corona` UNA vez (progreso guardado), solo si está cargado y hay un jugador a ≤256 bloques. El bioma es solo del encuentro: no está en ningún bioma source natural, por eso `/locate biome` no lo encuentra hasta que se pinta; usar el comando.

## Comandos (admin)
- `/zerocheckpoint biome info`: bioma (y si está registrado), centro guardado, estado (chunks preparados/total), niebla.
- `/zerocheckpoint biome tp`: si no hay centro, busca (acotado, máx. 90 s); luego prepara los 5x5 chunks del centro **uno por tick**, comprueba que el centro pertenece al bioma y teletransporta. Si falla, mensaje claro.
- `/zerocheckpoint biome fog start <jugadores> | stop [jugadores] | list | density <0-100>` (antes `/zerotree encounter ...`).

## Causa del lag (hallazgos por lectura de código; NO medidos con Spark)
1. `LifausService.tick/work` recorría cada 2 ticks y por cada jugador las listas completas (≈800 chunks + miles de unidades de árbol/pradera/arena) incluso con todo terminado → coste permanente. Ahora hay una lista pendiente que se vacía y entonces no cuesta nada; una pasada por tick (cada 4), no por jugador.
2. La búsqueda de sitio gastaba 8 ms cada 2 ticks (~16 % del tick) hasta hallar uno. Ahora 3 ms cada 10 ticks (8 ms por tick solo mientras un `tp` espera).
3. Las 22 partes de hitbox se movían cada tick con `updateInterval(1)` → ahora cada 2 ticks, `updateInterval(2)`, rango de seguimiento 16.
4. Tras morir la ballena, `syncParts` recreaba partes cada tick durante la animación de muerte (se borraban al siguiente). Ahora no se crea ninguna si está muerta/eliminada.
5. `levelChunk` puede tardar decenas de ms por chunk (un chunk por pasada); si quedan picos, es la nivelación (ver abajo).

## Limpieza al morir el Leviathan
`ServerLivingEntityEvents.AFTER_DEATH` y `ServerEntityEvents.ENTITY_UNLOAD` → `discardParts()` (partes eliminadas y referencia al dueño soltada) + `LifausService.endEncounter()` (niebla off para todos, densidad por defecto). Clones: aún no existen (Etapa 5); añadir a `LeviathanService.endFight`. No hay efectos temporales ni tareas del combate registrados todavía.

## Pruebas
Ejecutadas (puras): LifausTerrainSim 19, LifausPlainsSim 25, LeviathanHitboxSim 37, LeviathanSim 2695 OK; análisis de sintaxis con javac sin errores de sintaxis. **No ejecutadas:** `gradlew clean build`, registro del bioma en juego, ambos comandos, persistencia tras reiniciar, borrado de partes, niebla, tareas.

## Pendiente / cómo medir con Spark
Compilar y corregir símbolos de APIs sin verificar (ver Javadoc de `LifausService`). Perfil: `/spark profiler start --timeout 120`, jugar cerca del bioma y del Leviathan, `/spark profiler stop`; buscar `LifausService.tick/levelChunk/applyBiome` y `LeviathanEntity.syncParts`. No se añadió instrumentación propia. Si el lag persiste: reducir `BUDGET_NANOS` o trocear `levelChunk` por mitades.
