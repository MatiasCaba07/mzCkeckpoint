# INFORME_CORRECCION.md (2026-12-08)
Modificados: map/MapTreeFall.java, map/MapTree.java, leviathan/FinaleState.java, leviathan/WhaleFinale.java, tools/.../FinaleSim.java.
Nuevos: map/TreeManifest.java, leviathan/FinaleStore.java, resources/data/mzcheckpoint/great_tree.bin, tools/generar_manifiesto_arbol.py, tools/mca_lector.py, tools/.../TreeOwnershipSim.java, tools/.../StoreSim.java.
Riesgos corregidos: (1) la caída podía borrar roble ajeno dentro de la caja → ahora solo bloques del manifiesto del mapa original; (2) un archivo de estado corrupto reiniciaba el final a NONE → respaldo con CRC, recuperación sin avanzar, modo seguro y comando de recuperación.
Sin verificar: compilación (sin red: 403 del proxy), cualquier comportamiento dentro de Minecraft. Limitación: 37 hojas sueltas del mapa original quedan en pie tras la caída (no demostrables como parte del árbol); un mundo cuyo árbol fue editado antes de la caída solo pierde los bloques que siguen siendo del material del manifiesto en esas posiciones.
Detalle: INFORME_BALLENA.md (sección final).

## Corrección de los 10 errores de compilación (2026-12-08)
Archivos modificados: `map/RezeroMap.java`, `leviathan/WhaleFinale.java`, `leviathan/LeviathanClones.java`, `leviathan/LeviathanRide.java`, `leviathan/RidePackets.java`.
1. `MapCleanup` sigue package-private; `RezeroMap.isStatueBlock(Block)` (público, solo lectura) expone la lista `STATUE`. Se quitó el import en `WhaleFinale` (errores 1 y 9).
2. `FLASH` en 1.21.11 es `ParticleType<ColorParticleOption>`: `ColorParticleOption.create(ParticleTypes.FLASH, 0xFFFFFFFF)`.
3. `maneuvers()`: la lógica ya existe completa en `LeviathanRide.driving()` (la llama `LeviathanCombat` cada tick). La llamada suelta se eliminó; llamarla otra vez duplicaría el avance de la máquina de maniobras.
4/5. `RidePackets.id(String)` renombrado a `ident(String)` (el accessor `id()` de los records lo ocultaba).
6. `RezeroMap.admin` ahora `public`; mismo chequeo de permisos.
7. `cd.copyTag().getBooleanOr("mz_wedge", false)`; el tag que identifica la Cuña no cambia.
8/10. `RED_NETHER_WART_BLOCK` -> `NETHER_WART_BLOCK` (rojo, misma paleta).
**Compilación: NO verificada.** El entorno de esta sesión no tiene red, así que Gradle no pudo descargar Minecraft 1.21.11/Fabric (`gradle --offline` falla). Las firmas `ColorParticleOption.create(...)` y `CompoundTag.getBooleanOr(...)` se tomaron del conocimiento de la API, no de los jars. Ejecutar `.\gradlew.bat clean build --stacktrace` en la PC.
