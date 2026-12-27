## Arco 1: inicio de campaña (27-dic-2026): SIN COMPILAR NI PROBAR, PENDIENTE DE REVISIÓN
- Ya existían: Valdoria, Gran Bosque, aparición en los árboles gigantes (`VALDORIA.md`).
- Escrito: origen del mundo, migración, estado de campaña, llegada al pueblo y `/zeroarco` (`docs/arco1/INICIO_CAMPANA.md`). Reemplaza lo que la entrada de abajo da como pendiente en «estado de campaña e inicio, región Valdoria».
- Falta: NPC, diálogos, misiones, confianza, atril, objetos nuevos, sectores de cristales, ataque, jefe y cinemáticas.

## Arco 1, Etapa 2 (26-dic-2026): EN CURSO, SIN COMPILAR NI PROBAR
- Hecho: motor de diálogos común, modo multijugador de Return by Death, bloqueo de checkpoints.
- Falta: estado de campaña e inicio, región Valdoria, NPC y misiones, atril, objetos nuevos, enciclopedia, ataque, jefe y cinemáticas.

## Arco 1 (26-dic-2026): DISEÑO, SIN IMPLEMENTAR
- Documentos en `docs/arco1/`. Decisiones por aprobar en `docs/arco1/APROBACIONES_PENDIENTES.md`.

## Cinemáticas de la Ballena Blanca (2026-12-08): implementadas, SIN COMPILAR NI PROBAR EN MINECRAFT
- Escenas 1–11 conectadas (ver INFORME_CINEMATICAS.md): sistema de cámara por planos (cliente+servidor), ensamblado del modelo en tiempo real, 18 sonidos originales, título, omitir/probar con `/zeroescenas`. Lógica de cámara probada (SceneSim 455 211 ok); FinaleSim 178, MapSim 35, verificar_proyecto 561.
- Pendiente: compilar en tu PC y revisar todo en juego (PENDIENTES ítems 21–32).

## Mapa Re:Zero, Etapa 5 (2026-12-06): barrera del mapa y limpieza; SIN COMPILAR NI PROBAR EN MINECRAFT
- **Barrera (`BarrierService`, `MapZones`):** ya no está pausada. En mundos de mapa rodea la ruina de la tumba y la aldea: centro -306,-1159, radio 224, 64 pilares (esquina más lejana a 216; MapSim lo comprueba). Conserva cristales, comandos `/zerobarrier`, persistencia, efectos, Return by Death. Un pilar nunca se coloca sobre obras humanas (`MapGuard`). El spawn del mapa (-204,65,-642) queda fuera.
- **Migración 3 (`MapCleanup`):** quita la ballena de bloques identificada por medición (46.424 bloques no-aire en Y>=206, X 109..335, Z -1350..-1111; el árbol se respeta) con respaldo previo en `mzcheckpoint/backup_migracion3_ballena.txt`, 2 chunks cada 2 ticks, reanudable; y apaga los bloques de comandos con la regla de juego. Solo al terminar se guarda `migration=3`.
- **Ballena Gigante:** NO se modificó. `MapTreeFall.start(server)` queda listo; la Ballena no tiene una fase posterior a stage 6 (15 %) donde conectarlo sin inventar su guion: al decidir cuándo cae el árbol, llamar a esa función (o `/zeromap arbol caer`).
- `gradlew clean build` no se pudo ejecutar (sin red). MapSim 35/35.

## CORRECCIÓN URGENTE (2026-12-06): NullPointerException en `RezeroMap.admin` desconectaba al jugador al entrar
- **Causa:** `RezeroMap.admin` (línea 46) hacía `s.getServer().isSingleplayer()`. Brigadier evalúa `requires` también al enviar el árbol de comandos al jugador que entra, con una fuente cuyo servidor es `null` → NPE → desconexión.
- **Corrección:** `admin` ahora comprueba `getServer() != null` (mismo resultado en el resto de casos). `MapTreeFall` usa esa misma función. Mismo arreglo en los dos `admin` de `CultService` y `EcosystemService`, que también se usan en `requires`.
- `decide` y `prepare` (inicialización del mundo) capturan cualquier error y lo registran: un fallo ahí ya no puede sacar al jugador. `world_init.properties` y la inicialización única no cambian. Return by Death no se tocó. No se borra ni se recrea ningún mundo.
- **Build:** `gradlew clean build` NO se pudo ejecutar aquí (el wrapper no puede descargar Gradle: sin red). NO probado en Minecraft.

## Mapa Re:Zero, Etapa 4 (2026-12-06): Mabeasts y Culto activos en el mapa; SIN COMPILAR NI PROBAR EN MINECRAFT
- `EcosystemService` y `CultService` ya no están pausados en mundos de mapa. Zonas protegidas fijas (`map/MapZones`: Santuario y árbol medidos; mansión, capital, castillo, coliseo y Pléyades con radios estimados) más `map/MapGuard` (no construyen sobre bloques de obra humana).
- Nidos y cuevas de Mabeasts solo en bosque/bosque oscuro/taiga. Campamentos del Culto solo en bosque/taiga/bosque oscuro. Las patrullas del Culto aparecen sobre caminos (`dirt_path`, que son el 1,3 % de la superficie del mapa) y marchan siguiendo el camino.
- `RezeroMap`: la migración 2 y su guardado ya no pueden tumbar el servidor (se registran y se reintentan).
- No hay construcciones antiguas de Atalaya/árbol que limpiar en mundos de mapa: nunca se construyeron ahí.
- Pendiente real: barrera nueva y pueblo protegido, limpieza de la ballena de bloques y bloques de comandos del mapa, conectar la Ballena a `MapTreeFall.start`.

## Mapa Re:Zero, Etapa 3 (2026-12-05): Gran Árbol del mapa como árbol principal; SIN COMPILAR NI PROBAR EN MINECRAFT
Ver `ARBOL_MAPA.md`. Nuevo: `map/MapTreeFall` (caída persistente, comando `/zeromap arbol caer|estado`, entrypoint). Modificado: `LifausService.load` (sitio fijo en mundos de mapa; no cancela una caída en curso), `fabric.mod.json`. Falta conectar la fase final de la Ballena a `MapTreeFall.start`.

## Mapa Re:Zero, Etapa 2B parcial (2026-12-05): sala del colgante y puerta de la tumba; SIN COMPILAR NI PROBAR EN MINECRAFT
Ver `SANTUARIO_MAPA.md`.
- Nuevo: `map/MapSanctuary` (geometría pura), `map/SanctuaryBuilder` (migración 2 con respaldo), `map/TombDoor` (puerta por jugador, entrypoint en `fabric.mod.json`).
- Modificado: `RezeroMap` (migración 2), `MapRules` (MIGRATION=2), `StructureService.gardenGatePos`, `GardenService.leave` (una línea), `MapSim` (26 OK).
- Pendiente: Santuario antiguo, árbol, barrera, limpieza, Mabeasts, Culto. `gradlew clean build` no ejecutado (sin red).

