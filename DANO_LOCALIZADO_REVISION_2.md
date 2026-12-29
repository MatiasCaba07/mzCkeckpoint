# Daño localizado y cinemáticas de muerte — segunda revisión estática

Fecha: 2026-12-29. Rama `feature/dano-localizado-implementacion` (sin fusionar). **Revisión por lectura de código: no se compiló, no se ejecutó Gradle, CI, pruebas ni Minecraft.** No hay jars de Minecraft ni mapeos en el entorno, así que ninguna firma de Minecraft se pudo comprobar contra la API real; solo contra código del repo que ya compila en CI. Nada de lo de abajo está probado en el juego.

## 1. Errores encontrados y corrección

| # | Error (por inspección) | Efecto probable | Corrección |
|---|---|---|---|
| 1 | `ReviveCinematic.lockInput` (registrado antes) suelta las teclas antes de que `DirectorClient.lockInput` cuente saltar/agacharse | el triple salto nunca cortaba la escena de muerte | `lockInput` lee `DirectorClient.pollSkip` **antes** de soltar las teclas y corta solo la escena (`stop` + `resetSkip`) |
| 2 | La fase SCENE llamaba `mc.setScreen(null)` estando muerto | `Minecraft.setScreen(null)` con el jugador muerto abre otra `DeathScreen` (o respawnea): bucle o escena tapada | se quitó; `DeathScreenHideMixin` no dibuja `render`/`renderBackground` mientras `hidesDeathScreen()` (la pantalla sigue abierta) |
| 3 | `BodyModelMixin` usaba `@Shadow` sobre campos probablemente `final` y un objetivo solo por nombre | un `@Shadow` sin campo o con modificadores distintos es error duro del mixin y la config es `required: true`: posible fallo al arrancar; el nombre solo también apunta al método puente genérico, cuyo tipo no encaja con el manejador | sin `@Shadow`: se leen los campos públicos por cast (si no existen es error de compilación, no de arranque); descriptor explícito `setupAnim(HumanoidRenderState)V` |
| 4 | `BodyExtractMixin` apuntaba `extractRenderState` solo por nombre | mismo problema del método puente | descriptor explícito `(LivingEntity, LivingEntityRenderState, F)V` |
| 5 | Mangas y pantalones: `PlayerModel` puede tenerlos como partes propias y volver a mostrarlos desde el estado **después** de `HumanoidModel#setupAnim` | manga o pernera flotando donde falta el miembro | `BodyPlayerModelMixin` al final de `PlayerModel#setupAnim` + `BodyEquipment.outerLayers` (reflexión; si los campos no existen, ya van dentro del padre) |
| 6 | El objeto de la mano se vaciaba en `LivingEntityRenderer#extractRenderState` (TAIL) | las subclases extraen los objetos de mano **después**: el vaciado no tenía efecto | `BodySubmitMixin` en `submit` (HEAD, ya extraído todo); queda además el vaciado en `setupAnim` como segunda oportunidad |
| 7 | `BodyVisualClient.MASKS` nunca se limpiaba de entidades que ya no existen (al reaparecer el jugador tiene otro id) | fuga pequeña | limpieza cada 200 ticks de ids sin entidad (el servidor reenvía al empezar a rastrear) |
| 8 | Piel del miembro desprendido: si el dueño ya no está (reapareció / salió) se dibujaba con la piel por defecto | miembro con skin equivocada | se recuerda la última piel vista por id de dueño |

Ninguno de estos se confirmó en ejecución: son defectos deducidos del código y de cómo funciona Minecraft/Mixin.

## 2. Revisión por punto pedido

