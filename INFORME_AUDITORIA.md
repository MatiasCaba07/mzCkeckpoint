# INFORME_AUDITORIA.md — ZeroCheckpoint 2.0.0 (2026-12-07)

**Resumen honesto:** NO se pudo compilar (`gradlew` no puede descargar Gradle 9.9.3 ni Minecraft/Fabric: sin red) y NADA fue probado dentro de Minecraft. Todo lo de abajo es verificación estática y pruebas de lógica pura en Java/Python.

## 1. Método
- Trabajo sobre `ZeroCheckpoint_optimizado.zip`. Respaldo original: `BACKUP_ZeroCheckpoint_original_2.0.0.zip`.
- Verificación estática: imports internos resueltos, nombres de tipos (script aproximado: solo falsos positivos), llaves/paréntesis balanceados, entrypoints y mixins existentes, sounds.json ↔ .ogg, lang en_us/es_es con las mismas claves, JSON válido (`tools/verificar_proyecto.py`: **469 correctas, 0 fallos**).
- Pruebas de lógica pura (`MapSim`, 35 comprobaciones: **35 ok, 0 fallos**), incl. instalador real con paquete de prueba y rechazo de reinstalación. Códec NBT: `level.dat` real leído y reescrito byte a byte idéntico (233105 = 233105).

## 2. Errores / riesgos encontrados y corregidos en esta pasada
| # | Hallazgo | Corrección |
|---|---|---|
| 1 | `MapCleanup` borraba TODO bloque no-aire (salvo madera/hojas del árbol) en la caja de la estatua: demasiado amplio | Lista blanca de los 27 ids medidos en el mapa real (lana blanca/rosa/roja/gris/amarilla/negra, terracota roja, cuarzo, vidrios, antorchas, etc.). Aire, hojas de roble (copa del árbol) y cualquier otro bloque quedan intactos. Respaldo previo + progreso persistente siguen igual. |
| 2 | `MapTreeFall` cargaba/descargaba hasta 81 chunks por capa | `setChunkForced` durante la caída; se libera al terminar y al arrancar si no hay caída pendiente (reanudación tras reinicio también las fuerza) |
| 3 | `TombDoor.shownSealed` no se limpiaba al desconectarse | Limpieza en `ServerPlayConnectionEvents.DISCONNECT` (el cliente olvida los bloques fantasma al reconectar; así se reenvía el estado) |
| 4 | `build.gradle` exigía `libs/*.jar` que NO está en el ZIP (rompería el build) y ningún fuente los importa | `compileOnly` solo si el archivo existe |
| 5 | NPE al entrar (`getServer()` nulo en `requires`) | Ya corregido antes (RezeroMap/Cult/Ecosystem null-safe, hooks con try/catch). Sin verificar en juego |

## 3. Hallazgos documentados sin cambiar
- `com.mzcheckpoint.client.ZeroCheckpointClient` y `ReplayGuard` existen SOLO como `.class` precompiladas en `src/main/resources` (herencia de la versión 1.4.0, ya así en el original). Se cargan, pero no hay fuente: no se tocan; riesgo si cambian mappings.
- `libs/respawnrecap-fabric-1.2.1-1.21.11.jar` y `libs/mzcheckpoint-1.4.0-classes.jar`: ausentes; no se inventaron clases. Return by Death se integra solo vía mixins existentes (no modificados) y `BlockJournal.unrecorded`.
- Return by Death: Santuario (puerta/tumba/sala del colgante), jardín, barrera, culto y caída del árbol usan `BlockJournal.unrecorded` → una muerte no los revierte. Estado por jugador (puerta de la tumba) va en `mzcheckpoint/tomb_door.txt`. Verificado por lectura de código, no en juego.

## 4. Sistemas
**Completos en código (sin probar en juego):** instalador/plantilla + migraciones 2 y 3 reanudables, sala del colgante, puerta de tumba por jugador (salida este siempre abierta), barrera, limpieza de estatua (respaldo, 2 chunks/2 ticks, reanudable), caída del árbol (capa/2 ticks, solo OAK_WOOD/OAK_LEAVES/DARK_OAK_LEAVES dentro de la caja X80..211, Y69..207, Z-1350..-1230; estado LifausData persistente, progreso `mapfall.txt` atómico, reanudable, sin ejecución accidental: solo `/zeromap arbol caer` (admin) o `MapTreeFall.start`), nidos/culto en bosque, patrullas en caminos, zonas protegidas.
**Ballena:** fases 100→60 y 60→30 sólidas: las transiciones son por tiempo (`age>=100`), no dependen de jugadores (desconexión/muerte no las traba); clones solo visuales (golpes sin daño, sin vida ni barra propias, `real<=0` → solo reacción); un solo pool de vida; tope de 6% por golpe; pisos 60%/30%. **Incompleto:** de 30% a 0% el código usa un piso provisional del 15% (`PHASE_3_FLOOR`); herida/ojo perdido, interior (20–5%) y fase final del árbol (5–0%) NO existen. No se inventó ninguna etapa nueva. `PHASE_1_END`/`PHASE_2_END` no están conectados a `MapTreeFall.start` (decisión pendiente; no hay prueba en código de que la Ballena esté ligada al árbol).
**Decisiones pendientes (no bloquean, nada irreversible):** momento narrativo de la caída, rotación vs capas, `demos/*.wav` (no se borran).

## 5. No verificable aquí
Compilación real; mappings Mojang 1.21.11 (APIs marcadas «UNVERIFIED» en COMPILAR_EN_PC.md y javadocs: `setChunkForced`, `getChunk(int,int)`, `sendParticles`, `Commands.hasPermission`, etc.); rendimiento real; entradas al mundo; paquetes fantasma de la puerta; sonidos/partículas; mixins contra jars reales.

## 6. Dependencias faltantes / pasos para un build exitoso
1. PC con internet (Gradle 9.9.3 vía wrapper, Loom 1.14.10, Minecraft 1.21.11, Fabric API 0.141.1+1.21.11, Java 21).
2. `.\gradlew.bat clean build --stacktrace` en la raíz. `libs/` es opcional.
3. Pegar los errores de compilación: lo más probable son nombres de API (ver «UNVERIFIED»).
4. Probar según `PENDIENTES_DE_PRUEBA_EN_MINECRAFT.md` en una COPIA del mundo.