## Mundo base Re:Zero, Etapa 2A (2026-12-05): plantilla de mundo; mod SIN COMPILAR NI PROBAR EN MINECRAFT
Ver `MUNDO_BASE.md`.
- Nuevo: `tools/.../WorldInstaller` (pack/install), `instalar_mundo.bat|sh`, `empaquetar_mundo.bat|sh`, `MUNDO_BASE.md`.
- Modificado: `map/RezeroMap` (detecta `mzcheckpoint/template.json`, inicialización única con `world_init.properties`), `map/MapRules`, `MapSim`, `mzcheckpoint.mixins.json`, `MAPA_REZERO.md`.
- Eliminado: importador de chunks (`ChunkMapRezeroMixin`, `MapSource`, `MapPack`, `ExportarMapa`, `exportar_mapa.bat`); ya no hay 310 MB en el jar.
- Probado: MapSim 21 OK; paquete e instalación con el mapa real. NO hecho: Santuario, árbol, barrera, limpieza, Mabeasts, Culto (Etapas 2B+); `gradlew clean build` (sin red).

## Mapa Re:Zero, Etapa 1 (2026-12-05): exportador verificado; mod SIN COMPILAR NI PROBAR EN MINECRAFT
Ver `MAPA_REZERO.md` y `AUDITORIA_MAPA_REZERO.md`.
- Nuevo: paquete `map/`, `mixin/ChunkMapRezeroMixin`, `tools/com/mzcheckpoint/map/`, `exportar_mapa.bat`, comando `/zeromap info|tp`.
- Modificado: `fabric.mod.json`, `mzcheckpoint.mixins.json`, `build.gradle` (sourcesJar), y una línea de pausa en mundos de mapa en `StructureService`, `BarrierService`, `ForestService`, `CultService`, `EcosystemService`, `LifausService`.
- Conservado: ningún sistema eliminado; mundos existentes sin cambios.
- Pendiente: Etapas 2 a 5. `gradlew clean build` no ejecutado (red bloqueada).

## Limpieza del árbol, bioma con /zerocheckpoint biome tp|info y lag (2026-12-04)
Ver `BIOMA_Y_RENDIMIENTO.md`. Árbol/pradera/arena eliminados, bioma accesible por comando, lag corregido por lectura de código. **Sin compilar ni probar en Minecraft.** Corregido `isInvulnerableTo`→`isInvulnerable()`.

## Corrección de compilación: hitbox y bioma (2026-12-04)
- **Causa 1:** 1.21.11 NO tiene API multipart genérica (ni `PartEntity`, `isMultipartEntity` ni `getParts`; solo el Ender Dragon está tratado aparte). `LeviathanPart` pasa a ser una entidad normal invisible (`mzcheckpoint:leviathan_part`, sin guardado, sin colisión) que el servidor mueve y redimensiona cada tick sobre la pose real; la ballena crea las que falten y cada parte se borra sola si su dueña desaparece. Se conservan las 22 cajas (cabeza/cuerpo/cola/aletas), `LeviathanHitboxes` y `hurtPart`/`lastHitZone`. Selección = partes; colisión física = solo caja principal contra el terreno (nada colisiona con jugadores); zonas de impacto = `lastHitZone`. Clones: `setClone(true)` → reacción visual (evento 2) y daño real 0 (`LeviathanHitboxes.appliedDamage`); aún no existen clones (Etapa 5).
- **Causa 2:** `LevelChunkSection#setBiome` no existe con esa firma. Ahora se usa el mecanismo de `/fillbiome`: `ChunkAccess#fillBiomesFromNoise(BiomeResolver, Climate.Sampler)` con un resolver que conserva el bioma anterior fuera del cuadrado + `markUnsaved` + `resendBiomesForChunks`. El bioma sigue registrado por datapack.
- Archivos: nuevo `client/leviathan/LeviathanPartRenderer`; modificados `LeviathanPart`, `LeviathanEntity`, `LeviathanEntities`, `LeviathanClient`, `LeviathanHitboxes`, `LifausService`, `LeviathanHitboxSim`, documentos. Nada eliminado.
- Sin jars ni Gradle aquí: **no compilado**; solo pruebas puras (LeviathanHitboxSim 37, LeviathanSim 2695 OK) y revisión de sintaxis. APIs aún sin verificar: `Entity#hurtServer/isInvulnerableTo/refreshDimensions/getDimensions/shouldBeSaved`, `EntityType.Builder#noSave/noSummon`, `EntityDimensions.scalable`, `EntityRenderer(Context)/createRenderState`, `BlockPos.containing(double,double,double)`, `ChunkAccess#fillBiomesFromNoise/getNoiseBiome`, `ChunkMap#resendBiomesForChunks`.
- Limitación: las partes se sincronizan por red como entidades (movimiento cada tick), así que la caja puede ir 1–3 ticks por detrás del modelo.

## Bioma exclusivo + hitbox multi-parte del Leviathan (2026-12-04): CÓDIGO + PRUEBAS PURAS OK; SIN COMPILAR NI PROBAR EN MINECRAFT
Sustituye a la búsqueda de una Plains natural de 400x400 (reglas v2) por **reglas v3**. Detalle y APIs a vigilar: `LEVIATAN_PROGRESS.md`.
- **Bioma `mzcheckpoint:bruma_de_la_corona`** ("Bruma de la Corona"): registrado por datapack (`data/mzcheckpoint/worldgen/biome/`), no está en ningún generador, así que no aparece solo. El servicio lo asigna por celdas de 4x4 al cuadrado de 400x400 centrado en el árbol (todo el alto, con reenvío de biomas a los clientes) y guarda el progreso por chunk.
- **Terreno**: el cuadrado se nivela a `baseY` (mediana del terreno) con una falda de 32 bloques que se funde con el terreno natural; nunca toca columnas con agua o con bloques ajenos; el árbol, la pradera y la arena solo se construyen sobre chunks ya nivelados. Sitios de reglas v2 ya construidos se conservan sin nivelar.
- **Niebla**: la niebla de renderizado (gancho del cliente) ahora también se aplica con densidad ambiental 0,40 a cualquier jugador dentro del bioma (se desvanece fuera); participantes del encuentro: la mayor.
- **Hitbox**: `LeviathanEntity` es multi-parte (22 sub-cajas `LeviathanPart` generadas desde el modelo, ~62 bloques de largo, zonas CABEZA/CUERPO/COLA); la caja principal 16x11 ya no es seleccionable. Cada tick se recalculan con yaw/pitch/alabeo.
- Pruebas puras ejecutadas: LeviathanHitboxSim 36, LeviathanSim 2695, LifausTerrainSim 19, LifausPlainsSim 25 (actualizada a v3), LifausFixSim 163, LifausSim 17216 — todas OK. **Gradle NO ejecutado; nada probado en Minecraft.**
- Etapa 3 NO iniciada; la caída del árbol NO implementada.