1. **Mixins 1.21.11 / Fabric.** Todos los de cuerpo y escena llevan `require = 0` y descriptores o manejadores solo con `CallbackInfo`. Riesgo: si un descriptor no coincide con la versión real, no se inyecta **y no hay aviso** (ver §4). `mzcheckpoint.mixins.json` mantiene `required: true`: una firma de manejador inválida o un `@Shadow` ausente sí es error duro; por eso se eliminó el `@Shadow` y se evitaron los puentes.
2. **`ReviveCinematic`, `direct/`, `DirectorClient`.** Firmas del motor verificadas contra el código del repo (`Sequence.Builder.shot/cut/morph/flash/dip/bars/build`, `Shot.on(float, PosFn)` con `PosFn.at(float, double[])`, `aimAt(Target, 3 desfases, omega, zeta)`, `Track.key` estrictamente creciente, `Handheld(5 args)`); mis llamadas respetan eso (claves de `Track` crecientes en todos los planos). `DirectorClient.play(mc, seq, surviveDeath, hurtGraceS)` solo añade estado y `play(mc, seq)` lo reinicia: el resto de escenas no cambia.
3. **Sincronización.** Máscara de miembros: `BodySyncPayload` al propio jugador y a los que rastrean (al empezar a rastrear y al cambiar). Pose de muerte: `DeathPosePayload` al muerto y a quienes lo rastrean; en el cliente solo cuenta mientras la entidad está muriendo (se descarta a los 3 s si no, a los 90 s siempre). Pérdida: `LimbLossPayload` a todos los que rastrean (sonido, reacción) y la escena solo la dibuja el dueño. Se guardan por id de entidad: al reaparecer (id nuevo) no quedan efectos viejos.
4. **SCENE, respawn y Return by Death.** El respawn lo pide el cliente al terminar `deathS` de la fase DEATH; SCENE ocurre antes y no pide nada, así que el servidor no ve diferencia salvo que tarda más (el escudo y el límite duro son de 45 s; el caso más largo, LOOP + jefe, ronda 22 s). La restauración sigue en `AFTER_RESPAWN`, sin tocar. El nivel (SHORT/FULL/LOOP) se calcula en el servidor y el cliente solo puede subirlo: si lo sube el cliente, el servidor no depende del nivel (solo escudo y límites), pero la fase VOID esperará el aviso de restauración hasta el máximo de 20 s si no llega. ESC, pantalla de pausa, desconexión, el límite de 45 s y una segunda muerte pasan por `release` (siempre manda el ack una vez, detiene el motor, `scenePlan = null`).
5. **Ciclo de vida de las entidades desprendidas.** No se guardan (`noSave` + `shouldBeSaved() = false`); no se crean al unirse ni al cargar el mundo; se borran si el dueño conectado ya no tiene la parte perdida o a los 5 min; si el dueño está desconectado esperan a esos 5 min. El estado persistente sigue siendo `BodyState`. Riesgo: si Return by Death restaura un cuerpo con la parte aún perdida el miembro se queda (es lo correcto).
6. **Renderizado.** Ausentes: se ocultan en el modelo del cuerpo y en los modelos de armadura (misma mixin sobre `HumanoidModel`, estado por instancia). Mangas/pantalones: punto 5 de §1. Objetos de mano: punto 6. Armadura: no se muestra pieza de una parte ausente; en el miembro desprendido se dibuja la armadura que llevaba (§3).
7. **Teclado.** ESC corta toda la presentación de muerte (existente); saltar o agacharse 3 veces corta solo la escena de mundo (arreglado, ver 1). `DirectorClient` suelta las teclas del juego mientras dura la escena. En la escena de pérdida de miembro solo cuenta el motor (no hay conflicto: `ReviveCinematic` está inactivo).
8. **Reflexión.** Sólo en tres sitios, todos cosméticos y con `catch Throwable`: objeto de mano (`BodyEquipment.clearHandItem`), mangas/pantalones (`outerLayers`), textura de armadura y piel. Campos buscados por nombre en la jerarquía, con caché por clase. Si un nombre no existe no pasa nada visible: **fallo silencioso**.
9. **Varias muertes y desconexiones.** El estado de `ReviveCinematic` es estático del cliente local: cada cliente solo vive su propia muerte. Las poses y reacciones están por id de entidad. Una segunda muerte durante la presentación hace `release` (ack) y arranca la nueva. Desconexión: `DirectorClient`, `DeathPoseClient`, `LimbReactionClient` y `BodyVisualClient` se vacían; el servidor ya limpiaba el escudo.
10. **`require = 0`.** Ver §4.

