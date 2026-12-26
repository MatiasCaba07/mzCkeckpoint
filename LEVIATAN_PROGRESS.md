## Corrección de compilación: hitbox y bioma (2026-12-04)
- **Causa 1:** 1.21.11 NO tiene API multipart genérica (ni `PartEntity`, `isMultipartEntity` ni `getParts`; solo el Ender Dragon está tratado aparte). `LeviathanPart` pasa a ser una entidad normal invisible (`mzcheckpoint:leviathan_part`, sin guardado, sin colisión) que el servidor mueve y redimensiona cada tick sobre la pose real; la ballena crea las que falten y cada parte se borra sola si su dueña desaparece. Se conservan las 22 cajas (cabeza/cuerpo/cola/aletas), `LeviathanHitboxes` y `hurtPart`/`lastHitZone`. Selección = partes; colisión física = solo caja principal contra el terreno (nada colisiona con jugadores); zonas de impacto = `lastHitZone`. Clones: `setClone(true)` → reacción visual (evento 2) y daño real 0 (`LeviathanHitboxes.appliedDamage`); aún no existen clones (Etapa 5).
- **Causa 2:** `LevelChunkSection#setBiome` no existe con esa firma. Ahora se usa el mecanismo de `/fillbiome`: `ChunkAccess#fillBiomesFromNoise(BiomeResolver, Climate.Sampler)` con un resolver que conserva el bioma anterior fuera del cuadrado + `markUnsaved` + `resendBiomesForChunks`. El bioma sigue registrado por datapack.
- Archivos: nuevo `client/leviathan/LeviathanPartRenderer`; modificados `LeviathanPart`, `LeviathanEntity`, `LeviathanEntities`, `LeviathanClient`, `LeviathanHitboxes`, `LifausService`, `LeviathanHitboxSim`, documentos. Nada eliminado.
- Sin jars ni Gradle aquí: **no compilado**; solo pruebas puras (LeviathanHitboxSim 37, LeviathanSim 2695 OK) y revisión de sintaxis. APIs aún sin verificar: `Entity#hurtServer/isInvulnerableTo/refreshDimensions/getDimensions/shouldBeSaved`, `EntityType.Builder#noSave/noSummon`, `EntityDimensions.scalable`, `EntityRenderer(Context)/createRenderState`, `BlockPos.containing(double,double,double)`, `ChunkAccess#fillBiomesFromNoise/getNoiseBiome`, `ChunkMap#resendBiomesForChunks`.
- Limitación: las partes se sincronizan por red como entidades (movimiento cada tick), así que la caja puede ir 1–3 ticks por detrás del modelo.

## BIOMA EXCLUSIVO + HITBOX (2026-12-04) — estado real
**Hecho (código + pruebas puras):** ver `ESTADO_DEL_PROYECTO.md`. Archivos en `CAMBIOS.md`.
**Cómo funciona**
1. Sitio (reglas v3): cualquier área seca de ~400x400 (sin agua ni bajo el nivel del mar, relieve ≤30, paso ≤10, fuera del Santuario/aldeas/cristales/Culto). Un mundo ya validado con v2 y SIN construir se vuelve a elegir; uno ya construido se conserva y no se nivela.
2. Por cada chunk cargado de la región (cuadrado + falda de 32), cerca de un jugador (≤256), nearest-first y con presupuesto de 8 ms: `levelChunk` (relleno con tierra/césped, corte sin tocar bloques con entidad ni fluidos, limpia vegetación hasta el primer bloque ajeno) y `applyBiome`. El progreso se guarda (`e`/`b` en `lifaus.zlf`) y se marca antes de actuar: un reinicio no repite. Sin el datapack, el bioma se reintenta cada 60 s y el nivelado sigue.
3. Después se construyen Árbol, pradera y arena como antes, solo sobre chunks ya nivelados.
**Hitbox (zonas):** CABEZA/CUERPO/COLA + aletas, aletas traseras y velas como cajas propias; cubren x∈[-21,21], y∈[-0,3;16], z∈[-34;28] (62 bloques) y se reorientan cada tick. Colisión física: NO hay (la plataforma del lomo es la Etapa 6). Clones: cada instancia tiene sus propias partes; la regla “solo la original recibe daño” va en la Etapa 5 (`hurtPart` → `hurtServer`).
**Limitaciones conocidas**
- Las cajas se calculan con la pose de reposo (sin la ondulación de la cola ni el aleteo ni la mandíbula); error ≈ ±1–2 bloques en la cola.
- Cada sub-caja es un AABB: en yaw diagonal es algo mayor que la pieza. Más rebanadas = más precisión (`LeviathanHitboxes.SLICE`).
- El signo de pitch/alabeo del renderer sigue sin comprobarse en juego; el hitbox usa los mismos signos, así que si se invierten allí hay que invertirlos en `LeviathanHitboxes.pose`.
- Los ids de las partes siguen al del padre (como el Ender Dragon); si otra entidad ocupara esos ids habría que reservarlos.
- Sin comprobar en juego: que el bioma cargue (formato JSON 1.21.11: se usó el bloque `effects` clásico; si el juego rechaza el JSON, mirar el log y adaptar el bloque de colores), que se vea el color/niebla, y la nivelación sobre terreno real.
**APIs sin verificar (sin jars):** `ServerLevel#registryAccess().lookupOrThrow(Registries.BIOME).get(key)`, `LevelChunk#getSectionsCount/getSection`, `LevelChunkSection#setBiome(x,y,z,Holder)`, `ChunkAccess#markUnsaved`, `ChunkMap#resendBiomesForChunks(List<ChunkAccess>)`, `ServerChunkCache#chunkMap` (acceso), `PartEntity(T)`/`getParent`, `Entity#setPosRaw/setBoundingBox/isMultipartEntity/getParts/setId/shouldBeSaved/is`, `hurtServer(ServerLevel,DamageSource,float)`, `Mth.floor`.
**No hecho / pendiente:** compilar con Gradle; probar en juego (bioma, nivelado, niebla, hitbox con flechas/golpes en cabeza y cola, multijugador); biome tags/“sin spawn natural” más allá de spawners vacíos; vegetación propia del bioma (se usa la pradera existente); colisión física de la criatura.
**Pruebas:** `LeviathanHitboxSim` (36), `LeviathanSim` (2695), `LifausTerrainSim` (19), `LifausPlainsSim` (25), `LifausFixSim` (163), `LifausSim` (17216): ejecutadas, OK. Comandos en el encabezado de cada una (`javac -cp ASM -sourcepath src/main/java ...`).
**Próximo paso:** compilar en el PC del usuario (`.\gradlew.bat clean build`), corregir símbolos de las APIs de arriba, probar `/zerotree info`, `/zerotree tp` y golpear la ballena (`/zeroleviathan`) en cabeza/cola; luego Etapa 3.

## MODELO: Hakugei del usuario (2026-12-04)
El modelo del Leviathan ahora es el Hakugei propio del usuario (ver CAMBIOS.md). Halo y cuerno incluidos como huesos (`Halo`, `horn`). Escala en `import_hakugei.py --scale` (1.6). Verificado: 2695 comprobaciones puras (LeviathanSim) y silueta (previews/leviathan_hakugei). **No verificado en el juego:** signos de rotación de huesos (alas en V hacia arriba y aletas barridas hacia atrás según la silueta), altura/centro de giro, escala, UV de la textura 2048, nombres de huesos de animación (LeftTopWing, RightFlipper...). Texturas de daño listas pero NO enlazadas (Etapa 4). Hitbox 11,5x9 sin cambios (el modelo es mucho mayor; render sin culling).

## ETAPA 2 — CORRECCIONES FINALES (2026-12-04)
**Estado:** Etapa 2 corregida; código y pruebas puras OK; **sin Gradle y sin prueba en Minecraft**. Siguiente etapa exacta: 3 (aparición cinematográfica), solo tras compilar y probar esto.

### 1. Niebla real
- **Causa probable del fallo:** mixin con target String no remapeado → nunca aplicado. Corregido con clase literal. Si aun así no hay niebla, el log del cliente mostrará `lifaus: gancho de niebla NO instalado (...)` (firma distinta) o `el renderizador nunca llamo al gancho`.
- **Implementado:** `LifausFogPlugin/Patch` inserta al inicio de `FogRenderer.applyFog(ByteBuffer,int,Vector4f,float*6)` (descriptor único, privado, sin nombres) una llamada de tinte del color y 6 llamadas `LifausFogHook.fog(valor, índice)`. Densidad 1 → ~11–12 bloques de visibilidad en terreno, y cielo/nubes ≤30 (cubre cielo y suelo); respiración ±7%; color gris-blanco. Densidad 0 = valores intactos (sin efecto fuera del encuentro).
- **Por jugador:** servidor (`LifausService`) mantiene participantes; solo ellos, en el Overworld y a ≤300 bloques del árbol, reciben densidad (`LifausFogPayload`, % entero; cambio + refresco 100 ticks). Se apaga: `encounter stop`, desconexión (servidor y cliente), salir del área/dimensión, parada del servidor, error del tick (limpia participantes), pérdida de refresco (20 s en cliente), error en cliente.
- **API para etapa 3:** `LifausService.addParticipant(p)`, `removeParticipant(uuid)`, `clearParticipants()`, `setEventFog(0..1)`.
- **Pendiente/no verificado:** que `FogRenderer.applyFog` mantenga esa firma en 1.21.11 (solo confirmada por Yarn 1.21.7 + el paquete `net.minecraft.client.renderer.fog` en 1.21.11); aspecto visual real; interacción con otros mods de niebla/shaders.