## Modelo del Leviathan = Hakugei del usuario (2026-12-04): importado y probado solo con pruebas puras; sin compilar ni ver en el juego.

## ESTADO ACTUAL — Etapa 2 (correcciones, 2026-12-04): CÓDIGO + PRUEBAS PURAS OK; SIN COMPILAR NI PROBAR EN MINECRAFT
- Niebla real por renderizado (gancho ASM por descriptor + `@Mixin(FogRenderer.class)` remapeable) solo para participantes; sin partículas. **No verificada en el juego**: si el log del cliente dice "el renderizador nunca llamo al gancho", el gancho no es compatible y la niebla NO está activa (el juego igualmente arranca: mixin `required:false`).
- Ubicación del Gran Árbol: Plains real de ~400x400, plano, sin agua/aldeas/zonas protegidas; candidatos descartados, nunca forzados. Estado FALLEN y `fallen.flag` intactos.
- Pruebas puras: LifausPlainsSim 28, LifausFixSim 163, LifausSim 17216 (todas OK, ejecutadas). Gradle: NO ejecutado (sin red/dependencias en este entorno). APIs sin verificar: ver LEVIATAN_PROGRESS.md.
- Etapas 3-9 NO iniciadas.

## Ballena Gigante — Etapa 2, segunda pasada (2026-12-03)
**Nuevos:** `lifaus/LifausArena`, `client/lifaus/{LifausFogState,LifausFogHook}`, `mixin/lifaus/{LifausFogPlugin,LifausFogPatch,LifausFogMarkerMixin}`, `mzcheckpoint.lifaus.mixins.json` (required:false), `tools/com/mzcheckpoint/lifaus/LifausFixSim.java`, `tools/org/joml/Vector4f.java` (stub de prueba). **Modificados (solo ampliados):** `LifausData` (arena, preflight, skip), `LifausSite` (zonas a evitar), `LifausFog` (apply), `LifausService` (evitar zonas, revision previa, arena, orden del flag), `LifausClient`, `fabric.mod.json` (segunda config de mixin, opcional), documentos. **Eliminados:** nada. Sin Gradle ni prueba en juego.

## Ballena Gigante — Etapa 2 entregada con reservas (2026-12-03)
Árbol (Gran Árbol de Flugel / Árbol de la Bruma), sitio persistente, pradera, bloques, comandos `/zerotree` y base de niebla: código escrito y probado SOLO en lógica pura (28 785 comprobaciones). Sin `gradlew build`, sin prueba en Minecraft. Niebla de renderizado real (10–15 bloques) NO hecha. Detalle y siguientes pasos: `LEVIATAN_PROGRESS.md`.

## Leviatán (jefe, ballena gigante) — Etapa 1 de 9 entregada (2026-12-03)
Modelo, textura, entidad, renderer y vuelo básico. Ver **LEVIATAN_PROGRESS.md** (control oficial entre cuentas). Sin compilar ni probar en Minecraft.

> Pendiente de confirmar en juego: corrección de Echidna duplicada en la 2ª visita (`TeaCeremony.dedupeEchidna`). Si persiste, comprobar con `/data get entity` / `/kill @e[type=mzcheckpoint:echidna]` cuántas hay.

> Primer build real en Windows: solo falló el import de `AbstractVillager` (corregido). Compilación completa tras la corrección: pendiente de confirmar por el usuario.

## INTEGRACIÓN MAESTRA (2026-12-03) - versión única ZeroCheckpoint_COMPLETE_INTEGRATED
Base: `ZeroCheckpoint_v7_echidna_head_fix` (ya contiene Santuario, bosque, barrera 6.1/6.2, Jardín, Echidna corregida, ceremonia, voces). Fusionadas por tres vías (no por copia): **pack_hunt (v8 rediseño + v9 líder/manadas)**, **audio_mabeasts_v2 (70 OGG, 30 eventos)**, **ecosistema (12 bloques, 14 texturas)**, **cristales perimetrales (4 niveles)**. Detalle: `INTEGRACION.md`.
- Estado real: **NO compilado con Gradle** (sin red ni `libs/*.jar` ni jars de Minecraft en el entorno de integración). Comprobado: análisis sintáctico de los 115 .java (0 errores) y las 19 baterías de lógica pura (todas OK, ver INTEGRACION.md). **Nada probado dentro de Minecraft.**
- **Culto de la Bruja: PENDIENTE.** No se recibió su ZIP final; no hay nada implementado ni inventado.
- Conexión nueva (hecha en esta integración): los perímetros de cristales activos se registran como zona protegida del ecosistema (`EcoProtection`), así que guaridas, nidos, territorios y eventos no se generan dentro.
- `INTEGRACION_PENDIENTE.md` (del ZIP de audio) quedó obsoleto y se eliminó: la línea del Santuario ya estaba en la base.

## Actualización Cuenta 5 - Ecosistema de las Mabeasts (2026-12-02)
Nuevo paquete `ecosystem/` (6 archivos) + 1 línea en `fabric.mod.json`. **Sin compilar ni probar en Minecraft** (el wrapper no puede descargar Gradle y faltan los JAR de `libs/`; ver abajo). Detalle en CAMBIOS.md y MABEASTS.md.
- Guaridas de Wolgarm, nidos de Rata de Alas Negras y territorios de Wagpig, con rastros (huellas de barro, plumas negras, troncos arañados, piedras desplazadas, tierra removida) y eventos raros (aviso lejano, manada que patrulla, ratas que revolotean, Wagpig que advierte y embiste, aparición de criaturas cerca del sitio).
- Reutiliza `WitchModel.levelOf` vía `MabeastGoals.scentOf` (ya leía el MemoryBook). No hay segundo sistema de olor.
- Sin generación ni eventos dentro del Santuario (radio del bosque + 32) ni antes de que el sitio del Santuario esté validado. `EcoProtection.register(Zone)` queda listo para las futuras gemas de aldea (no implementadas).
- Return by Death: bloques en `BlockJournal.unrecorded`; registro de regiones en `<mundo>/mzcheckpoint/ecosystem/sites.zes` (cada región se procesa una vez); cooldowns en ticks del servidor; topes contando entidades vivas; silencio tras cada ciclo nuevo. No se tocó `Rewind`.
- Parte 4: radio de huellas y marcas ampliado a 32 bloques (ver CAMBIOS.md).
- Parte 3 (revisión de calidad): rastros coherentes y conectados a guarida/árbol, no construir sobre obra humana, texturas sin costuras, límites y guardado más robustos. Ver CAMBIOS.md y `COMPILAR_EN_PC.md` (qué APIs vigilar al compilar).
- Parte 2: bloques y texturas originales propios (`EcoBlocks`, 12 bloques, 14 texturas) en lugar de bloques vanilla; ver CAMBIOS.md.
- Pruebas: `EcoSim` 43 OK; `MabeastSim`, `WitchSim` y `ForestSim` siguen OK.
- APIs de Minecraft sin verificar: ver Javadoc de `EcosystemService`.