## 3. Pendientes resueltos en esta pasada (sin probar)
- **Reacción al perder el miembro** (`body/LimbReaction`, pura): el torso se encorva, la cabeza baja, el brazo que queda se cruza al pecho o, con pierna/pie perdido, los brazos se abren y la pierna sana se levanta. La ven todos (`LimbReactionClient` por id, 1,8 s). Solo toca partes que existen.
- **Miembro desprendido con equipo:** el servidor copia (solo visual, no son objetos) el peto en el brazo, los pantalones y las botas en la pierna, las botas en el pie. `LimbArmorModel` (capa 64x32 con la distribución de las texturas de armadura, inflado 1,0/0,5) y `LimbArmorTextures` (textura por reflexión del componente de equipo, comprobada con el gestor de recursos). Sin teñido, ribetes ni brillo. No se muestra ninguna parte que el personaje no tenía: cada miembro dibuja solo su pieza.
- **Sonidos propios por categoría:** `tools/generar_sonidos_muerte.py` (síntesis numpy/scipy, sin muestras externas) → `sounds/cine/death_{combat,creature,accident,narrative,cinematic,boss}.ogg` y `limb_loss.ogg`, registrados como `cine.*`. Se generaron los archivos, **no se escucharon**: hace falta oído humano para ajustarlos. Muerte: se reproducen al empezar la fase SCENE (`DeathScene.Plan.sound`). Pérdida: lo reproduce posicionalmente cada cliente que recibe el aviso.
- **Interrupción de escenas:** ver errores 1 y 2.
- Pruebas puras añadidas/ampliadas **sin ejecutar**: `LimbReactionSim`, `DeathSceneSim`.

## 4. Riesgos que NO se pueden resolver sin ejecutar Minecraft (puesto al día en la tercera revisión: ver §5 y §6)
- **Descriptores de mixin:** tras la tercera revisión están **confirmados contra código de 1.21.11** `LivingEntityRenderer#extractRenderState` (Fabric API 1.21.11 usa el mismo descriptor), `LivingEntityRenderer#submit`, `Player#updatePlayerPose` y los campos públicos `HumanoidModel#rightArm/leftArm/head` (parches de NeoForge). Siguen sin confirmar `HumanoidModel#setupAnim` (por la genericidad `HumanoidModel<T extends HumanoidRenderState>`), `PlayerModel#setupAnim`, `DeathScreen#render/renderBackground` y `ItemInHandRenderer#renderHandsWithItems` (este último por el contexto de un parche). Siguen siendo `require = 0`, pero ahora **cuentan sus ejecuciones** (`MixinProbe`, comando `/cuerpodiag`, aviso en el registro).
- **API de render 1.21.11:** `RenderTypes.entityCutoutNoCull/armorCutoutNoCull`, `submitModel` con 10 argumentos y `order(n)`, `EntityRenderState.lightCoords/outlineColor`, `CubeListBuilder.mirror()`, `ModelPart.visible/xScale/yScale` públicos. Si alguno no existe, **falla la compilación** (no es silencioso).
- **Reflexión:** nombres `rightHandItemState/leftHandItemState`, `leftSleeve…`, `getSkin().body().texturePath()/model()`, `Equippable.assetId()` y la ruta de texturas de armadura. Si cambian, el efecto desaparece sin aviso (el aspecto, no el juego).
- **Cuerpo muerto visible durante la escena:** no se verificó si el cuerpo del jugador local sigue dibujado los 3–7 s de la escena (para los demás, vanilla lo hace desaparecer a ~1 s).
- **Orden de dibujo/pose en el nuevo pipeline** (`setupAnim` posiblemente diferido hasta el dibujo): afecta a vaciar el objeto de mano y a la pose del brazo.
- **Aspecto:** pie como cubo con cara superior errónea, miembro tumbado con rotación simple, cámara de cada categoría, sonidos: todo sin ver ni oír.
- **Diseño:** un jefe fuerza al menos el nivel FULL en cada muerte; en una pelea con muchas muertes puede resultar largo (se corta con 3 saltos o con ESC).