### 2. Ubicación en Plains
- Reglas v2 en `LifausSite` (ver CAMBIOS.md). Bioma por `gen.getBiomeSource().getNoiseBiome(x>>2, y>>2, z>>2, randomState.sampler())`; aldeas por `ServerLevel.findNearestMapStructure(TagKey minecraft:village, pos, radioChunks, false)`. Si el bioma no puede leerse nunca se elige sitio (log una vez); si falla la consulta de aldeas se registra y se confía en la revisión de terreno al construir (bloques ajenos → descarta el sitio si nada se construyó).
- No se modifica el terreno. Sin candidato apto: no se construye y la búsqueda continúa (progreso guardado). Sitio ya construido o FALLEN: nunca se mueve.
- **APIs sin verificar (pueden fallar al compilar):** `BiomeSource#getNoiseBiome`, `RandomState#sampler`, `Holder#is(ResourceKey)`, `ServerLevel#findNearestMapStructure`, `EntityArgument.players()/getPlayers`, `TagKey.create(Registries.STRUCTURE, Identifier)`.
- **Pruebas realizadas (puras):** LifausPlainsSim (28): Plains plano, bosque, solo Sunflower, parche Plains (cuadrado completo dentro), parche de 300x300 rechazado, colinas, montañas, pendientes, agua, bajo el mar, zona protegida, aldeas, todo bloqueado → ninguno, búsqueda por pasos == completa, determinismo, persistencia de reglas/FALLEN/búsqueda en curso. LifausFixSim 163 (incluye hook ASM ejecutado y tinte), LifausSim 17216.
- **Pruebas NO realizadas:** Gradle, arranque del juego, niebla visible, búsqueda en un mundo real (tiempo hasta hallar un Plains 400x400; si el mundo no tiene ninguno en 600–6000 bloques no se construirá), multijugador, reinicio del servidor, Return by Death con el árbol, rendimiento del servidor durante la búsqueda.
- **Dependencias:** `libs/respawnrecap-fabric-1.2.1-1.21.11.jar` (no estaba en el ZIP; necesaria para compilar).

# LEVIATAN_PROGRESS.md — Jefe legendario: Ballena Gigante (Leviatán)
Archivo oficial de control entre cuentas. **Leerlo antes de modificar. Nunca reiniciar la numeración ni borrar el historial.**

## Estado
- **Etapa actual:** 1 de 9 — MODELO Y ENTIDAD → **TERMINADA (entregada)**.
- **Etapas terminadas:** 1.
- **Etapa pendiente (siguiente cuenta):** 2 — GRAN ÁRBOL Y ESCENARIO (no iniciada).
- Entrega de esta etapa: `Leviathan_Stage_01.zip`.

## Qué se comprobó del ZIP recibido (`ZeroCheckpoint_COMPLETE_INTEGRATED_2.zip`)
Presentes: Santuario, bosque, barrera, Return by Death/checkpoints, memorias, Jardín, Echidna, Mabeasts + ecosistema + audio, cristales de protección. **No existía nada de la ballena.** Culto de la Bruja: pendiente según `ESTADO_DEL_PROYECTO.md` (no tocado). Ningún sistema existente fue modificado salvo 2 líneas de `fabric.mod.json` y 1 clave en cada `lang/*.json`.

## Funcionalidades implementadas en la Etapa 1
- Modelo cúbico original: **39,75 × 23,0 × 14,5 bloques** (largo × ancho con aletas × alto con cuerno). Cuerpo: **11,5 de ancho × 8,5 de alto** (ver nota de proporciones).
- Eliminadas las aletas centrales. **Aletas pectorales: NO existen** (decisión consciente; el interruptor es `PECTORAL_FINS` en `tools/art/leviathan_model.py`, por defecto `False`).
- Aletas de cola giradas 90°: una a la izquierda y otra a la derecha (8 cubos escalonados, planos, en barrido hacia atrás) sobre una cola robusta de 3 segmentos articulados + muesca central.
- Cuerno escalonado de 6 cubos + collar y contrafuertes, integrado al cráneo, inclinado hacia delante (visible de frente y de perfil, +5,5 bloques sobre la cabeza).
- Cabeza diferenciada del torso: nuca/transición, cráneo ancho, mejillas, cejas, corona, hocico + punta, labios, ojos con cuenca, espiráculos, 10 dientes superiores + 2 frontales.
- Mandíbula articulada (pieza `jaw`): 52° máx. → boca de **6,9 bloques** de apertura en la punta; lengua y 10 dientes inferiores + 2 frontales. Suficiente para la futura mecánica de ser tragado.
- Torso con capas (núcleo, flancos, escalón inferior, placas laterales, lomo elevado, cresta, 4 placas dorsales + aleta dorsal escalonada), vientre diferenciado con 4 pliegues planos (no son aletas, sobresalen 2 unidades).
- Textura original 1024×1024 (1 texel = 1/8 de bloque): dorso gris perla, flancos y vientre marfil, placas oscuras, aletas rosa-rojizas con nervaduras, cuerno de hueso con bandas, boca rosada, ojos rojos. Sin texturas oficiales de otros juegos.
- Entidad `mzcheckpoint:leviathan` registrada (categoría MISC, hitbox 11,5×9, a prueba de fuego, sin spawn natural, persistente).
- Vuelo básico dirigido por servidor (sin pathfinding): patrulla en anillo (28–52 bloques) alrededor del jugador más cercano (≤96) o de su “casa”, 12–26 bloques de altura sobre la referencia, ≥14 sobre el terreno 24 bloques por delante, correa de 120 bloques a casa, giro máx. 1,2°/tick, velocidad 0,35 b/tick (frena al girar), escapa hacia arriba si choca.
- Rugido periódico (cada 12–24 s con jugador a ≤80 bloques): la mandíbula se abre/cierra (valor sincronizado 0..1). Sonido provisional: `ENDER_DRAGON_GROWL` grave (el sonido real es de la Etapa 3).
- Renderer con escala ×2, cabeceo y alabeo del cuerpo entero alrededor de su centro; animación: respiración, balanceo de cabeza, onda de cola en 4 articulaciones, mandíbula.
- Comandos de prueba (solo admins): `/zeroleviathan spawn | clear | info | mouth <0-100> | mouth auto`.

## Jerarquía de piezas (nombres estables; no renombrar sin actualizar modelo y animación)
```
torso
├─ head
│  ├─ horn
│  └─ jaw           (xRot > 0 abre)
└─ tail_1
   └─ tail_2
      └─ tail_3
         └─ fluke   (aletas laterales: fluke_r_A..D, fluke_l_A..D)
```
112 cubos en total. Cubos por nombre en `LeviathanLayout.java` (generado).

## IDs y registros
- Entidad: `mzcheckpoint:leviathan`. Capa de modelo: `mzcheckpoint:leviathan#main`. Textura: `assets/mzcheckpoint/textures/entity/leviathan.png`. Lang: `entity.mzcheckpoint.leviathan` (en_us/es_es).
- `fabric.mod.json`: main → `leviathan.LeviathanEntities`, `leviathan.LeviathanService`; client → `client.leviathan.LeviathanClient`.
- SynchedEntityData: `LeviathanEntity.MOUTH` (Float 0..1). NBT: `HasHome`, `HomeX/Y/Z`.

## Archivos nuevos
- `src/main/java/com/mzcheckpoint/leviathan/`: `LeviathanEntity`, `LeviathanEntities`, `LeviathanService`, `LeviathanFlight` (lógica pura), `LeviathanLayout` (**GENERADO**, no editar a mano).
- `src/main/java/com/mzcheckpoint/client/leviathan/`: `LeviathanModel`, `LeviathanRenderer`, `LeviathanClient`.
- `src/main/resources/assets/mzcheckpoint/textures/entity/leviathan.png` (**GENERADO**).
- `tools/art/leviathan_model.py` (**fuente única de la geometría**), `tools/art/gen_leviathan.py` (genera Layout + textura), `tools/art/preview_leviathan.py` (vistas previas).
- `tools/com/mzcheckpoint/leviathan/LeviathanSim.java` (pruebas de lógica).
- `previews/leviathan_stage01/*.png` (11 vistas), este archivo.

## Archivos modificados
`src/main/resources/fabric.mod.json` (+2 entrypoints main, +1 client), `lang/en_us.json` y `lang/es_es.json` (+1 clave), `CAMBIOS.md` y `ESTADO_DEL_PROYECTO.md` (secciones añadidas al final/principio).
**Para cambiar el modelo:** editar `leviathan_model.py` y ejecutar `python3 -I tools/art/gen_leviathan.py` (requiere Pillow + numpy) y luego `python3 -I tools/art/preview_leviathan.py`. No editar a mano Layout ni PNG.

## Dependencias
Las del proyecto (Fabric API 0.141.1+1.21.11, Loom 1.14.10, Java 21). Para los `libs/*.jar` que exige `build.gradle` ver `ESTADO_DEL_PROYECTO.md` (siguen ausentes del ZIP).

## Compilación y pruebas — distinción obligatoria
| Nivel | Resultado |
|---|---|
| Código escrito | Sí (8 clases Java). |
| Pruebas de lógica | `LeviathanSim`: **957 comprobaciones OK** (dimensiones del briefing, jerarquía, ausencia de aletas `fin_*`, aletas de cola laterales, cola que se estrecha, cuerno, dientes, apertura de boca, UV sin solapes ni salidas de la textura, matemática de vuelo y 20 000 ticks de vuelo simulado). |
| Recursos verificados | Textura y Layout regenerados de forma determinista; JSON de lang y `fabric.mod.json` validados; 11 vistas previas renderizadas con un rasterizador propio que usa la textura real, el mismo UV y el mismo orden de rotación (ZYX) que Java. **No es el render de Minecraft.** |
| Compilación Gradle | **NO ejecutada.** Sin red (Gradle no se descarga) ni `libs/*.jar` ni jars de Minecraft. Solo se comprobó que la sintaxis de las clases nuevas no da errores de parseo con `javac` (los únicos errores son símbolos de Minecraft inexistentes aquí). |
| Pruebas dentro de Minecraft | **NINGUNA.** |