## Actualización cuenta 6 - Sistema de cristales perimetrales (2026-12-02)
- Nuevo: `crystal/*` (8 clases), `tools/com/mzcheckpoint/crystal/CrystalSim.java`, `tools/art/gen_crystal_resources.py`, recursos del cristal (textura apagado/activo, modelos, blockstate, ítem, receta, loot, lang es/en). Detalle y reglas: **CRISTALES.md**.
- Integrado en las Mabeasts con cambios mínimos (ver CAMBIOS.md). Guaridas/nidos/territorios/acontecimientos: **no existen en el ZIP**; documentado y con API lista.
- **Compilación: NO verificada.** El entorno no tiene red (Gradle/Maven bloqueados), ni `libs/*.jar`, ni jars de Minecraft. `.\gradlew.bat clean build` no se pudo ejecutar. Solo se comprobó: sintaxis de las clases de juego con `javac` (sin errores de sintaxis) y la lógica pura (`CrystalSim`: 1069 comprobaciones OK; `MabeastSim` OK).
- **Nada probado dentro de Minecraft.** Pruebas pendientes y APIs sin verificar: ver CAMBIOS.md.

## Actualización Backup 15 corregido - Echidna (2026-12-02)
- Corregido el estado de renderizado de Echidna: `EchidnaRenderer.State` ahora declara `entityId` y `extractRenderState` lo copia desde `EchidnaEntity#getId()`.
- `EchidnaModel.faceIndex` conserva la variación individual del parpadeo usando ese identificador.
- No se modificaron geometría, textura, expresiones, animaciones, diálogos, ceremonia ni sistemas del Santuario/Jardín.
- **Compilación no verificada en este entorno:** `./gradlew clean build` no pudo iniciar porque el wrapper no pudo descargar Gradle 9.9.3 (`services.gradle.org` inaccesible). El ZIP tampoco contiene `libs/respawnrecap-fabric-1.2.1-1.21.11.jar` ni `libs/mzcheckpoint-1.4.0-classes.jar`, requeridos por `build.gradle`.
- Por tanto, esta corrección resuelve el error de símbolo observado en la línea 123, pero no se afirma que el proyecto compile ni que Echidna funcione en Minecraft hasta ejecutar el build con Gradle y las dependencias disponibles.

# ESTADO DEL PROYECTO - ZeroCheckpoint 2.0.0

## Etapas terminadas (codigo + pruebas sin Minecraft)
1 Auditoria | 2 Memorias persistentes | 3 Bruja y olor | 4 Divergencias (probadas en juego por el usuario)
5 Registro de Memorias (pantalla `/zerosanctuary`): codigo y 47 pruebas puras OK. **Sin compilar ni probar en Minecraft.**

## Etapa 6.1 (progresion del Santuario): codigo + 35 pruebas puras OK, sin compilar ni probar en Minecraft.

## Etapa 6.2 (barrera y senales): codigo + 25 pruebas puras OK (+ 6 baterias anteriores re-ejecutadas OK). **Sin compilar ni probar en Minecraft.**
Archivos: `barrier/*` (5 clases), assets del bloque `carved_pillar`, `BlockJournal.unrecorded`, `fabric.mod.json`. Detalle en CAMBIOS.md.
Supuestos sin verificar (no hay jars de Minecraft aqui): `ServerLevel.getSeed()`, `getHeight(Heightmap.Types,x,z)`, `hasChunkAt(BlockPos)`, `Entity.stopRiding()`, `displayClientMessage(Component,true)`, `BlockBehaviour.Properties.setId(...)`, `Item.Properties.useBlockDescriptionPrefix()`, `SoundEvents.BEACON_DEACTIVATE/AMETHYST_BLOCK_RESONATE/AMETHYST_BLOCK_CHIME`, `ParticleTypes.WITCH/PORTAL/END_ROD`. Si falla la compilacion, el error dira cual; arreglo de una linea cada uno.
Limite conocido: el centro se calcula desde la semilla sin mirar el terreno (puede caer en oceano); 6.3 debe validarlo/ajustarlo ANTES de colocar pilares. El spawn se asume cerca de (0,0).
Prueba en juego: `/zerorealm status`; `/zerobarrier tp`; caminar hacia dentro (rechazo); `/zerorealm phase 4` y volver a entrar (pasa, `/zerorealm status` -> barrera true); salir y reentrar al mundo; `/zerobarrier info`.

## Pendiente: expansion "Santuario de Re:Zero" (diseno en revision)
Bosque + barrera, Santuario fisico, Jardin (dimension aparte, una instancia por jugador), Echidna y ceremonia del te, progresion configurable.
La pantalla actual pasa a ser el Registro de Memorias (objeto fisico dentro del Santuario). No se borra.

## Errores conocidos / limites
- No se pudo compilar (faltan `libs/respawnrecap-fabric-1.2.1-1.21.11.jar`, `libs/mzcheckpoint-1.4.0-classes.jar` y red a Maven).
- `src/main/resources/com/mzcheckpoint/*.class` son clases precompiladas sin fuente: no tocar.
- Sin tecla para abrir el Registro (solo comando).

## Respaldos
Ultimo: `ZeroCheckpoint-Santuario-Backup-03.zip` (Etapa 5 + 6.1 + 6.2). Anteriores: Backup-02 (hasta 6.1), Backup-01 (solo Etapa 5).
Siguiente: 6.3 bosque y Santuario fisico, 6.4 Jardin (dimension), 6.5 Echidna y te, 6.6 dialogo y atril del Registro.

## Para continuar en otro chat
Adjuntar el ultimo respaldo, los 2 JARs de `libs/`, y los documentos maestro / expansion / desarrollo del Santuario. Revisar CAMBIOS.md y AUDITORIA.md. Pruebas: ver CAMBIOS.md (javac de cada *Sim).

## 6.2b - /zerorealm reset (implementado, sin compilar ni probar en Minecraft)
Reinicia el progreso del Santuario de un jugador con linea base de requisitos (ver CAMBIOS.md). Logica verificada con `RealmResetSim` (33) y las 7 baterias anteriores sin fallos. Pendiente: compilacion real (faltan los 2 JAR en libs/) y APIs sin verificar: `Commands.hasPermission(Commands.LEVEL_ADMINS)` (solo en `RealmService.isAdmin`), `EntityArgument.player()/getPlayer`, `CommandSourceStack.getTextName()`, mas las ya listadas de 6.2.

## 6.3a/6.3b (implementadas, sin compilar con los cambios nuevos ni probadas en el juego)
Validacion de terreno (SiteRules), bosque oscuro (forest/) y Santuario fisico (structure/). Ver CAMBIOS.md. Pendiente: atril interactivo (registro de memorias), puerta al Jardin, niebla/bioma propio.