---

# TERCERA REVISIÓN (2026-12-29)

Tres niveles, siempre separados: **Implementación** (código escrito), **Revisión estática** (comprobado leyendo código, sin ejecutar) y **Verificación pendiente** (solo se sabrá en el juego). Nada de lo que sigue se compiló ni se probó.

## 5. Firmas reales de 1.21.11 consultadas (revisión estática de fuentes externas)
No hay jars ni mapeos en el entorno; se leyeron, solo lectura, fuentes públicas de la misma versión: los parches de NeoForge (`patches/net/minecraft/...`, rama 1.21.x, que ya usa `Avatar`, `AvatarRenderer`, `Identifier`, `SubmitNodeCollector`, `CameraRenderState` y el arma `SPEAR`, es decir 1.21.11) y la rama 1.21.11 de Fabric API. Un parche solo muestra las líneas que cambia, así que lo que no aparece **no** queda confirmado.

| Elemento | Resultado | Fuente |
|---|---|---|
| `LivingEntityRenderer#extractRenderState(LivingEntity, LivingEntityRenderState, float)` | **confirmado** (descriptor idéntico al nuestro) | mixin de Fabric API `LivingEntityRendererMixin` |
| `EntityRenderer#extractRenderState(T, S, float)` + `finalizeRenderState(T, S)` posterior | confirmado (existe un gancho posterior a toda la extracción; no se usa) | parche de `EntityRenderer` |
| `LivingEntityRenderer#submit(S, PoseStack, SubmitNodeCollector, CameraRenderState)` | **confirmado**, declarado en esa clase | parche de `LivingEntityRenderer` |
| `Player#updatePlayerPose()` protegido, usa `Pose.SWIMMING` | **confirmado** | parche de `Player` |
| `HumanoidModel#rightArm/leftArm/head` públicos | **confirmado** (`this.model.rightArm` se lee desde otro paquete) | parche de `AvatarRenderer` |
| `EntityRenderState#ageInTicks`, `outlineColor` | confirmados; `lightCoords` **no** apareció | parches |
| `HumanoidModel#setupAnim(HumanoidRenderState)` | no aparece literal; `HumanoidModel<T extends HumanoidRenderState>` y `poseRightArm(T)` sí | parche de `HumanoidModel` |
| `PlayerModel`, `DeathScreen`, `ItemInHandLayer`, `ArmedEntityRenderState`, `ModelPart` | **sin parche: sin confirmar** | — |
| `ItemInHandRenderer#renderHandsWithItems` | el cuerpo aparece en un parche (`renderArmWithItem` para mano principal y secundaria) pero no el nombre de la firma | parche de `ItemInHandRenderer` |

Cambios por esto: la mixin de extracción y la de `submit` pasan a "descriptor confirmado"; `PlayerPoseMixin` también. No se reemplazó ningún acceso por otro "más estable" porque no existe en Fabric API un evento para modificar el modelo humanoide ni el estado de dibujo de jugadores: la alternativa documentada sería una mixin de todos modos.

## 6. Fallos silenciosos (`require = 0`): qué se hizo
- `MixinProbe` (sin imports de Minecraft) cuenta cuántas veces corre cada mixin; `MixinProbeClient` escribe **un aviso en el registro** a los 20 s en un mundo si una de las que deben correr siempre (extracción, `submit`, pose) no corrió nunca, y el comando de cliente **`/cuerpodiag`** muestra todos los contadores. Las que solo corren en su situación (miembros perdidos, muerte) se marcan "sin datos todavía". Es una ayuda para el diagnóstico, no una garantía: **su comportamiento tampoco está probado**.
- Quedan sin cubrir por contador: la reflexión (falla en silencio, solo cosmética) y los sonidos (si el nombre no estuviera en `sounds.json` Minecraft lo registra en el log como sonido desconocido).