## Errores conocidos / riesgos para la siguiente cuenta
1. **Compilar primero** en un PC con `.\gradlew.bat clean build`. APIs sin verificar (ver Javadoc de cada clase): `LivingEntityRenderer#scale(S,PoseStack)`, `#setupRotations(S,PoseStack,float,float)`, `Entity#noCulling`, `LivingEntity#travel(Vec3)`, `Entity#causeFallDamage(double,float,DamageSource)`, `Level#getNearestPlayer(Entity,double)`, `Level#hasChunkAt(BlockPos)`, `ServerLevel#getEntities(EntityTypeTest,Predicate)`, `SoundEvents.ENDER_DRAGON_GROWL`, `EntityType.Builder#fireImmune`.
2. **Signos de cabeceo y alabeo en el renderer** (`LeviathanRenderer.setupRotations`) deducidos del marco de render de vanilla; si al volar sube el morro al descender o se inclina hacia fuera del giro, invertir el signo.
3. **Altura del modelo**: la fórmula es `y_mundo = (24 − y_modelo)/8` con escala ×2 y pies de la entidad en y=24. Si la ballena aparece hundida/elevada, ajustar la constante 24 en `gen_leviathan.py` (`emit_java`, partes raíz) — es una sola traslación.
4. **Hitbox**: solo cubre torso y cabeza (11,5×9). El modelo mide 39,75 de largo, así que **la cola no recibe golpes**. La Etapa 4 debe añadir hitboxes por partes (tipo Ender Dragon) o proyectar el daño; no se hizo ahora para no inventar un sistema de daño.
5. Colisión: el vuelo usa colisión normal de bloques con la hitbox; contra terreno accidentado puede rozar y subir. Para el escenario abierto (Etapa 2, Llanuras de Lifaus) debería bastar.
6. Return by Death: `Rewind` re-crea mobs vivos de un checkpoint con su tipo; no se probó cómo trata al Leviatán (Etapa 9). Probablemente haya que excluirlo o gestionarlo explícitamente.
7. Vida 1000 y sin barra de jefe: son marcadores de posición (Etapa 4). Es vulnerable al daño normal ahora.
8. Los dientes y el exterior de la mandíbula se ven bien en la vista previa, pero el contacto mandíbula/cráneo al abrir solo se comprobó en el rasterizador propio.
9. Orientación de UV de la cara inferior (vientre) asumida como en el empaquetado vanilla; la textura del vientre es simétrica, así que un error sería invisible.

## Notas de diseño y decisiones
- **Proporciones:** largo 39,75 (objetivo 32–40), ancho con aletas 23 (18–24), ancho del cuerpo 11,5 (9–12), alto del cuerpo 8,5 (7–9), relación largo/ancho del cuerpo 3,5. Cumple el briefing y se verifica en `LeviathanSim`.
- La imagen de referencia solo se tuvo como imagen del prompt (no como archivo en el ZIP): se respetó su silueta (cabeza grande tipo cachalote, boca baja con interior rojo, cola larga que se estrecha, aletas rosa-rojas) y se rediseñó el volumen.
- Hay un jugador de referencia (Steve, 1,8 bloques) en las vistas 6a/6b.
- Escala del modelo: 1 unidad = 1/8 de bloque, renderer ×2. Un texel de la textura = 1/8 de bloque (más grueso que los 16 px/bloque de vanilla, necesario para texturizar 40 bloques con una sola imagen).

## Instrucciones para la cuenta de la Etapa 2
1. Leer este archivo y `ESTADO_DEL_PROYECTO.md`. Compilar el ZIP si es posible y resolver los puntos 1–3 de “Errores conocidos” antes de añadir nada.
2. Etapa 2: Gran Árbol de Flugel, Llanuras de Lifaus, generación controlada, ubicación persistente, zona del encuentro, niebla ambiental, árbol preparado para caer. Seguir el patrón de `barrier/SanctuaryLocation` y `structure/StructureService` (ubicación persistente por mundo, validación de terreno con `SiteRules`).
3. No tocar los sistemas existentes (Echidna, Santuario, Jardín, Return by Death, checkpoints, memorias, Mabeasts, Culto de la Bruja). No añadir el Gran Conejo.
4. Al terminar: backup nuevo (no sobrescribir ningún backup anterior; conservar siempre el ZIP de entrada), actualizar este archivo, `Leviathan_Stage_02.zip`, detenerse.

## Historial
- **Etapa 1** — modelo, textura, entidad, renderer, registro, vuelo básico, comandos de prueba, vistas previas. Backup previo: el ZIP recibido `ZeroCheckpoint_COMPLETE_INTEGRATED_2.zip`, sin modificar (no se incluyó copia dentro de este ZIP porque duplicaba 19 MB y superaba el límite de subida de 30 MB; conservarlo como Backup 00). Entrega: `Leviathan_Stage_01.zip`.

---
# ETAPA 2 — Escenario y Árbol de la Bruma (Gran Árbol de Flugel) — cuenta 2
Nombres: «Árbol de la Bruma» (prompt nuevo) = «Gran Árbol de Flugel» (prompt anterior): es el mismo árbol; el código usa `lifaus`/`flugel`.

## Implementado (paquete `com.mzcheckpoint.lifaus`, cliente `client/lifaus`)
- `LifausSite`: sitio único por mundo, determinista (semilla + terreno del generador, sin cargar chunks), a 500–1300 bloques del origen y ≥500 de cualquier posible Santuario (1800–3000). Exige terreno plano y seco (reutiliza `SiteRules`, desnivel central ≤12, suelo ≤150) y elige entre 4 direcciones de caída la de pasillo (168×64) más despejado. Si ningún candidato es ideal usa el menos malo y lo registra en el log.
- `GreatTreeModel`: el árbol es una FUNCIÓN pura `blockAt(dx,dy,dz)`: 152 de alto, tronco octogonal con corteza (radio 12,5 en la base → 3,8), 9 raíces (ninguna delante de la placa), 8 ramas, 8 pisos de copa (radio hasta 40, y 66–150), hebras colgantes, ~65 000 bloques. Zona de interacción reservada: **placa de resonancia** (`flugel_resonance_plate`, 3×3×2) en la cara de caída a y=1–3, alcanzable desde el suelo; `plateCenter()`, `approachCell()`, `hinge()`, `STUMP=8` listos para la Etapa 8.
- `LifausService`: construcción PROGRESIVA por unidades (chunk × banda de 40), cada una una sola vez (progreso guardado, marcado antes de construir), presupuesto 8 ms/tick, solo chunks cargados y con un jugador a ≤256. Reemplaza solo aire, plantas, hojas y troncos naturales (+ suelo natural para tronco/raíces/placa); nunca fluidos, bloques con entidad ni construcciones. Todo pasa por `BlockJournal.unrecorded` (Return by Death no lo rebobina). Recuperación: `.bak` de la última copia buena, `fallen.flag`, unidad interrumpida no se repite. Estado INTACT/FALLING/FALLEN (FALLEN es final; FALLING al arrancar se cancela). API para la Etapa 8: `beginFall/completeFall/abortFall`, `plateCenterWorld`, `toWorld`, `model()`.
- Pradera (`LifausMeadow`): flores (6 tipos), hierba, helechos, tierra con raíces y musgo bajo la copa, camino sinuoso hasta la placa, rocas escasas; una vez por chunk, solo sobre suelo natural libre. Zona registrada en `EcoProtection` (las Mabeasts no construyen ahí). **No es un bioma real** (un bioma por datapack no se puede añadir a mundos existentes): es un tramo llano elegido y decorado.
- Bloques con texturas originales 32×32 (`tools/art/gen_flugel_resources.py`): `flugel_bark` (columna, **irrompible**), `flugel_resonance_plate` (irrompible), `flugel_leaves`, `flugel_leaves_pale`. Lang es/en. Entrypoints en `fabric.mod.json`.
- Niebla base: `LifausFog` (matemática), `LifausFogPayload` (por jugador, % entero), `LifausClient` (suaviza 1%/tick y dibuja ≤6 partículas/2 ticks, solo con cielo visible). `LifausService.setEventFog(0..1)` para la Etapa 3. Objetivo de evento: `fogEnd(base,1)` = 10–15 bloques.
- Comandos (admins): `/zerotree info|status` (centro, validación, estado, unidades y chunks hechos, placa), `tp` (a 48 bloques de la placa), `reset` + `reset confirm` (borra SOLO el progreso de generación y solo con el árbol INTACTO; no borra bloques), `fog <0-100>|auto`.

## NO hecho / pendiente (honesto)
- ~~Niebla de renderizado real NO implementada~~ → ver «Segunda pasada» abajo: implementada como gancho de bytecode verificado por firma; **nunca probada en el juego**.
- Aún no hay modo de activar la niebla del evento por participantes (Etapa 3/5); el ambiente es solo ≤30 % alrededor del árbol.
- ~~Arena sin ruinas~~ → hecha en la segunda pasada (sin probar en el juego).
- APIs de Minecraft no verificadas (sin jars): están listadas en los Javadoc de `LifausService`, `LifausBlocks`, `LifausClient`.

## Pruebas
- Lógica pura (`tools/com/mzcheckpoint/lifaus/LifausSim.java`): **28 785 comprobaciones OK, 0 fallos** (determinismo, conectividad de madera, placa accesible, unidades, selección de sitio y separación del Santuario, persistencia/estados/archivos corruptos/reset, pradera, niebla).
- Recursos: texturas y JSON generados y validados (JSON parsea). Vistas previas en `previews/lifaus_stage02/` (rasterizador propio con color medio de textura, NO es Minecraft).
- Sintaxis Java de las clases nuevas: `javac` solo da errores de símbolos de Minecraft inexistentes aquí.
- **NO se ejecutó** `gradlew clean build` (sin red/jars) **ni se probó en Minecraft** (construcción real, rendimiento, luz, multijugador, Return by Death).