## 6.4 - Registro de Memorias en el atril (Backup 09) - codigo + 59 pruebas puras OK, SIN compilar ni probar en Minecraft
Al usar (clic derecho) el atril del salon del archivo se abre el Registro de Memorias: un libro antiguo de dos paginas con 8 marcadores
(Ciclos, Muertes, Recuerdos, Decisiones, Divergencias, Secretos, Lugares, La Bruja). Detalle en CAMBIOS.md.
- Servidor decide todo: `SanctuaryService` (UseBlockCallback) comprueba posicion exacta del atril (`StructureService.lecternPos()`), Overworld, bloque aun atril,
  distancia <= 6 y jugador vivo; envia un snapshot SOLO LECTURA del libro del propio jugador. No existe paquete de peticion del cliente.
- Solo lectura: `RegistrySim` comprueba que consultar 5 veces deja el libro guardado byte a byte igual y sin marcar como modificado.
- Persistencia: lee el `MemoryBook` (ya persistente). Morir, cerrar el juego, cambiar de dimension y `/zerorealm reset` no lo tocan.
- El atril no se puede romper en supervivencia (si en creativo). `/zerosanctuary` sigue existiendo solo para un jugador/admins (depuracion).
- Se conserva la "columna vertebral temporal" de la pantalla anterior dentro del capitulo Ciclos.
APIs de Minecraft sin verificar (no hay JARs aqui): `UseBlockCallback`, `PlayerBlockBreakEvents.BEFORE`, `InteractionResult.SUCCESS/PASS`, `Player.isSpectator()`,
`ServerLevel.sendParticles(ParticleTypes.ENCHANT,...)`, `SoundEvents.BOOK_PAGE_TURN` (servidor y `SimpleSoundInstance.forUI(...)` en cliente),
`Screen.render(GuiGraphics,int,int,float)`, `GuiGraphics.drawString(Font,String,int,int,int,boolean)`, `font::width`, `Button.builder(...).bounds(...)`.
Limites: sin tecla para abrir (solo atril/comando); sin flechas del teclado para pasar paginas; el libro es una foto al abrirlo (cerrar y reabrir para refrescar);
el libro muestra los ultimos 40 ciclos / 80 decisiones / 150 recuerdos (limite del paquete); los textos de causas de muerte conocidas estan en espanol, el resto de ids se muestran como etiqueta legible.
Prueba en juego: `/zerosanctuary tp`, ir al atril (frente a la futura puerta), clic derecho. Morir, `/zerorealm reset`, salir y volver: el libro sigue igual.

## Respaldos (actualizado)
Ultimo: `ZeroCheckpoint Santuario Backup 09.zip`. Anterior: Backup 08 (no tocado). Siguiente: puerta fisica al Jardin, dimension `mzcheckpoint:garden`, Echidna.

## Backup 10 (en curso) - Etapa 9.8: coleccion de muestra visual del Santuario
- Validacion de Backup 09: ZIP integro; 13 baterias de pruebas puras (tools/) re-ejecutadas SIN fallos. **No compilado**: faltan `libs/*.jar` y no hay red a Maven en este entorno. El atril sigue SIN probar en Minecraft.
- Nuevo: 7 bloques de muestra `mzcheckpoint:sanctuary_{stone,bricks,cracked_stone,mossy_stone,carved_stone,tiles,pillar}` (clase `structure/SanctuaryBlocks`), 8 texturas PNG 32x32 generadas por `tools/art/gen_sanctuary_textures.py`, modelos, blockstates, items, lang en/es, loot tables, tag pickaxe.
- `/zerosanctuary swatch` (un jugador): coloca suelo, muro y 2 pilares de prueba para juzgar los materiales juntos. No toca la estructura real: `StructureService.stateOf` sigue usando bloques vanilla hasta aprobar el estilo.
- APIs sin verificar: `ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.BUILDING_BLOCKS)`, `new RotatedPillarBlock(Properties)`.
- Pendiente: aprobacion de estilo -> catalogo completo -> mapear `Mat` a bloques propios -> migracion de Santuarios ya generados -> puerta del Jardin.

## Backup 11 - Santuario rediseñado como el templo escalonado de la imagen de referencia (SIN compilar ni probar en Minecraft)
**Cambio autorizado por el usuario** (antes: recinto/claustro). Se conservan: huella 37x37, centro y ubicacion, piso por mediana, construccion por chunks, `BlockJournal.unrecorded`, barrera, bosque, progreso, atril registrado.
- `structure/SanctuaryPlan` reescrito (VERSION 2): plaza + escalinata (4 peldanos con descansos, sube al norte) + plataforma (ly 4) + fachada con puerta en arco, 2 columnas delgadas, 2 paneles de relieve de enredadera, cornisa, 2 torres con remate escalonado, corona escalonada (ly 11-13), alas en 3 terrazas (techo 9/7/5), medallon tallado al frente de las alas. Interior: salon (atril en (0,-16), nicho de la puerta al Jardin en el muro del fondo lz -18), biblioteca al oeste (abierta), sala del te al este (sellada con rejas).
- Anclas (ahora con y): `LECTERN {0,4,-16}`, `GARDEN_GATE {0,4,-18}`, `TEA_ROOM {12,4,0}`. El atril subio de ly 0 a ly 4 (piso elevado del templo); `StructureService.lecternPos()` lo sigue.
- Materiales: todos los bloques visibles son propios (ver CAMBIOS.md). Vanilla que queda: raices de manglar, musgo/podzol del suelo, helechos/azaleas/arbusto seco, alfombra de musgo y gris, rejas, faroles, atril, estanterias, basalto liso (relleno de la puerta).
- Migracion: `structure.zcs` pasa a `ZCS2` con version del plano. Un archivo `ZCS1` o de version anterior conserva el piso y olvida los chunks construidos -> se reconstruyen sobre el Santuario viejo (el plano nuevo escribe TODAS las capas -14..15 de la huella, asi que el diseño viejo se sustituye por completo). Se pierde cualquier edicion del jugador dentro de la huella. El atril viejo (ly 0) desaparece al reconstruir el chunk.
- Pruebas puras: `StructureSim` reescrita, 29 comprobaciones OK (incluye BFS 3D: escalinata, puerta, atril, puerta al Jardin, biblioteca; sala del te sellada; 40 semillas).
- Limites/riesgos sin verificar: aspecto real de las texturas dentro del juego; pendiente de `Blocks.MANGROVE_ROOTS`, `Blocks.MOSS_CARPET`, `StairBlock(BlockState, Properties)`; rendimiento al reconstruir un chunk (~7000 bloques por chunk, presupuesto 10 ms con al menos 1 chunk cada 4 ticks); el estado `facing` de escaleras con `UPDATE_KNOWN_SHAPE`.