## 7. Auditoría de fuentes de muerte
Qué hace cada fuente con `DeathContext` (clasificación en `RbdService.begin`, solo con punto de retorno):

| Fuente | Cómo muere el jugador | Categoría hoy | Estado |
|---|---|---|---|
| Muerte normal (caída, fuego, ahogo, lava, vacío, `kill`) | `AFTER_DEATH` sin atacante | ACCIDENT | implementado |
| Sangrado (`BodyService` → `p.kill`) | `AFTER_DEATH`, sin atacante | ACCIDENT | implementado (sin escena propia del desangrado: pendiente de decidir) |
| Combate con jugadores y mobs armados (p. ej. `Cultist`) | atacante vivo con objeto en mano | COMBAT | implementado |
| Criaturas y Mabeasts (`Wolgarm`, `Wagpig`, `BlackWingedRat`), `ShadowFigure`, `WitchFactorEntity`, Echidna | atacante vivo sin objeto | CREATURE | implementado por clasificación genérica; no hay jefes Mabeast (`MABEASTS.md`) |
| Maldición de Mabeast (`CurseService`, daño mágico sin atacante) | daño `magic()` | ACCIDENT | **no integrado a propósito**: no distingue la maldición de otro daño mágico sin tocar el sistema de Mabeasts |
| Ballena Blanca / Leviatán | `mobAttack(ballena)` **y** `magic()`/`generic()`/`explosion()` sin atacante (rayos, olas, vacío) | BOSS | implementado: atacante `LeviathanEntity`/`LeviathanPart`, **o** jugador en `LifausService.isParticipant` (único dato fiable del combate). Los daños del final se cubren por la lista de participantes |
| Dragón y Wither de vanilla | atacante | BOSS | implementado (jefes de vanilla, no del mod) |
| Intro del Jardín | daño bloqueado (`GardenIntro` `ALLOW_DAMAGE`) | — | el jugador no puede morir ahí: no hace falta integrar |
| Dimensión del Jardín | daño bloqueado | — | ídem |
| Lobo gigante, Petelgeuse, escenas del Arco 1 | no hay código de combate en esta rama (solo diseño y la rama del commit `c044f0c`, que no está integrada) | — | **no integrado**: `DeathContext.register(provider)` está listo; Petelgeuse expone `inCinematic()` |
| Muertes narrativas de los arcos | solo existen en documentos (`AUDITORIA_ARCO_1.md`, `docs/arco1/`) | — | **no integrado**: no existe el mecanismo en código |

Nada se registró en `DeathContext` con datos inventados.

## 8. Return by Death (revisión estática)
- **Una escena por muerte:** servidor, `RbdService.begin` ignora una segunda llamada del mismo jugador dentro de 10 ticks; cliente, `ReviveCinematic.onPayload` ignora un segundo aviso mientras el jugador sigue muerto en las fases SCENE/DEATH (una muerte nueva exige antes un respawn). Son salvaguardas nuevas: **no se probó** que `AFTER_DEATH` pueda repetirse.
- **Checkpoint, restauración de inventario, experiencia, efectos y posición:** no se tocaron. La escena solo retrasa la petición de respawn (`respawnAtS` cuenta desde DEATH); `AFTER_RESPAWN` → `restore`/`returnShared` es el mismo código.
- **Miembros perdidos:** la restauración del cuerpo (`BodyService.restoreBodyFrom`) y los límites de la bolsa siguen siendo los de la implementación anterior (pruebas puras de entonces); un miembro desprendido se borra cuando el cuerpo restaurado ya no lo tiene perdido.
- **Interrupciones:** ESC/pausa, 3 saltos (solo la escena), desconexión, límite duro de 45 s y una segunda muerte pasan por `release` (un solo ack). **Reconexión con el jugador muerto:** el estado del cliente es estático y vuelve a INACTIVE al salir del mundo; el servidor sigue con su lógica previa de reconexión (`rehydrate`/`resume`), sin cambios.
- **No se reemplaza nada:** la fase SCENE es previa; DEATH, MEMORIES, VOID y RETURN conservan su código. Si la escena falla al arrancar (`DeathSceneClient.play` devuelve falso o lanza) el flujo sigue directamente en DEATH.