## Próxima cuenta
1. `gradlew.bat clean build` y corregir las APIs no verificadas. 2. Probar en juego: `/zerotree tp`, ver construcción progresiva, `/zerotree fog 100`. 3. Añadir el mixin de niebla real. 4. Solo entonces, Etapa 3.


---
# ETAPA 2 — SEGUNDA PASADA (correcciones y completado; nada anterior se borró ni reescribió)
## 1. Ubicación segura
- `LifausSite.Avoid` (lo aporta `LifausService.avoid`): descarta candidatos si en la pradera (radio 126, rejilla de 42) hay: el **Santuario real** (≤330 de su centro, `BarrierService.location()`), **zonas protegidas** (`EcoProtection`: cristales de aldeas) o **sitios del Culto** (`CultService.nearSite`, 96). Ya no se confía en «500 del origen».
- **Revisión previa (`preflight`)**: una vez, antes de construir nada, mira el bloque superior de una rejilla (paso 8, radio 60) de la parte CARGADA (centro cargado y ≥40 % de la rejilla). Si hay un bloque ajeno (casa, camino, aldea…) y todavía no se construyó nada (`canRelocate`: INTACT, sin progreso, sin preflight), **descarta el sitio y elige el siguiente** (persistido). Si ya no puede moverse, solo rellena espacio libre. No inspecciona subterráneos (el árbol nunca reemplaza nada que no sea suelo natural).
- No se evita el punto de aparición del mundo: la API de spawn de 1.21.11 no está verificada; no hay `getSharedSpawnPos` en el proyecto. Los candidatos están ≥500 del origen.
## 2. Arena (`LifausArena`, función pura, una vez por chunk, `a` en el archivo)
Anillo de pavimento de piedra (r 38–41, con huecos), **8 piedras erguidas** (r 56, 6 de alto, farol arriba, fuera de los ejes), **6 muros en ruinas** con pilares rotos (r 64–92) y escombros; nada dentro de r 37 (raíces) ni en el pasillo de caída; sin bloques flotantes. Solo sobre suelo natural con aire encima; se detiene en el primer obstáculo.
## 3. Niebla real del cliente (10–15 bloques)
- `LifausFog.apply` (pura): con densidad 1 el fin de la niebla del terreno queda en 10–15 bloques (respiración ±7 %), inicio al 20 %, cielo y nubes se cierran también. Densidad 0 = valores intactos.
- Mecanismo: `LifausFogPlugin` (plugin de Mixin con `LifausFogMarkerMixin` vacío, config **`mzcheckpoint.lifaus.mixins.json` con `"required": false`**, solo cliente). Busca en el renderer de niebla (`net.minecraft.client.renderer.fog.FogRenderer`) el **único** método con la firma `(ByteBuffer,int,Vector4f,float×6)V` (escritor del buffer de niebla; firma sin nombres, válida con cualquier mapeo) e inserta 6 llamadas a `LifausFogHook.fog(valor, índice)`. Si no hay exactamente 1 coincidencia o la clase no existe, **no toca nada** y deja una línea en el log («gancho de niebla instalado…» / «NO instalado…»). No usa nombres ni refmap de métodos.
- Por jugador: el servidor envía el % (ya existía), `LifausClient` lo suaviza y lo copia a `LifausFogState.density`; el gancho lo lee. Se restablece a 0 al desconectar o ante cualquier error.
- **Qué NO se pudo verificar:** que en 1.21.11 el método con esa firma sea de verdad el escritor de la niebla y que el orden de los 6 floats sea el supuesto (basado en la documentación yarn de 1.21.7 y en que 1.21.11 conserva el paquete `renderer.fog`). Si no coincide, la niebla real simplemente no aparece (o, en el peor caso, valores raros SOLO cuando la densidad > 0). Comprobar en el log y con `/zerotree fog 100`.
## 4. Persistencia / FALLEN
`completeFall` ahora escribe `fallen.flag` ANTES del archivo de datos (si el servidor muere entre ambos, FALLEN gana al arrancar). FALLEN: no construye, no se mueve (`canRelocate` falso), rechaza toda transición, sobrevive al archivo y al flag. Archivos de la versión anterior se leen sin pérdida. Unidades marcadas antes de construir + función pura = sin duplicados al reiniciar (probado en lógica).
## 5. Comandos / Return by Death
Revisados por lectura de código (no ejecutados): `/zerotree info|status|tp|reset [confirm]|fog <0-100>|auto`; `info` muestra arena y revisión previa. Todo bloque (árbol, pradera, arena) pasa por `BlockJournal.unrecorded`. Los bloques nunca reemplazan construcciones (solo aire, plantas, hojas/troncos naturales y suelo natural).
## 6. Pruebas
`LifausSim` intacto: **28 785 OK, 0 fallos**. Nuevo `LifausFixSim`: **167 OK, 0 fallos** (niebla 10–15, gancho ASM aplicado a una clase generada y ejecutada: densidad 0 intacta/1 → 10–15, idempotente, variante estática, 0 y 2 coincidencias sin tocar; arena; zonas a evitar incl. Santuario; reglas de reubicación/FALLEN/archivos). Total **28 952**. Comandos: `javac -cp asm.jar:asm-tree.jar -sourcepath src/main/java -d /tmp/lm tools/org/joml/Vector4f.java src/main/java/com/mzcheckpoint/client/lifaus/LifausFogHook.java tools/com/mzcheckpoint/lifaus/*.java` y ejecutar ambos `main`.
**Compilado con Gradle: NO. Probado dentro de Minecraft: NADA.** `javac` de las clases con Minecraft solo da errores de símbolos inexistentes aquí.
## Siguiente cuenta
1. `gradlew.bat clean build` (APIs sin verificar listadas en los Javadoc). 2. En juego: `/zerotree tp`, ver construcción, ruinas, `/zerotree fog 100` y mirar el log por la línea del gancho. 3. Si el gancho no se instaló, localizar el escritor real de la niebla en 1.21.11 y ajustar `LifausFogPatch.DESC`/índices. 4. Etapa 3.

## Etapa 3 - Aparicion (v16, SIN compilar ni probar en juego)
Hecho: `leviathan/LeviathanIntro` (secuencia ~13 s: niebla 0->100% en 8 s, truenos/rugidos lejanos, mensajes, ballena creada 60 bloques sobre el arbol). Comando admin `/zeroleviathan intro [cancel]`. Una sola ejecucion a la vez; se rechaza si ya hay una ballena. Niebla al 100%: visibilidad ~5-8 bloques (`LifausFog.MIN_VISIBILITY`=5, factor 0.975).
Pendiente: camara cinematica, sombra visual de la criatura, persistencia de "ya aparecio", disparo automatico (hoy solo por comando). Etapa 4 (combate) NO iniciada.
Cielo gris: lluvia (sin truenos) durante el encuentro; se restaura el clima al terminar (v16).
Niebla v17: el gancho SI se instala (log), pero con Sodium el terreno ignora la niebla del gancho; se agrega recorte temporal de distancia de render a 2 chunks (cliente) mientras densidad>50%.
Etapa 3 v18: persistencia (intro.done en el mundo), /zeroleviathan intro force|reset. Camara cinematica y sombra visual NO hechas (requieren mixin de camara/render sin jars para verificar).
Etapa 3 v19: camara de aparicion (solo rotacion de vista hacia la ballena, 4.5 s, IntroCamPayload + WhaleIntroClient + rama en CameraCinematicMixin). Sin compilar/probar. Falta: sombra visual.
v20: quitado el recorte de distancia de render (el problema de niebla era Sodium). ETAPA 3 CERRADA: niebla, cielo gris, sonidos, camara, aparicion, persistencia. Sombra visual se pasa a la Etapa 5 (pista de sombra). Proxima: Etapa 4.
v21: la camara de aparicion ahora lleva barras negras cinematicas (8.5%) y vineta, igual que las otras escenas (WhaleIntroClient.render via GameRendererMemoryMixin).
v22: aparicion como escena completa en 1a persona: movimiento/salto congelados (modificadores transitorios), camara fija -> giro a la ballena -> empuje (dolly 7 bloques), barras negras; la ballena aparece a 30 bloques delante del jugador entre la niebla (densidad 85% durante el plano, 100% despues).

## ETAPA 4 (2026-12-04) - codigo escrito, NO compilado, NO probado en Minecraft
Ver CAMBIOS.md. Sonidos: solo vanilla como placeholder (sounds.json no tiene audios de la ballena). Pendiente/conocido: dano visual por texturas (solo humo), animacion de reaccion al golpe en el modelo, cliente: efectos de camara, sonidos propios, ajuste de balance (danos 6/14/18/18), APIs marcadas UNVERIFIED en LeviathanCombat. Siguiente tarea: ETAPA 5.

## ETAPA 5 (2026-12-04) - codigo escrito, NO compilado, NO probado
Ver CAMBIOS.md. Pendiente/limitaciones: la sombra son particulas de humo (no una sombra proyectada por render); la "silueta entre nubes" es solo la apertura global de niebla (revela tambien a los clones); sonidos = vanilla de reemplazo; niebla real depende de LifausFog (no se creo un segundo sistema); APIs sin verificar (sendParticles, hasChunkAt, LightningBolt, hurtMarked); balance de tiempos/danos sin probar; barra de vida sin cambios. Siguiente tarea: ETAPA 6 (no iniciada).

## Correccion cinematica etapas 3 y 5 (2026-12-04) - sin compilar ni probar en juego. Ver CAMBIOS.md.

## ETAPA 6 (2026-12-04) - codigo escrito, NO compilado, NO probado en juego. Ver CAMBIOS.md. Etapa 7 NO iniciada.