## Backup 12 - Catalogo de bloques del Santuario (estilo aprobado por el usuario) - SIN compilar ni probar en Minecraft
27 bloques propios `mzcheckpoint:sanctuary_*` (13 texturas PNG 32x32 nuevas + 2 de la barrera 16x16):
- Cubos (10): stone, bricks, cracked_stone, mossy_stone, carved_stone, tiles, overgrown_stone, vine_relief, cornice, inscription; pillar (eje); window_grille (con transparencia, `noOcclusion`).
- Escaleras (5), losas (5), muros (5) de las familias stone, bricks, mossy_stone, cracked_stone y overgrown.
- Recursos generados por `tools/art/gen_sanctuary_textures.py` y `tools/art/gen_catalog_resources.py` (idempotentes). Validado por script: JSON validos, todos los blockstates/items/modelos/texturas/loot/lang/tags enlazados.
- El plano NO usa aun losas/muros/reja/inscripcion/moldura (para no alterar el aspecto aprobado): siguiente paso opcional, sustituir la cornisa por `sanctuary_cornice` y añadir rejas de ventana.
- Sin verificar: que la reja `window_grille` se dibuje con recorte (transparencia) en 1.21.11 sin llamada de cliente; `SlabBlock/WallBlock::new`.
- Siguiente: puerta fisica del Jardin (nicho en (0,4,-18)), luego dimension `mzcheckpoint:garden`.

## Backup 13 - Puerta fisica al Jardin (sin compilar ni probar en Minecraft)
`structure/GardenGateBlock` (propiedad GLOW 0-3, irrompible, luz 2/6/10/14) + `structure/GardenGateService`: clic derecho a <=6 bloques; no digno -> sonido y ceniza, nada cambia; WORTHY -> `openGate()` (guardado por jugador) y animacion de 4 s (GLOW 1->2->3, sonidos, particulas), abierta 10 s y se sella sola. Entrar al nicho abierto (solo autorizados) llama `GardenGateService.onEnter` (gancho para la dimension `mzcheckpoint:garden`; hoy solo avisa). Una puerta que quedo brillando tras cerrar el servidor se sella sola. Plano: `GATE_FILL` ahora es este bloque. 4 texturas `sanctuary_garden_gate_0..3`. APIs sin verificar: `UseBlockCallback`, `PlayerBlockBreakEvents.BEFORE`, `SoundEvents.BEACON_ACTIVATE/RESPAWN_ANCHOR_CHARGE`, `ParticleTypes.ASH`, `BlockBehaviour.Properties.lightLevel`, `Block.createBlockStateDefinition`.
Siguiente: dimension `mzcheckpoint:garden` (enchufar en `onEnter`).

## Backup 14 - Jardin de los Recuerdos (dimension `mzcheckpoint:garden`) - SIN compilar ni probar en Minecraft
Referencia visual aprobada por el usuario (imagen del Jardin de Echidna): colina de cesped verde saturado, cupula lisa, cielo azul con nubes, mesa y 2 sillas de hierro blanco, hortensia lila con tazas, sombrilla de encaje blanco-lavanda con remate. El diseño copia SOLO eso (sin arquitectura extra).
- `data/mzcheckpoint/dimension/garden.json`: vacio (flat sin capas, bioma `the_void` = sin monstruos), tipo `minecraft:overworld`.
- `garden/GardenPlan` (geometria pura): colina de 44 de radio y 16 de alto (casquete esfera R70), meseta plana en la cima, cuenco de tierra debajo (isla flotante), mesa en el centro, silla del jugador en dx-2 (mira al este), silla de Echidna en dx+2 (mira al oeste), juego de te con hortensias y tazas, mastil de 3 y sombrilla escalonada (75 bloques de encaje) + remate. Altura del cesped central Y=128. Llegada 5.5 bloques al sur de la mesa, mirando al norte.
- `garden/GardenBlocks`: 8 bloques propios `garden_*` (cesped, tierra, mesa, silla con `facing`, juego de te, mastil, encaje, remate), irrompibles, con hitbox propia. 8 texturas 32x32 + modelos de elementos + blockstates + items + lang en/es, todo generado por `tools/art/gen_garden_resources.py` (idempotente, se valida solo).
- `garden/GardenService`: `GardenGateService.onEnter` ahora llama a `GardenService.enter` (mensaje temporal eliminado). Reverifica WORTHY, construye la colina UNA vez repartida en ticks (220 columnas/tick, ~104k bloques; `built.txt` se escribe solo al terminar, asi un cierre a medias se reconstruye), teletransporta. Salir: agachado + clic derecho en una silla, o `/zerogarden leave`; vuelve a 2 bloques frente al nicho mirando a la puerta (cooldown 4 s anti-rebote). Caer de la colina -> vuelve a la mesa. Sin dano salvo vacio/kill, sin romper ni colocar (salvo creativo). Ambiente: petalos, brillo sobre la mesa, campanilla suave. `/zerogarden info`.
- Persistencia: `<mundo>/mzcheckpoint/garden/built.txt` y `<uuid>.txt` (visitas, etapa). No toca el Overworld, el atril, la puerta, las salas, memorias, divergencias ni Return by Death. Mundos existentes: no requieren migracion (la dimension se crea al primer uso).
- `garden/EchidnaPrep`: contrato para la etapa siguiente (etapas 0/1/2, gancho `onArrive`, personalidad y primeras lineas de dialogo). Echidna NO existe todavia.
- `client/GardenClient`: capa cutout para el encaje (y de paso la reja del Santuario, pendiente de Backup 12).
- Pruebas: `GardenPlanSim` 16 OK (meseta plana, pendiente caminable, simetria, sombrilla cubre ambas sillas, llegada valida, altura valida); 181 JSON validos; generador valida texturas/modelos/blockstates/items/registro Java.
### APIs que pueden fallar al compilar
`BlockRenderLayerMap.putBlock(Block, ChunkSectionLayer)` + `ChunkSectionLayer.CUTOUT` (solo `GardenClient`); `ServerPlayer.teleportTo(ServerLevel,x,y,z,Set<Relative>,yaw,pitch,boolean)` y `net.minecraft.world.entity.Relative`; `ServerLivingEntityEvents.ALLOW_DAMAGE`; `DamageTypeTags.BYPASSES_INVULNERABILITY`; `BlockBehaviour.getShape` (protected) / `Block.box`; `BlockStateProperties.HORIZONTAL_FACING` como `EnumProperty<Direction>`; `Block.getStateForPlacement`; `CommandRegistrationCallback` (v2); `ParticleTypes.CHERRY_LEAVES`; `Level.getServer()`.
### Riesgos conocidos (probar en juego)
1. **Hora del dia**: la dimension usa el tipo `minecraft:overworld` (no se pudo verificar el formato de `dimension_type` propio en 1.21.11). Si en el Jardin es de noche, el siguiente paso es un `dimension_type` propio con hora fija (mediodia) y cielo despejado.
2. Cielo/nubes: dependen del bioma `the_void` y del tipo overworld; se afinaran con un bioma propio una vez confirmado el formato.
3. Una sola instancia compartida por todos los jugadores (no una por jugador).
4. Sin sonidos propios (vanilla); sin sentarse en las sillas; el encaje se ve opaco si falla la capa cutout.
Siguiente: Echidna (entidad, dialogo, ceremonia del te, pruebas), dimension_type propio, sentarse.

