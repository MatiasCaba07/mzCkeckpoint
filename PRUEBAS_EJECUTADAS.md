# PRUEBAS_EJECUTADAS.md (2026-12-07) — sin Minecraft
| Prueba | Comando | Resultado |
|---|---|---|
| Lógica de mapa (35 checks: marcador, migración única, barrera cubre esquinas, zonas, geometría santuario/puertas, árbol, instalador con paquete, rechazo de reinstalar, plantilla) | `javac ... MapSim` + `java com.mzcheckpoint.map.MapSim` | 35 ok, 0 fallos |
| Códec NBT sin pérdida sobre level.dat real (677 MB paquete) | `Nbt.read→write` | 233105 = 233105 bytes, idéntico |
| Recursos/identificadores/entrypoints/mixins/lang/sounds/balance de llaves | `python3 tools/verificar_proyecto.py .` | 469 ok, 0 fallos |
| Nombres de tipos sin resolver | `typecheck.py` | solo falsos positivos (Properties, Flag) |
| Medición real de la paleta de la estatua (base de la lista blanca) | parser MCA propio | 27 ids + aire + oak_leaves |
| Build real | `./gradlew --offline clean build --stacktrace` | **FALLA: no puede descargar Gradle (sin red). No es un error del código.** |
No cubierto (requiere el juego): persistencia en juego, puertas, caída del árbol, fases de la Ballena, culto/nidos, rendimiento, entrada al mundo.

## Continuación 2026-12-07 (Ballena fases 3-5) — sin Minecraft
| Prueba | Comando | Resultado |
|---|---|---|
| FinaleSim: transiciones una sola vez/sin saltos, umbrales 60>30>20>5, método de ojo (2 jugadores, 3 métodos = mismo resultado), válvulas/núcleo (límites, reinicio con núcleo expuesto, atacar fuera de fase), cuña (una vez, persiste, TREE→QTE atómico), persistencia de cada paso, archivos corruptos/editados, geometría del interior (entrada, núcleo, válvulas, dentro de la caja de la estatua, fuera del árbol), regla del tocón/bloques ajenos | `javac ... FinaleSim` + `java -cp build com.mzcheckpoint.map.FinaleSim` | **102 ok, 0 fallos** |
| MapSim (regresión) | `java ... MapSim` | 35 ok, 0 fallos |
| verificar_proyecto.py (entrypoints incl. `WhaleFinale`, mixins, sonidos, lang, llaves) | `python3 tools/verificar_proyecto.py .` | 473 ok, 0 fallos |
| Nombres de tipos sin resolver | `typecheck.py` | solo los 8 falsos positivos previos (Properties/Flag) |
| Build real | `./gradlew --offline clean build --stacktrace` | **FALLA: sin red (403 del proxy a services.gradle.org/Maven/Fabric). No es un error de código.** |
| Análisis de .class precompiladas | `javap -p -c` | ver CLASES_PRECOMPILADAS.md |
Separación: **automático** = lógica pura (`FinaleState`, `FinaleGeometry`, `MapTree.removeInFall`). **Requiere Minecraft** = todo lo de PENDIENTES_DE_PRUEBA_EN_MINECRAFT.md (cinemáticas, hits, QTE, construcción real, chunks forzados, multijugador).

## Corrección final 2026-12-08 (sin Minecraft)
| Prueba | Resultado |
|---|---|
| FinaleSim (ahora incluye TreeOwnershipSim + StoreSim): propiedad de bloques con el manifiesto REAL (madera/hojas ajenas, tocón, bloques propios, reinicio a mitad de caída, idempotencia, manifiesto alterado/truncado) y almacén con archivos reales en directorio temporal (válido, corrupto+respaldo en 9 variantes, ausente+respaldo, ambos corruptos, reinicio en INSIDE/TREE/QTE/FALL/EXIT/DONE, fuera de rango, incompleto, combinaciones imposibles, v=1 heredado) | **178 ok, 0 fallos** |
| Prueba de mutación (romper a propósito la regla de propiedad) | falla como debe: 243 bloques ajenos perdidos |
| MapSim | 35 ok, 0 fallos |
| verificar_proyecto.py | 475 ok, 0 fallos |
| `./gradlew --offline clean build --stacktrace` | **no ejecutable:** `Unable to tunnel through proxy ... 403 Forbidden (agent proxy: no rule or network setting allows this host)` al descargar Gradle. No se afirma compilación. |

## Cinemáticas 2026-12-08 (sin Minecraft)
| Prueba | Resultado |
|---|---|
| SceneSim (14 escenas × 60 colocaciones; suavidad, continuidad, regreso a la vista, límites, coherencia con constantes) | **455 211 ok, 0 fallos**; cámara ≤3.16 b/tick, giro ≤7.0°/tick, regreso ≤6.7°/tick |
| FinaleSim / MapSim (regresión) | 178 ok / 35 ok, 0 fallos |
| verificar_proyecto.py | 561 ok, 0 fallos |
| typecheck.py | sólo los 8 falsos positivos previos |
| `./gradlew clean build --stacktrace` | **no ejecutable:** `Unable to tunnel through proxy ... 403 Forbidden (agent proxy: no rule or network setting allows this host)` al descargar Gradle. No se afirma compilación. |
Ninguna cinemática, sonido ni animación fue vista/oída en Minecraft.

## 2026-12-08 — corrección de 10 errores
Ejecutado: `gradle clean build --offline` -> BUILD FAILED por falta de red/dependencias (no por código). No se ejecutaron pruebas de lógica ni Minecraft. Pendiente: compilar en PC, correr pruebas existentes y probar en juego (flash de clon, jinete en maniobras, Cuña, paleta del suelo).

## 2026-12-08 — sin Minecraft
SceneSim: 553854 comprobaciones, 0 fallos (incluye coreDown <= EXIT_LEN). verificar_proyecto.py: 568 ok, 0 fallos. MapSim NO se pudo ejecutar aquí (faltan dependencias de compilación de tools). Build real: no ejecutable (Gradle sin red). Nuevo código (FallenTree, SanctuaryRoom, SanctuaryDoor, cadáver) sin compilar.

## Entrega 3
Automatizadas (lógica pura, SIN Minecraft): CombatDyn (viejo 0 % → nuevo 90 %/88 %, esquivable), CombatSim, SceneSim 0 fallos. Reales en Minecraft: NINGUNA. Compilación real: no ejecutada.
Entrega 4: ReplicaSim (arbol 90.915 bloques unicos dentro de la arena, ballena 2.821 bloques) 0 fallos; SceneSim 0 fallos. Sin compilar, sin Minecraft.