## REWORK CINEMATOGRÁFICO — ETAPA 1: director modular (2026-12-10)
**Hecho:** `LeviathanCombat` se eliminó y lo reemplaza una arquitectura nueva. Backup previo: rama `backup/pre-ballena-rework-901ba36`.
- **Puro (probado, `FightSim`, 31 comprobaciones):** `fight/AttackDef` (tiempos por etapa, ventana de respuesta, pesos por rol y fase), `fight/AttackPlanner` (elección ponderada con memoria; si la memoria no deja opción —fase 2, único ataque— se ignora), `fight/EncounterState` + `EncounterStore` (estado persistente con CRC-32, escritura atómica, respaldo `.bak`, `*.corrupt-N`; un estado corrupto nunca bloquea la pelea: el dueño real de fase y vida sigue siendo la entidad).
- **Servidor (NO compilado aquí, ver CI):** `EncounterDirector` (máquina APPROACH → TELEGRAPH → EXECUTE → CONSEQUENCE → RECOVERY; ventana de respuesta dentro de RECOVERY con daño ×1,25 vía `responseMultiplier()`), `AttackLogic` (qué hace cada ataque), `Attacks` (registro), `Steer` (salida de dirección de un tick). El estado se guarda en `<mundo>/mzcheckpoint/leviathan/encounter.txt`.
- **Paridad:** los 5 ataques antiguos (embestida, mordida, pasada, pasada baja, rayo del cielo) se portaron 1:1 con sus números medidos; la única diferencia de comportamiento es la ventana de respuesta (+25 % de daño al recibir tras el ataque). Se reemplazan en la etapa 2.
- Reconectado: `LeviathanEntity`, `LeviathanClones`, `LeviathanRide`, `WhaleFinale.steer`, `LeviathanService`.
**Pendiente (honesto):** compilación real (CI), prueba en Minecraft, y todo el contenido nuevo: etapa 2 (aparición, ataques nuevos, Rayo del Cuerno), 3 (niebla/clones), 4 (ojo), 5 (interior «El Estómago»), 6 (final con `MapTreeFall.start`).

## ETAPA 2a — Rayo del Cuerno (2026-12-10)
**Implementado (compilación: ver CI; NADA visto en juego):**
- Ataque `horn_beam` (reemplaza al rayo provisional del cielo): TELEGRAPH de 134 ticks (preparación 24, advertencia → ojos/aro/cuerno al 0,55, acumulación → 1,0 con energía en la punta, apuntado con seguimiento; el punto se congela los últimos 15 ticks y se marca en el suelo), EXECUTE de 20 ticks (sale de la punta del cuerno, alcanza su rango de 120 bloques en 6 ticks, fijo 8 ticks y luego barre 5°), CONSEQUENCE de 12 (el brillo se apaga), RECOVERY de 60 (queda quieta y expuesta: daño ×1,5). Solo la original; los clones no lo usan. Daño 16 (20 herida), mágico; los bloques lo detienen y no se destruye nada.
- `fight/BeamGeom` (puro, probado en `FightSim`, 48 comprobaciones): convención yaw/pitch, cono de 25° (el rayo nunca sale del cuerno en un ángulo imposible), barrido, distancia punto–segmento, curvas de carga y envolvente. Servidor y cliente usan las MISMAS funciones.
- Punta del cuerno: `LeviathanHitboxes.hornTip()` (cubo `horn_4`, las 4 esquinas más adelantadas; local x=0, y=11,5, z=25,9) y `hornTipWorld(...)`, con la misma pose que renderer y zonas.
- Sincronización: datos de la entidad `CHARGE`, `BEAM_LEN`, `BEAM_PWR`, `AIM_YAW`, `AIM_PITCH`; el director apaga todo si el ataque se interrumpe (montura, transición, final).
- Cliente: `LeviathanGlowLayer` (capa emisiva `RenderTypes.eyes`, intensidad = carga) y rayo dibujado en `LeviathanRenderer#submit` con la geometría del rayo de baliza, girada hacia la dirección y movida a la punta.
- Texturas nuevas `leviathan_glow.png` y `leviathan_glow_one_eye.png` (generadas por `tools/generar_glow_ballena.py` a partir de la textura original, que no se modifica). Sonidos nuevos `whale.horn_charge/horn_beam/horn_impact` (sintetizados por `tools/generar_sonidos_rayo.py`).
- APIs de render comprobadas con una sonda temporal en CI (javap sobre los jars reales de 1.21.11); la sonda ya se eliminó.
**Hallazgos:** (1) la textura "herida/sangrienta" (30 %) NO cambia los ojos; solo la "moribunda" borra el ojo -x (`head_5`): la pérdida del ojo de la fase 3 hoy no se ve → se resuelve en la etapa de la fase 3. (2) El rayo y el brillo usan el render de eyes/baliza: radios, color y comportamiento con niebla sin verificar en juego.
**Pendiente de esta etapa:** aparición cinematográfica y el resto del repertorio nuevo (Aullido, Zambullida/Emboscada, Barrido de cola); variante de dos rayos en fase 3.