## Backup 15 - Echidna y primera ceremonia del te (SIN compilar ni probar en Minecraft)
Base: Backup 14 (no se toco el diseno del Jardin, la puerta, la barrera ni la progresion). Paquete nuevo `com.mzcheckpoint.echidna` + cliente `client/echidna`.
- **Entidad propia** `mzcheckpoint:echidna` (`EchidnaEntity`/`EchidnaEntities`): invulnerable (tambien ante creativo; solo /kill), muda, sin empuje, sentada en su silla (x+2 de la mesa, mira al oeste), cabeza sigue al jugador, 4 datos sincronizados (pose, expresion, gesto, taza). No es un aldeano.
- **Modelo 3D propio** (`EchidnaLayout` = unica fuente de verdad; `EchidnaModel` lo construye): cabeza con cascaron de pelo (flequillo y mechones), cara con 5 expresiones (tu `faces.png`: sonrisa, abierta, serena, curiosa, enigmatica; parpadea cada ~4 s), pelo largo con balanceo, mariposa verde, torso con cuello alto, capa con aletas puntiagudas, manga con puno y antebrazo traslucido, broche con borla, falda plisada con dobladillo blanco, versiones de pie y sentada (regazo + faldon). Animaciones: respiracion, mirada, saludo, sorbo, pensar, inclinarse, asentir, servir te (con tetera), taza siempre vertical.
- **Textura** `textures/entity/echidna.png` 512x512 generada por `tools/art/gen_echidna_texture.py` desde el layout (paleta muestreada de tu atlas; caras = tu faces.png). **Decision**: el atlas.png original es una vista plana con otro reparto de UV que no se podia recuperar con certeza sin el modelo original, asi que la textura se regenero para que UV y geometria coincidan. Originales en `reference/echidna/`.
- **Dialogo** (`EchidnaDialogue`, 14 nodos, Java puro): personalidad cortes, curiosa, nunca miente pero no lo dice todo; reacciona a muertes, ultima causa, olor de la bruja (5 niveles), divergencias, visitas y temas ya tratados.
- **Ceremonia** (`CeremonyScript` puro + `TeaCeremony` servidor): saludo -> el jugador se sienta en su silla (clic derecho; se sienta de verdad, montado en un soporte invisible que se calibra solo en altura) -> ella sirve -> presentacion o "bienvenido de vuelta" -> menu de temas (opciones clicables `/zerotea pick <id>`) -> cierre (te compartido) o "irme ya". Levantarse (agacharse) = nota y espera. Una ceremonia a la vez.
- **Memoria / Return by Death**: lee `MemoryBook` (muertes, `previousDeath().cause`, `scent` -> `WitchModel.levelOf`, `divergences`); escribe flags `echidna_intro`, `echidna_topic_*`, `echidna_tea_N`, memorias EVENT (aparecen en el Registro) y evento de ciclo; etapa del Jardin 1 (conocida) / 2 (te compartido) via `GardenService.stageOf/setStage`. Si el jugador sale del Jardin, muere o se desconecta, la sesion termina limpia.
- Cambios minimos en codigo existente: `GardenService` (clic en silla -> `TeaCeremony.onChair`, `leave` libera la sesion, `stageOf/setStage`), `fabric.mod.json` (2 entrypoints main + 1 client), lang en/es, `EchidnaPrep` (solo comentarios).
- **Pruebas**: `EchidnaSim` 209178 comprobaciones OK (layout/UV sin solapes ni fuera de textura, altura, 14 nodos x 13440 contextos, alcanzabilidad, maquina de la ceremonia: visita nueva/recurrente, no sirve sin sentarse, levantarse y volver, irse antes, opcion no ofrecida rechazada) + las 14 baterias anteriores re-ejecutadas sin fallos. **Nada de lo que toca Minecraft se probo** (entidad, modelo, renderer, sentarse, clic, sonidos).
### APIs de 1.21.11 sin verificar (si falla al compilar, el error dira cual)
Entidad: `SynchedEntityData.Builder#define`, `hurtServer(ServerLevel,DamageSource,float)`, `mobInteract`, `yBodyRot/yBodyRotO`, `noPhysics`, `getMaxHeadYRot`, `onSyncedDataUpdated`. Cliente: `LivingEntityRenderer`/`LivingEntityRenderState` (`createRenderState`, `extractRenderState`, `getTextureLocation`, `entityId`, `ageInTicks`, `xRot/yRot`), `EntityModel(ModelPart)`/`setupAnim(S)`/`resetPose()`, `ModelLayerLocation(Identifier,String)`, `EntityModelLayerRegistry`, `EntityRendererRegistry`. Servidor: `ClickEvent.RunCommand(String)`, `Component#withStyle(ChatFormatting...)`, `ArmorStand(EntityType,Level)`, `startRiding(Entity)`, `SoundEvents.BOTTLE_EMPTY/BOTTLE_FILL`.
### Riesgos para probar en juego
1. Altura al sentarse: el jugador se calibra solo (`PLAYER_FEET_Y`); Echidna usa `ECH_Y` (constantes en `TeaCeremony`). Si flota o se hunde, ajustar esas dos.
2. Pose/pliegues del modelo: no se vio renderizado; rotaciones de brazos (signos) pueden necesitar invertirse en `EchidnaModel.setupAnim`.
3. Si `ClickEvent.RunCommand` no existe, las opciones se pueden elegir igual escribiendo `/zerotea pick who|why|scent|death|trials|closing|leave_early`.
4. Pruebas (trials) NO implementadas: el dialogo solo las insinua. Una Echidna compartida por todos los jugadores (una ceremonia a la vez).
Respaldo: `ZeroCheckpoint_Santuario_Backup_15.zip` (Backup 14 intacto). Siguiente: compilar, afinar modelo/alturas, pruebas de Echidna, dimension_type con hora fija.


## Actualización: voces de Echidna
47 clips integrados en la ceremonia (41 activos + 6 dinámicos en espera), 10 reservados para el futuro (Mabeasts, etc.). Pendiente: `echidna_pour_02`, compilar con `gradlew clean build` y probar en juego (APIs sin verificar: `Registry.registerForHolder`, `ClientboundSoundPacket`, `ClientboundStopSoundPacket`). Modelo Steve/cúbico: no iniciado.

## Actualización: Mabeasts
Implementadas (sin compilar): 3 especies menores con aparición natural en bosques y taiga. Pendiente: compilar, probar en juego, afinar ángulos/pesos, huevos de aparición, Grandes Mabeasts (audios `future/` listos).