## 9. Calidad visual (implementado, sin ver)
- **Anatomía del miembro desprendido:** brazos delgados (3 px) o anchos según el modelo de piel del dueño (por reflexión, se recuerda por id), y escala del dueño (`Attributes.SCALE`, sincronizada). Sigue sin dibujarse la superficie del corte.
- **Equipo:** peto en el brazo, pantalón y botas en la pierna, botas en el pie (capa 64x32 inflada como la armadura). Sin teñido de cuero, ribetes ni brillo. La armadura de un brazo delgado usa el brazo ancho de la armadura (como vanilla).
- **Poses de reacción:** además del encorvado, la cabeza y el torso se inclinan hacia el lado de la herida (brazo) o se cargan sobre la pierna sana (pierna).
- **Cámara y transiciones:** fundido a negro durante el último medio segundo de la escena de muerte (`DeathScene.fadeOut`) para enlazar con el negro de la presentación de Return by Death. Los planos son los mismos de la segunda revisión; la guarda contra paredes es la del motor (`CameraGuard`).
- **Visibilidad para todos:** máscara de miembros, pose de muerte, reacción y miembro desprendido son datos por entidad enviados a todos los que rastrean; la escena de cámara y el fundido solo los ve el dueño.

## 10. Sonidos (revisión de archivos, no de oído)
Siete archivos `.ogg` en `sounds/cine/` (mono, 44,1 kHz, Vorbis): `death_combat` 5,4 s, `death_creature` 5,8 s, `death_accident` 5,6 s, `death_narrative` 8,4 s, `death_cinematic` 5,4 s, `death_boss` 9,8 s, `limb_loss` 2,8 s. Medición de volumen medio entre −20,0 y −23,3 dB y picos entre −0,8 y −8,5 dB (nivelados en el generador). Todos están registrados como `cine.<nombre>` en `sounds.json`.
- **Condiciones de reproducción:** las seis de muerte suenan **una vez, al empezar la fase SCENE** (`Cine.play`, canal MASTER, sin atenuación); si no hay escena (nivel SHORT, o falla la cámara) no suenan y queda el sonido previo de Return by Death. Se superponen con los sonidos que ya tiene la presentación (latido, campanilla de muerte), y las colas largas (hasta 9,8 s) pueden mezclarse con ellos: **mezcla sin revisar**. `limb_loss` suena **posicional** en cada cliente que recibe el aviso de pérdida (canal PLAYERS), no para el dueño en pantalla completa.
- **Estado:** son síntesis propias (sin muestras ajenas) y **nadie los ha escuchado**: no se afirma que suenen bien, ni que el carácter de cada categoría sea el buscado. Los datos de arriba son solo técnicos.

---

# CUARTA ETAPA (2026-12-29) — integraciones de muerte: Petelgeuse, Mabeasts, narrativa, jefes

Sin compilar ni probar. Código de combate **no modificado** (ataques, IA, dificultad, maldiciones, arena).

## Petelgeuse: actualización tras traer `main` (47fd81a)
Al empezar la etapa el combate de Petelgeuse solo existía en el commit suelto `c044f0c`; al ir a publicar, `origin/main` ya lo incluía (47fd81a, "sin compilar"), así que se fusionó `main` en esta rama y se integró contra el código real. Leído: ids `mzcheckpoint:petelgeuse` / `mzcheckpoint:invisible_hand`; golpes `mobAttack(jefe)` y `mobAttack(dueño)` (manos); el jefe nunca muere (`DOWNED`); `ALLOW_DAMAGE` bloquea el daño a jugadores durante INTRO/TRANSFORM/final (no hay muertes dentro de sus cinemáticas, por eso no hay escena duplicada con `PetelCinePayload`); `Rewind.addListener` reinicia el combate tras volver (arena y manos: no se tocó); estados FIGHT/INTRO/TRANSFORM/DOWNED, fases 1–3 (la 3.ª es la araña).