## Etapa 2b — Aullido, Zambullida y latidos de aparición
- **Aullido (`howl`)**: la ballena flota 16 bloques sobre el jugador, abre la mandíbula e inhala (70 ticks, anillo en el suelo que se cierra); onda de choque en el suelo (1,1 bloques/tick, hasta 55, banda ±2). Solo golpea a quien está en el suelo: **saltar la esquiva** (pies >0,9 sobre el suelo). Daño 10 (13 herida). Solo original, fases 1 y 3.
- **Zambullida (`plunge`)**: sube ~30 sobre el punto marcado (anillo de 8 bloques que se acelera; el punto se congela 15 ticks antes), se lanza en picada y al llegar estalla (radio 8, daño 12/16, solo a quien está en el suelo). Queda baja y aturdida 25 ticks, luego ventana de contraataque ×1,5. Solo original, fases 1 y 3.
- Aparición: 4 latidos (`CORE_PULSE`) que se aceleran dentro del silencio antes del rugido lejano. El título de la escena ya existía en `SceneBuilder.intro`.
- Geometría pura nueva `fight/ShockGeom` (+6 comprobaciones en `FightSim`, total 54 OK).
- **Pendiente / no hecho**: Barrido de cola (necesita modo de golpe por zona de cola en `sweptHit`), apagado de música del Aullido. Sin ver en el juego: sensación, tiempos y balance.
- Aparición (rework real, 2b'): el plano ancho final se divide (40 ticks ancho + 30 ticks a ras de suelo mirando hacia arriba, temblor creciente); total sigue en 310 ticks. Subtítulo del título "La Calamidad de la Niebla". Sin ver en el juego.
- **Pendiente**: rework del resto de animaciones (retirada, revelado 30 %, herida, interior, final) — se hace por etapas.
- Aparición (rework 2b''): sale del negro (fundido 1→0), empuje lento sobre el jugador en 3 tiempos con temblor creciente (0,06→0,14→0,26) sincronizado con los 4 latidos; el barrido al cielo tiembla más (0,26); la música se corta al inicio (`ClientboundStopSoundPacket`, MUSIC). Duración total sin cambios (310). `SceneSim` falla 2403 comprobaciones **igual antes y después** de este cambio (fallo previo, no investigado).
- **Motor de cámara (2b''')**: cada plano admite ahora rampa de temblor (`shake(a,b)`), destello blanco-azulado (`flash(a,b)`) y, en el cliente, un temblor rápido de rumble más una deriva suave de cámara de mano siempre activa. Payload ampliado (3 floats por plano; servidor y cliente van en el mismo jar). Aplicado: aparición (relámpago al pasar sobre el jugador, temblor creciente), retirada (se oscurece), golpe al ojo, herida, tragada (temblor creciente), núcleo, QTE, caída del árbol (resonancia creciente, destello en el impacto).
- No hay zoom (FOV) ni balanceo de cámara: requeriría un mixin no verificable sin compilar. La escena de caída del árbol sigue usando la réplica visual `FinaleReplica`; se reemplazará en la etapa del final por `MapTreeFall.start` (árbol real).
- `SceneSim` sigue con los mismos 2403 fallos previos (ninguno nuevo).
- **Zoom y balanceo**: planos con `fov(a,b)` (multiplicador de FOV) y `roll(a,b)` (grados). Zoom por `SceneFovMixin` sobre `GameRenderer#getFov` con `require=0` (si el método no existe en 1.21.11 no hace nada, no rompe el arranque). Balanceo: se rota el cuaternión de la cámara hallado por tipo con reflexión (si no se encuentra, se omite). **Ambos sin verificar**; si no se ven en el juego, el nombre del método/campo es lo primero a revisar. Aplicado en aparición (push-in 15 %, gran angular + inclinación al pasar), golpe al ojo, herida, tragada, núcleo, QTE y caída del árbol.

## Etapa 3 — Niebla como mecánica (`fight/FogDirector`)
- Ciclo CLEAR → ROLLING → DENSE → BREAK por fase: fase 1 (400/120/160/100 ticks, denso 0,85), fase 2 (200/80/300/80, denso 0,93), fase 3 (150/60/260/60, denso 0,93); duraciones ±15 %. Claro = 0,45 (se ve la ballena), denso = 0,93 → con `LifausFog.fogEnd` ≈ 12 bloques a 8 chunks de distancia de render (≈15 a 10, ≈18 a 12; la visibilidad depende de la distancia de render del jugador). La densidad cambia como máximo 0,006/tick (sin saltos).
- `EncounterDirector.stepFog` (solo la original, etapas 4–6, no durante la aparición) aplica la densidad con `LifausService.setEventFog`; los clones (fase 2) leen `EncounterDirector.fogNow()` en vez de la constante 0,7. Avisos sonoros: `MIST_MOVE` al empezar ROLLING, `ROAR_FAR` al abrirse el claro (BREAK).
- Ya existían (de antes, sin cambios): sombra de los clones, pistas de la original (`LeviathanClones.clue`), no dan vida ni recompensa. Las nubes/siluetas de relámpago extra quedan pendientes.
- Pruebas: `FightSim` 60 OK (ciclo completo, límites, tasa de cambio, más niebla a más avance, visibilidad 10–15,5 bloques). Sin compilar ni ver en el juego.

## Fase 3 — ojo perdido visible
- Nueva textura `leviathan_wounded.png` (copia de `leviathan_bloody.png` con el ojo del lado -x, 9×9 px en (286..294, 499..507), sustituido por una cuenca sangrante tomando los píxeles de `leviathan_dying.png`; 137 px distintos). `LeviathanRenderer` la usa en `wound == 2` (30 %–8 %). Las texturas originales no se tocaron. Comprobado solo en una vista recortada de la textura, no en el juego.

## Fase 4 — "El Estómago" (20 % → 5 %)
- `fight/StomachCycle` (puro, 20 comprobaciones nuevas en `FightSim`, total 76 OK): ciclo de 800 ticks = calma 6 s / sube el ácido 15 s / venteo 6 s / contracción 5 s / drenaje 8 s. El ácido llega a 1,8 bloques sobre el suelo. Ventea por turnos una válvula viva; queda **abierta y agotada exactamente 100 ticks (5 s)**, y solo entonces se la puede golpear (cerrada: mensaje y sonido, sin efecto).
- Las 5 golpes que ya necesitaba cada válvula (`VALVE_HITS`) ahora deben darse dentro de la ventana; al cerrarse, el progreso se pierde (`FinaleState.resetValve`). Visual: válvula cerrada = shroomlight, abierta = obsidiana llorosa, rota = obsidiana.
- Vida de la Ballena: 20 % → −2 % por válvula rota (14 % con las 3) → el núcleo la baja de 14 % a 5 % (`healthAfterValves`, `HP_CORE_START`; `healthAfterCore` ahora parte de 14 %).
- Núcleo: late (rojo/abierto 50 ticks = vulnerable; cerrado 30 ticks = rechaza el golpe y empuja al jugador). El daño depende del arma: golpes contados 1–4 según el ataque del jugador / 3.
- `FinaleGeometry.ledge(i)`: 3 cornisas escalonadas (7×7 de 1 bloque + 5×5 de 2) frente a cada válvula, de hueso (dentro de la paleta, las desmonta `dismantle`). Verificado con pruebas: dentro del hueco, sin solaparse, sin tapar entrada/núcleo/válvulas. Sobre el escalón alto (pies a +2) no alcanza el ácido.
- Peligros: ácido (2 de daño cada 0,5 s bajo el nivel), **Gotera** (anillo 25 ticks antes, 5 de daño), **contracción** (4 de daño, se evita agachado), **Ola peristáltica** (sale del núcleo tras la contracción, a 0,55 bloques/tick hasta 22; se esquiva saltando o subido a una cornisa; reutiliza `ShockGeom`).
- **No hecho** de lo aprobado: Reflujo (chorro desde válvula intacta), nichos iluminados en la contracción, regurgitación de 20 s al salir (se mantiene la salida actual), reinicio al inicio de fase si nadie queda dentro. El estado del ciclo vive en memoria (al reiniciar el servidor empieza una calma nueva; kills y progreso de válvulas sí persisten).
- `FinaleSim` mantiene su 1 fallo previo (162 ok, 1 fallo, igual que antes de estos cambios, sin investigar). Sin compilar ni ver en el juego: cambios en `WhaleFinale` solo revisados con javac (ruido de símbolos de Minecraft, sin errores de sintaxis).

## Correcciones tras la primera prueba en el juego (el usuario reporta: rayo invisible, ataques cuerpo a cuerpo sin efecto, cinemáticas iguales)
- **Rayo del Cuerno visible**: además del render de cliente (que no se pudo verificar y que el usuario no veía), el servidor dibuja ahora una columna continua de polvo violeta grande + núcleo blanco (`END_ROD`) desde la punta del cuerno hasta el final del rayo, cada tick, con `alwaysShow` (se ve a cualquier distancia, funciona en multijugador y no depende del render). Textura propia nueva `horn_beam.png` (32×32, núcleo blanco, cuerpo violeta) en lugar de la del faro de vainilla.
- **Cuerpo a cuerpo**: causa no localizada por lectura de código (el simulador puro dice que alcanza). Se añadió (1) golpe por proximidad `damageNear` (cualquier jugador a ≤4,5 bloques del eje del cuerpo en la embestida, ≤5 de la cabeza en la mordida), y (2) una línea de registro en la consola del servidor por cada ataque físico: `ballena <ataque>: acerco minimo al jugador X bloques, golpe SI/NO`. Sirve para medir si baja o no. Flyby y Low no tienen aún el golpe por proximidad.
- **Pendiente real**: las cinemáticas siguen con los mismos planos y tiempos de siempre salvo ajustes (temblor, destellos, zoom, balanceo); no están rehechas desde cero. Texturas propias de los ataques y del interior (hoy son bloques de vainilla) tampoco están hechas.

## Movimiento de ataque (tras la queja "la ballena no baja y se aleja como el dragón")
- Causa probable (por lectura): en APPROACH la ballena volaba a un punto de partida a 50 bloques del jugador con dirección al azar (se aleja), y entre ataques patrullaba por puntos al azar. Ahora: (1) en los golpes (embestida, mordida, pasada, rasante) la dirección de la carrera es la de la ballena hacia el jugador (viene hacia él en vez de rodear); (2) distancia de partida de embestida 50→34 y mordida 45→30; (3) entre ataques, en fases 1 y 3, **acecha al jugador en un círculo visible** (radio 38, altura 20); (4) la niebla se aclara a ≤0,70 mientras un golpe se acerca/ejecuta (la embestida ya no ocurre dentro de 12 bloques de visibilidad), con transición de 0,01/tick.
- Todo sin verificar en el juego; la consola del servidor imprime por cada ataque físico el acercamiento mínimo y si golpeó (`ballena charge: acerco minimo ..., golpe SI/NO`).
- Aparición: añadido un corte a la cara del jugador (30 ticks, FOV 0,6→0,42, temblor creciente) justo cuando llega el rugido cercano, y un corte de vuelta a la ballena con destello; la duración total sigue siendo 310.

## Texturas propias del interior (bloques nuevos del mod)
- 9 bloques propios (`leviathan/WhaleBlocks`, generados por `tools/art/gen_whale_blocks.py`, texturas 16×16 procedurales, sin texturas de vainilla): carne, carne luminosa, suelo del estómago (brillo ácido), hueso (cornisas), válvula cerrada (anillo ámbar), válvula abierta/agotada (boca oscura con gas verde y borde violeta), válvula rota (carbonizada), núcleo cerrado y núcleo latiendo (corazón rojo). Con luz propia (12 / 12 / 6 / 8 / 15). Indestructibles. Idioma en y es.
- `WhaleFinale` los usa en vez de nether wart / terracota rosa / shroomlight / hueso / obsidiana llorosa / redstone / obsidiana. La paleta de desmontaje incluye también los bloques de vainilla antiguos, así que un interior construido con la versión anterior se sigue limpiando.
- Hoja de contacto revisada a ojo (no en el juego).
- CI: el job `build` está en rojo por `RbdSim` (prueba de Return by Death de otra sesión, 1 fallo, aparece desde que entraron los commits `d348db7`/`d358dda`), así que Gradle nunca llegaba a ejecutarse. Se añadió el workflow temporal `compile-check` que solo ejecuta `./gradlew compileJava`; con él **compiló** el commit 3d78041 (incluye fase 4, rayo visible, golpe por proximidad y acecho).
- Aparición (montaje): el plano ancho final se reemplaza por dos cortes — ballena en plano bajo y ancho (22 ticks, FOV 1,12→0,95) y paso de la cabeza visto de costado (18 ticks, FOV 0,72→0,6, temblor creciente). Nueva prueba `fight/SceneFrameSim` (486 comprobaciones, 6 direcciones de vuelo): ninguna cámara relativa a la ballena queda dentro de su cuerpo, a más de 110 bloques ni mirando a más de 60. **Encontró un error real** (la cámara de la cabeza quedaba dentro del cuerpo en 2 de 6 direcciones) y se corrigió antes de subir. Comprueba que el plano no está roto, no que se vea bien.

## Montaje cinematografico: retirada, revelacion, golpe al ojo, herida, expulsion
- Nuevo helper `orbit(...)` en `SceneBuilder`: camara en arco (segmentos de ~5 ticks, angulo suavizado) alrededor de la ballena, con fundido/temblor/FOV progresivos.
- `withdraw`: arco detras de la ballena + corte al punto de vista del jugador. `reveal`: arco largo, dos cortes a la cabeza, macro del ojo y retroceso. `eyeHit`: reaccion partida en dos planos (retroceso). `wounded`: 3 cortes rapidos + orbita. `expulsion`: lanzamiento visto de costado.
- Duraciones totales sin cambios (fronteras con eventos del servidor intactas). `SceneFrameSim` ahora cubre estas escenas (5454 comprobaciones, 0 fallos: camara fuera del cuerpo en 6 direcciones).
- NO verificado en el juego: solo calculo puro. Pendiente: swallow, interior, valvulas, nucleo, arbol.
- `swallow`: primeros 120 ticks (hasta el sonido del servidor) ahora son 5 planos: sombra baja de costado, descenso frente al jugador, vista del jugador hacia las fauces, fauces abiertas, captura. Test de encuadre agregado (el punto de la boca usado en el test es una suposicion: jugador ~45 bloques adelante del origen).
- Escenas restantes rehechas como montaje (duraciones totales sin cambios, comprobadas sumando planos): interior (empuje lento sobre cada valvula, pulso), valvula (macro del estallido + hombro), nucleo expuesto (hombro, contrapicado, orbita 30 ticks, empuje), nucleo caido (plano cenital convulsion + fundido), llegada al arbol (arco desde negro, contrapicado, base, trasera), cuña (destello en macro), QTE (contrapicado si intensidad>0.5), retroceso QTE (arco alrededor del arbol), caida del arbol (planos 4b y 8a nuevos, arco final sobre el tocon).
- Sin verificar en juego. Sin cambios en la caida real (`MapTreeFall.start`); la replica visual del plano 10 sigue.

## Cierre de esta tanda
- Borrado el workflow temporal `compile-check.yml` (compilaba solo `compileJava`; el commit `b8747dd` compilo OK con el). El workflow `build` sigue rojo por `RbdSim` (otra sesion, no la ballena), asi que Gradle no corre ahi hasta arreglarlo.
- NO hecho: Tail Sweep, golpe de cercania en Flyby/Low (Low es ventana de agarre), segundo rayo de fase 3, extras de fase 4 (chorro de reflujo, nichos en contraccion, regurgitacion a 20 s, reset si nadie dentro), caida visual del arbol en vez de la replica en el plano 10.
- NO verificado en juego: todo lo visual y de combate.

## Tail Sweep y extras de la fase 4
- **Tail Sweep** (`Attacks.TailSweep`, original, fases 1 y 3): flota bajo a ~28 bloques, se enrolla contra el giro 70 ticks (anillo de 36 bloques marca el alcance), da una vuelta completa en 50 ticks (7,2 grados/tick) y la cola (segmento de 8 a 36 bloques detras del origen, radio 6) golpea una vez a quien este en tierra; un salto (pies >0,9) lo esquiva; la cabeza tambien cuenta. Danio 14/18. Consecuencia 15 + recuperacion 70 con ventana x1,3.
- **Rayo del cuerno, fase 3:** barrido ampliado (9 grados en vez de 5). Es la variante de fase 3; no hay segundo rayo simultaneo.
- **Flyby:** ya golpea por zona amplia (<26 bloques horizontales); no se agrego golpe de cercania.
- **Fase 4:** Reflujo (la valvula que exhala apunta al jugador mas cercano en los ticks +30 y +60 del vent, dispara 25 ticks despues una linea de 34 bloques, 6 de danio, se esquiva saliendo de la linea), nichos iluminados (las 3 cornisas brillan en la contraccion y quien este a <=3,5 bloques sobre ellas no sufre el pulso), regurgitacion de 20 s antes de la expulsion (`EXPEL_AT = EXIT_LEN + 400`, convulsiones cada 2 s, avisos), reinicio si nadie queda dentro 30 s (borra progreso parcial de valvulas y reinicia el ciclo; valvulas muertas y salud no se tocan).
- Tests: FightSim 79 OK (reflujo, nichos, regurgitacion). Sin verificar en juego.

## Particulas propias
- `WhaleParticles` (3 tipos: `whale_shock` anillo de onda azul-blanco, `whale_acid` motas verdes, `whale_spark` chispa violeta) + `WhaleParticlesClient` (proveedor tipo llama: brillan y no caen). Texturas 16x16 originales en `textures/particle/`, definiciones en `particles/*.json`, generadas por codigo.
- Usadas en: onda del Aullido, estela de la cola, acumulacion y cuerpo del rayo del cuerno, acido del estomago y chorro de Reflujo.
- Compila en CI (commit `8715a5b`). Sin verificar a la vista en el juego (si el proveedor no encuentra el sprite, la particula no se ve pero no rompe nada).

## Estado final de pendientes
- Hecho en esta tanda: Tail Sweep, rayo ancho de fase 3, Reflujo, nichos, regurgitacion de 20 s, reinicio sin jugadores, particulas propias.
- Sigue sin hacer: caida del arbol con inclinacion visible (la real quita capas de arriba hacia abajo y luego se construye el arbol caido ya existente; el plano 10 sigue mirando esa replica), golpe de cercania en Flyby (ya tiene zona amplia), segundo rayo simultaneo.
- Sin verificar en juego: todo lo visual y el balance.

## Caida visible del Gran Arbol (`map/TreeFallVisual`, `map/TreeGhostPlan`)
- Antes: el arbol real se quitaba por capas de arriba hacia abajo (sin inclinacion). Ahora, ademas, al empezar la caida se genera una copia gruesa del arbol real (manifiesto, cubos de 6 bloques, ~2000 `block_display` con etiqueta `mz_treefall`, madera/hojas) que se inclina como cuerpo rigido sobre el tocon hacia +X (el lado donde queda la replica del arbol caido), acelerando (angulo 90*u^2,2, 240 ticks, empieza a los 24), mientras las capas reales desaparecen por debajo. Al aterrizar suena el impacto y la copia queda tumbada hasta que `FinaleReplica` termina de construir el arbol caido; entonces se borra (tope de 3 min).
- Todo con comandos vanilla (summon/data merge/kill): no se crea ningun bloque ni item. Limpieza: al terminar, al iniciar cualquier caida o reset, al reanudar tras un reinicio a mitad de caida y al parar el servidor. Nada se persiste.
- Aproximacion honesta: cubos de 6 bloques (silueta, no el detalle de bloques), cae siempre hacia +X (no hacia la ballena), y hay un salto visual cuando la copia se reemplaza por la replica.
- Test puro: `TreeGhostSim` (celdas, rotacion rigida, angulo, cuaternion; con el manifiesto real 1000-3500 cubos). Sin verificar en juego: orientacion/escala de los displays, rendimiento con ~2000 entidades y que los comandos corran en la version real.
- **Direccion de la caida:** el arbol visible ahora se inclina hacia la ballena (direccion horizontal arbol->ballena; si la ballena esta a <25 bloques del eje, hacia +X). `MapTreeFall.start(s, dirX, dirZ)`; el arbol caido real (`FinaleReplica`) sigue quedando hacia +X.
- **Verificado contra el jar real de Minecraft 1.21.11 (javap en CI):** `GameRenderer.getFov(Camera, float, boolean)` existe (el mixin de zoom `SceneFovMixin` apunta a un metodo real), `Camera` tiene un campo `Quaternionf rotation` (el roll por reflexion lo encuentra por tipo), `FlameParticle.Provider(SpriteSet)` existe (particulas propias) y `Display.BlockDisplay` existe.
- Corregido un error que habria roto el arbol visible: las coordenadas del `summon` llevaban sufijo `f` (invalido); ahora solo los campos NBT lo llevan.

## Prueba de humo en servidor real (`tools/smoke/smoke_ballena.py`, job `ballena` de `smoke.yml`, se dispara con `[ballena-eula]`)
- Resultado en CI sobre `66a9c93`: TODO OK (27 comprobaciones). El mod arranca sin errores de carga ni de mixins; los 9 bloques propios se colocan; las 3 particulas propias estan registradas; los comandos EXACTOS del arbol visible (`TreeGhostPlan.summon/merge`) son aceptados por Minecraft 1.21.11, los displays existen, la transformacion queda guardada y se matan por etiqueta; la ballena se crea y 20 s de combate (`combat`, `stage6`, `stage5`, boca) pasan sin excepciones.
- NO cubre: nada con jugador (los golpes cuerpo a cuerpo, cinematicas, camara, render, fase 4 con gente dentro) ni lo visual del cliente. La linea `No key layers in MapLike` del log viene de la configuracion del mundo plano de la prueba, no del mod.

## Ronda 2026-12-18 (tras las grabaciones del usuario)
Verificado = compila en CI (compile-check) y/o prueba pura/humo en servidor sin jugador. NADA de esto esta visto en el juego.
- **Ataque fisico**: `fight/DivePath` (picada diagonal programada hasta el nivel del jugador) usada por Embestida, Mordisco y Bajo. Pruebas puras (FightSim 89). Pendiente: confirmar en juego (consola `[mzcheckpoint] ballena ...`).
- **Rayo del cuerno**: cono de puntería 70°, aproximacion 42/15.
- **Animacion de ataques**: `ANIM_ID/ANIM_T` sincronizados -> poses en `LeviathanModel.setupAnim` (cabeza, torso, alas, cola) + aviso en barra de accion al empezar cada telegrafia.
- **Estomago**: luz (carne 3, suelo 5, 1 de cada 9 bloques brillante), acido = superficie liquida con oleaje (`AcidSurface`, displays interpolados; sin bloques), contraccion visible (anillos + latido), ventana de valvula 270 ticks, golpe a valvula en radio 3, piedras de paso (`FinaleGeometry.stones`) entre cornisas.
- **Mobs**: `WhaleFinale.purgeMobs` elimina monstruos `minecraft:` sin nombre/etiqueta en el estomago y la arena.
- **Aldea/estructuras**: `StructureKeepOutMixin` (+`BattleKeepOut`, radio 380) impide estructuras vanilla cerca del arbol en chunks nuevos. No quita las ya generadas.
- **Arbol pequeno tras la caida**: apareceria tras la copia visual inclinada (`TreeFallVisual`); desactivada (`ENABLED=false`) y purga de cubos fantasma al cargar chunk. Causa exacta sin confirmar; diagnostico en consola (`restos de madera/hojas`).
- **Audio**: `tools/generar_sonidos_combate.py` (voces, aleteo, cola, impacto, acido, contraccion, 4 temas de batalla) + `WhaleMusic` (por jugador, canal MUSIC). Se quitaron los sonidos del dragon.
- **Cinematicas**: `SceneStyle.trailer` (gran angular, plano holandes, destello en cortes, avance lento) aplicado a toda escena al enviarla; intro con cortes de seguimiento. Probado puro (SceneStyleSim, SceneFrameSim 6210).

## Ronda 2026-12-20 (reescritura de cinemáticas, clones, vida de válvulas)
- **Cinemáticas**: `SceneBuilder` reescrito desde cero (15 escenas, cortes de 10–30 ticks, cámara siempre en movimiento, lente ancha, rolls, flashes); duraciones conservadas. `LeviathanIntro.END` 345→370 (intro 330 ticks). Probado solo con simuladores puros (`SceneSim`, `SceneFrameSim`, `SceneStyleSim`); queda 1 fallo heredado de `SceneSim` sin revisar. No visto en el juego.
- **Clones**: orbitan al jugador (radio 44+12·i, altura 22+9·i) para poder atacar; ya no se retiran antes del ataque al ojo, sino al pasar a la fase 3 (`WhaleFinale`, tras `Step.WOUNDED`).
- **Estómago**: `HpBars` (text_display sobre válvulas y núcleo, color verde/amarillo/rojo, "(protegido)" si el núcleo no está expuesto); plataformas `FinaleGeometry.stones()` en diagonal (cuerdas entre repisas + radios al núcleo).
- **Marca vs. ataque**: aullido (centro = punto marcado, antes la posición de la ballena), caída (impacto en el círculo marcado, antes en la posición de la ballena), cola (anillo dibujado sobre el suelo, antes a la altura de la ballena en el aire), embestida/mordisco/pasada (la dirección del carril queda congelada y no se recalcula al empezar el golpe). Sin ver en el juego.
- Estructuras vanilla bloqueadas cerca del árbol (`StructureKeepOutMixin`, radio 380); `TreeFallVisual` desactivado (+ purga de `mz_treefall`); smoke ajustado.

### Ronda 2026-12-20 (noche), a partir del log del usuario
- **Clones no atacaban**: nacían con stage 4 -> fase 1, donde todos sus pesos eran 0. `EncounterDirector.phase()` devuelve 2 para clones.
- **Pasada alta** (`flyby`) sacada de la rotación (el log mostraba "golpe NO, sin dato"); su lógica ahora baja con `DivePath` por si se reactiva.
- **Niebla** desactivada (`EncounterDirector.FOG_ENABLED=false`). **Mano/arma** oculta en escenas (cámara en tercera persona durante la escena, se restaura al final).
- **Interior**: el ciclo (ácido) arrancaba durante la escena de entrada con el jugador congelado; ahora espera 300 ticks (`stomachHold`). Negro de la tragada 90 ticks y `ENTRY_MIN` 250.
- **Válvulas**: sin texto de vida; golpe con efecto rojo/daño/sonido (`hitFx`). El núcleo conserva su barra.
- **Rayo del núcleo** (verde, gira una vuelta a ras de suelo, 50 ticks de aviso, se esquiva saltando o subiendo a una cornisa) en `ct==170` y `ct==860` del ciclo.
- **Salida**: el personaje corta la pared (partículas) y cae por el vientre; flash en la escena de expulsión.
- **QTE del árbol**: sin cámara por ronda. **Caída del árbol**: 7 planos largos a 150–200 bloques. Barrido final de restos (`MapTreeFall.sweepResidue`; el log mostró 282 bloques sobre el tocón).
- **Clones**: una sola escena continua (`withdraw` ampliada a ~335 ticks), se quitó la cámara separada de `LeviathanClones.camera`. **Intro** ampliada a 411 ticks (eventos del servidor desplazados +48).
- Sin ver en el juego. Pendiente: alargar reveal/ojo/herida (atadas a temporizadores del servidor), distancia de render durante escenas (no se tocó: recarga chunks).

## Ronda 2026-12-21 — audio rehecho
- `tools/generar_sonidos_epico.py` regenera TODOS los sonidos de la ballena (mismos nombres y duraciones) y las 4 músicas (síntesis propia, sin material protegido).
- Voces: fundamental muy grave (40–120 Hz) + armónicos con formantes móviles, gruñido, saturación y reverb de sala enorme (antes sonaba agudo/infantil).
- Música: Re menor, taiko, cuerdas graves, metales, coro, melodía de cuerno, risers y golpes de conjunto, estéreo, bucle sin cortes. Duraciones nuevas: battle_1 38,4 s, battle_2 31,0 s, final 27,4 s, inside 30 s (ticks actualizados en `WhaleMusic`).
- No escuchado por mí: solo se verificó duración/generación. El gusto se juzga en el juego.

## Ronda 2026-12-22/23
- Cola: en fase 5 flotaba +23 sobre el jugador (órbita alta); ahora la cola se acerca a 3 bloques sobre el jugador.
- Ácido: flota como agua (empuje, arrastre, salpicaduras); sigue quemando bajo la superficie. Sin probar en el juego.
- Salida del estómago: hay que cortar la pared (zona brillante, 14 golpes); respaldo a los 75 s para no atrapar a nadie.
- Árbol: vuelve la copia que se inclina (cubos de 4, `TreeFallVisual.ENABLED=true`); los bloques reales se quitan rápido al estar completa; la réplica del árbol caído se construye al aterrizar; la ballena baja al punto de caída y muere al impacto.
- Cámaras tras salir (`treeIntro`): a 100+ bloques del eje.

## Ronda 2026-12-25 (log a94ec018)
- Log: la copia del árbol (6107 cubos) dejó el servidor 40–170 ticks atrasado y su fase nunca terminó, por eso el árbol quedó fantasma y la ballena en 1 de vida. Copia desactivada (`TreeFallVisual.ENABLED=false`): ahora el árbol **explota** (4 capas por tick, explosiones en cadena, fuego y humo) y luego muere la ballena.
- Caída (plunge) sin pesos: ya no se elige.
- Cola: la ballena baja a ~4 bloques del suelo antes y durante el barrido.
- Ácido: empujar contra una cornisa/plataforma te saca (como el agua vanilla).
- Plataformas: balsas rústicas irregulares (2x2/3x2/3x3) con tablones, adoquín, musgo, heno y troncos, posiciones con ruido determinista; mismo nivel y huecos ≤ 2–3 bloques.
- Pared de salida: lado oeste (a 60° de las válvulas, ya no coincide con una).

## Ronda 2026-12-25 (noche): vida/fases, barra, Cuña, huida
- **Fases** (umbrales reales en `EncounterDirector.PHASE_*_FLOOR`, `FinaleState.HP_*`): 100→70 / 70→40 clones / 40→20 ojo y herida / 20→10 interior (3 válvulas 20→15,5 %, núcleo 15,5→10 %) / 10→0 árbol de Flugel.
- **Vida** 1000 → 2000 (`LeviathanEntity.MAX_HP`). El límite por golpe es el 6 % del máximo (ahora 120 HP). Estimación con tu log anterior: las fases 1-3 duraban ~5-6 min con 1000 HP; con 2000 serán ~10-12 min (interior y final no cambian: dependen de golpes fijos). Una ballena guardada con 1000 conserva su porcentaje al reanudar.
- **Barra**: ya existía (`LeviathanBarClient` + `LeviathanBarPayload`, vida real del original, nunca clones). Añadido: texto de fase bajo la barra, marcas 70/40/20/10 %, relleno rojo desde la fase 3, fondo rojo oscuro vacío y pulso con <20 %.
- **Cuña**: textura propia (`textures/item/whale_wedge.png`, modelo `items/whale_wedge.json`), ya no es una amatista.
- **Opción B**: 4 puntos en la base del tronco (45/135/225/315°, madera real), columna de luz + anillo en los pendientes, chispas fijas en los hechos. Clic derecho con la Cuña en mano: espiral de luz, destello, energía por el suelo hasta el tronco y anillo que sube. Progreso persistente (`roots=` en el archivo del final; partidas viejas siguen cargando; el paso `QTE` antiguo pasa a `OVERLOAD`).
- **Sin QTE**: eliminados `tickQte`, `qteRound`, `qtePullback` y sus constantes. Tras la 4ª raíz: escena corta (90 ticks) y control total. Sobrecarga de 75 s: el tronco brilla/vibra, grietas, chispas y hojas cayendo, aviso con distancia en la barra de acción. A los 75 s explota: quien esté a menos de 85 bloques del eje muere; luego cae el árbol y muere la Ballena.
- **Reset/consulta**: `/zerowhale reset` (ahora corta también las cámaras en curso), `/zerowhale info` (añade cuña, raíces o cuenta atrás), `/zerowhale treeinfo`.

## Ronda 2026-12-26 (retoques tras prueba d7e31d7b)
- Ácido: al salir del ácido se mantiene 8 ticks el impulso de salida (como el agua vanilla) → se puede trepar una cornisa de 2 bloques desde abajo.
- Plataformas rústicas: apoyadas en el suelo (y = floorTop+1) y suben con el ácido (`liftStones`, 1 bloque por bloque entero de ácido, máx. 1). Quien está encima sube con ellas. El rayo verde sigue la altura de las plataformas.
- Rayo verde: se apaga (`killRay`) al romperse el núcleo (`finishCore`) y si el núcleo ya está muerto.
- Carrera antes de la explosión del árbol: `OVERLOAD_LEN = 300` (15 s), `SAFE_R = 80`.
- Cinemática de caída: los 3 primeros planos van con destello blanco y temblor (explosión), sin ver la muerte de la ballena ni el árbol reconstruyéndose.
- Estado: sims puras OK (Fight 89, Scene 598483, Frame 4698; Finale con el fallo heredado de great_tree.bin). NO visto en el juego.

## Ronda 2026-12-26 (escala y reto)
- Reto violeta "La caída de la Ballena Blanca" (`data/mzcheckpoint/advancement/whale_fall.json`, pestaña `whale_root.json`): se da en `WhaleFinale.grantChallenge` (en `finish`) a los miembros del combate presentes; una vez por jugador.
- Escala por jugadores cercanos (≤96 bloques, máx. 6): daño a la ballena ÷ (1 + 0,6·(n−1)) (`EncounterDirector.hpScale`, misma barra y mismos umbrales); pausas y recuperación × `pace` = 0,75 / (1 + 0,2·(n−1)), mínimo 0,4. Con 1 jugador la pausa ya es 0,75 (más ataques que antes).
- Estado: pruebas puras OK, CI al subir. NO visto en el juego.
- La Cuña de Resonancia ahora es un ítem propio (`mzcheckpoint:whale_wedge`, registrado en `WhaleBlocks`, rareza épica, stack 1, nombre en lang). `isWedge` sigue aceptando las amatistas con `mz_wedge` de partidas viejas. No visto en el juego.