## Actualización v7
Cabeza duplicada corregida (ver CAMBIOS.md). Pendiente: confirmar compilación con `.\gradlew.bat clean build` (puede haber más errores de API tras los 3 corregidos) y pruebas visuales en juego: mirar al frente, girar a ambos lados, arriba/abajo, seguir al jugador, animaciones, expresiones, ceremonia.

## v8 - Rediseño visual de las Mabeasts
Solo modelos y texturas (ver MABEASTS.md, sección v8). Archivos modificados: `mabeast/MabeastLayout.java` (generado), `client/mabeast/MabeastModel.java` (offsets relativos + rotación de reposo), `textures/entity/{wolgarm,black_winged_rat,wagpig}.png`, `tools/art/gen_mabeast_models.py` (nuevo), `tools/art/gen_mabeasts.py` (aviso), `tools/com/mzcheckpoint/mabeast/MabeastSim.java`, `MABEASTS.md`, este archivo, `CAMBIOS.md`. Echidna, sonidos, IA, registro, aparición y vuelo: intactos.
Compilación: `.\gradlew.bat clean build` NO se ejecutó (entorno sin Gradle ni red). Verificado: sintaxis de los Java tocados (javac sin errores de sintaxis; los símbolos de Minecraft no resuelven fuera de Loom), 15 baterías puras OK. Falta: compilar, mirar las tres criaturas en juego (signos de rotación de reposo de cuernos/alas/colas, brillo de grietas del Wagpig, tamaño de cuernos del Wolgarm sobre su hitbox) y la etapa de animaciones.

## v9 - Líder Wolgarm y cacería (PACK_HUNT)
Ver MABEASTS.md (sección v9). Archivos nuevos: `mabeast/PackLogic.java`, `mabeast/PackHunt.java`, `tools/com/mzcheckpoint/mabeast/PackSim.java`. Modificados: `Wolgarm.java`, `MabeastGoals.java`, `MabeastEntities.java` (1 línea), `MABEASTS.md`, este archivo, `CAMBIOS.md`. Modelos, texturas, animaciones, sonidos, Echidna, Santuario, Jardín, checkpoints y memorias: intactos. **Compilación: no ejecutada** (no hay Gradle, ni JARs de Minecraft/Fabric/Loom, ni red). Verificado: sintaxis, referencias entre clases propias, 16 baterías puras OK. Falta: compilar, probar en juego (escala del líder y posición de cuernos tras escalar, refuerzos, retirada y despawn, multijugador, Return by Death real) y revisar los nombres de API de 1.21.11 listados en los Javadoc.


## Audio de las Mabeasts (cuenta 3)
Hecho: 41 audios originales + conexion Java minima (ver AUDIO_MABEASTS.md). Pendiente: compilar, escuchar en el juego y ajustar volumenes/timbres (regenerar con `python3 tools/audio/gen_mabeast_audio.py` desde la raiz). Respaldo anterior: `ZeroCheckpoint_v7_BACKUP_antes_audio_mabeasts.zip`.

## Audio de las Mabeasts - ampliacion
Hecho: lote 2 (+29 audios, 30 eventos en total), demos en `demos/`, verificador `tools/audio/verify_mabeast_audio.py` (TODO OK). Pendiente: compilar (faltan `libs/*.jar` y red), escuchar las demos y probar en el juego, afinar umbrales de velocidad/volumenes. Integracion con el Santuario 6.1/6.2: ver `INTEGRACION_PENDIENTE.md` (NO integrado).

## Etapa 3 cinematica (2026-12-04)
Mejora parcial aplicada (ver CAMBIOS.md). NO compilado (sin red en el entorno: gradlew no pudo descargar Gradle) y NO probado en Minecraft.
Pendiente: sombra gigante proyectada (render), silueta entre nubes, pasada garantizada sobre el jugador (depende de la IA de vuelo, no modificada), silencio de musica/viento, restauracion explicita ante muerte/desconexion probada, anti-repeticion probada.

## ETAPA 4 (2026-12-04) - codigo escrito, NO compilado, NO probado en Minecraft
Ver CAMBIOS.md. Sonidos: solo vanilla como placeholder (sounds.json no tiene audios de la ballena). Pendiente/conocido: dano visual por texturas (solo humo), animacion de reaccion al golpe en el modelo, cliente: efectos de camara, sonidos propios, ajuste de balance (danos 6/14/18/18), APIs marcadas UNVERIFIED en LeviathanCombat. Siguiente tarea: ETAPA 5.

## ETAPA 5 (2026-12-04) - codigo escrito, NO compilado, NO probado
Ver CAMBIOS.md. Pendiente/limitaciones: la sombra son particulas de humo (no una sombra proyectada por render); la "silueta entre nubes" es solo la apertura global de niebla (revela tambien a los clones); sonidos = vanilla de reemplazo; niebla real depende de LifausFog (no se creo un segundo sistema); APIs sin verificar (sendParticles, hasChunkAt, LightningBolt, hurtMarked); balance de tiempos/danos sin probar; barra de vida sin cambios. Siguiente tarea: ETAPA 6 (no iniciada).

## Correccion cinematica etapas 3 y 5 (2026-12-04) - sin compilar ni probar en juego. Ver CAMBIOS.md.

## ETAPA 6 (2026-12-04) - codigo escrito, NO compilado, NO probado en juego. Ver CAMBIOS.md. Etapa 7 NO iniciada.

## Auditoría 2026-12-07
Endurecimiento aplicado y verificado estáticamente; build real NO posible aquí; ver INFORME_AUDITORIA.md. Ballena: 30%→0% no implementada (piso provisional 15%); árbol↔ballena no conectado (decisión pendiente).

## 2026-12-07 continuación
Ballena Blanca: fases 1-2 (previas, conservadas) + 3 (ojo/herida), 4 (interior) y 5 (árbol/tocón) ESCRITAS; sin compilar y sin probar en Minecraft. Lógica pura probada (FinaleSim 102/102). Detalle y limitaciones: INFORME_BALLENA.md. Clases precompiladas investigadas: CLASES_PRECOMPILADAS.md. Pendiente: primer build real y pruebas del listado 10-16.


## Actualizacion 2026-12-10 (despues del commit 901ba36)
- Validado a mano por el usuario: seis regiones, Santuario, Jardin, barrera y Ballena. No se tocaron.
- Hecho (compila en CI, sin probar en el juego): busqueda escalonada de sitios con motivo persistido y `/rezero retry <region>`; limpieza de vegetacion/arboles/hojas sin soporte (`RegionCleanup`). Detalle en CAMBIOS.md.
- Pendiente: probar visualmente la limpieza (mansion Mathers, templo de Petelgeuse), medir tiempo de generacion, y probar `/rezero retry` en un mundo donde una region quede sin sitio.

- 2026-12-10: RegionBlending implementado (transiciones de arboles, suelos y bordes); ver CAMBIOS.md y PROPUESTA_REGIONBLENDING.md. Pendiente: probarlo en un mundo nuevo (no actua en regiones ya generadas), ajustar probabilidades y medir tiempos.