## Implementado
- **`DeathContext`: Petelgeuse como BOSS** de dos formas: por id de atacante/causante directo (`registerBossType`, también para jefes futuros) y por contexto (daño sin atacante —derrumbe, rocas— con una Petelgeuse en estado FIGHT/TRANSFORM a ≤ `FIGHT_RADIUS`+6 bloques). No se modificó su código; la categoría no depende de la fase.
- **Maldición de Mabeast:** `CurseService.drain` llama antes del daño a `DeathContext.markCurse(p)` (una línea, no cambia la maldición). Solo el daño con esa marca del mismo tick se clasifica CREATURE (la lanzan los Wolgarm). El resto del daño `magic()` **sigue sin ser maldición**.
- **Ámbitos narrativos:** `DeathContext.enterScope/leaveScope(uuid, NARRATIVE|CINEMATIC)` (se ignoran otras categorías). Se limpian al desconectarse y al parar el servidor. **Nadie los llama todavía** (preparado, no usado).
- **Fases y arena:** las fases no se tocan; la categoría BOSS no depende de la fase. La restauración de la arena es la de Return by Death/`RewindAware` y la escena no la toca.

## Tabla de fuentes de muerte
| Fuente | Categoría | Punto de integración | Estado |
|---|---|---|---|
| Caída, fuego, ahogo, lava, vacío, `/kill` | ACCIDENT | `RbdService.begin` → `DeathContext.classify` | implementado (sin probar) |
| Sangrado (`BodyService`) | ACCIDENT | ídem | implementado; sin escena propia |
| Jugador u otro mob armado | COMBAT | `attacker()` | implementado |
| Wolgarm, Wagpig, BlackWingedRat, Cultist, ShadowFigure, Witch Factor, Echidna | CREATURE (COMBAT si lleva arma) | `attacker()` | implementado por clasificación genérica |
| Drenaje de maldición de Mabeast | CREATURE | `markCurse` en `CurseService.drain` | **implementado** (nuevo) |
| Otro daño mágico sin atacante | ACCIDENT | — | no se confunde con maldición |
| Lobo gigante | (CREATURE por atacante; BOSS si se registra) | `registerBossType(id)` cuando exista | **preparado**: solo hay diseño (`DISENO_LOBO_GIGANTE.md`), sin entidad |
| Petelgeuse y manos | BOSS | `BOSS_TYPES` por id + proximidad con la pelea activa | **implementado** contra el código de `main` (sin compilar/probar) |
| Ballena Blanca / Leviatán | BOSS | atacante o `LifausService.isParticipant` | implementado |
| Dragón y Wither vanilla | BOSS | atacante | implementado |
| Jardín (intro y dimensión) | — | daño bloqueado | no aplica |
| Muertes narrativas de arcos | NARRATIVE | `enterScope/leaveScope` o `register(Provider)` | **preparado**: no existe ninguna en código; no se inventó escena |

## Integridad (revisión estática)
- Una presentación por muerte y por jugador: guardas de servidor (10 ticks) y cliente (ya implementadas); varios jugadores muriendo a la vez reciben cada uno la suya.
- Checkpoints, restauración de jugador/entidades e inventario: no tocados.
- ESC / tres saltos / desconexión: sin cambios respecto a §8; el estado de ámbitos y marcas de maldición se limpia al desconectarse y al parar el servidor.
- **Pendiente de verificar en el juego:** todo lo anterior; que `EntityType.getKey(...)` dé los ids esperados; que el radio de proximidad no clasifique como jefe una muerte ajena cercana; escena de muerte frente a la cinemática de otro jugador (`PetelCinePayload`).
