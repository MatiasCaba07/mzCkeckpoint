# Daño localizado por partes del cuerpo — diseño cerrado (Etapa 1)

**Estado: diseño cerrado, sin implementar.** Versión 3 (26-dic-2026). No hay código, no se compiló y no se probó nada.
Esta versión incorpora las instrucciones definitivas del encargo y **reemplaza** lo que decía la versión 2 donde la contradice. Los cambios principales respecto de la versión 2:

| Tema | Versión 2 (descartada) | Versión 3 (vigente) |
|---|---|---|
| Lesiones permanentes | Capa persistente independiente que sobrevivía a Return by Death | **No existe.** Todo el estado corporal es reversible y vuelve con el checkpoint |
| Retorno a un estado previo a la pérdida | Se reaplicaba la pérdida | **Se recuperan las extremidades** del checkpoint |
| Cómo se evita volver sin extremidad | Invariante I1 + cicatrización de retorno | **Los checkpoints se suspenden** mientras falte una extremidad y se conserva el último válido |
| Pérdida de una parte | Inmediata al llegar a 0 | **Ventana crítica de ~2 s** y luego se confirma |
| Cinemáticas | Una al perder cada parte | **Solo cinemáticas de muerte**; la pérdida no tiene cinemática |
| Mano principal | Opción A o B pendiente | **Opción A** decidida (con investigación obligatoria previa) |
| Tope de pérdidas | «¿Tope de 3?» pendiente | **Sin tope artificial**; solo restricciones naturales de supervivencia |
| Sección 11 | Decisiones pendientes | **Totalmente resuelta** |

Rama de documentación: `docs/dano-localizado` (parte de `main`). Este documento es lo único que se modifica en esta tarea.

> Nota sobre «la documentación de la Etapa 1 / primer arco»: en el repositorio no existe un conjunto de documentos con ese nombre (hay «Etapa 1» de otros temas en
> `AUDITORIA.md`, `CAMBIOS.md` y `ESTADO_DEL_PROYECTO.md`). Este archivo es el documento propio de la característica; se enlaza desde el índice del primer arco cuando exista.

---

## 0. Resumen de decisiones definitivas y valores provisionales

### 0.1 Decisiones definitivas (no se vuelven a discutir en la implementación)
1. **Sistema corporal propio** de ZeroCheckpoint, sin dependencia de First Aid ni de otros mods de salud (§2).
2. **Todo el estado corporal es reversible** y forma parte de Return by Death. **No hay persistencia independiente** que impida restaurar el cuerpo (§4).
3. **No existe regeneración** de extremidades: ni natural, ni por tratamientos normales, pociones, NPC, magia o recetas. La **única** vía de recuperarlas es que Return by Death vuelva al último checkpoint válido anterior a la pérdida (§6).
4. **Cuando se pierde una extremidad se suspenden todos los guardados y actualizaciones de checkpoints**; se conserva intacto el último checkpoint válido; la suspensión dura hasta restaurar correctamente el cuerpo (§6).
5. **Nunca** se guarda un checkpoint con una extremidad perdida (ni con una en ventana crítica) (§6.3).
6. Restricciones naturales de supervivencia en el ciclo actual (§3.3): ambos brazos perdidos = muerte; ambas piernas perdidas = muerte; ambos pies (sin ser ambas piernas) = arrastre y desangrado crítico; se puede llegar a un brazo + una pierna + el otro pie. **Sin tope artificial de partes.**
7. **Ventana crítica de ~2 s** antes de confirmar la pérdida de brazo, pierna o pie (cabeza y torso no la usan) (§3.2).
8. **Perder una pierna implica perder el pie del mismo lado** (estado, modelo, animaciones, movimiento, interacciones y restauración) (§3.3).
9. **Mano principal perdida: opción A** (el brazo restante pasa a ser la mano activa). La investigación previa sobre `getMainArm` es obligatoria antes de implementarla (§5.2, §12).
10. **Las cinemáticas son cinemáticas de MUERTE**, no de amputación. La pérdida de extremidades no tiene cinemática propia (§9).
11. **Punchy Moves es una caja negra**: no se descompila, no se copia código, no se inventan APIs. Solo documentación pública, API oficial o autorización expresa del autor. El sistema corporal funciona sin él (§8).
12. **Árbitro único de cámara** antes de implementar nuevas cinemáticas (§9.1).
13. Sin sistemas duplicados de salud, animación o cámara.

### 0.2 Valores provisionales (punto de partida; se calibran en pruebas de juego **posteriores a la implementación**)
| Valor | Provisional |
|---|---|
| Salud inicial por parte | cabeza 8, torso 12, cada brazo 6, cada pierna 8, cada pie 4 |
| Tasas de desangrado | Leve 0,2 %/s, Grave 0,5 %/s, Crítico 1,3 %/s |
| Duración de la ventana crítica | ≈ 2 s (40 ticks de servidor) |
| Umbrales y salvaguardas de §6.3 (sangre mínima para guardar) | 60 % (a calibrar) |
| Factor/tope de desborde de daño al torso, escalones y velocidades de movimiento, curva de efectos por sangre | a definir en calibración |
Ninguno es balance definitivo.

---

## 1. Hallazgos previos al diseño (auditoría)

### 1.1 Punchy Moves en este proyecto
- **ZeroCheckpoint no integra Punchy Moves.** Buscado en código, `build.gradle`, `fabric.mod.json`, documentos e historial: sin una sola referencia. Convive en el modpack como mod aparte.
- Según su página pública es un mod **solo de cliente** (animaciones de tercera persona y cámara dinámica) cuyas animaciones llegan por packs de recursos. Su licencia es ARR.
- **No se inspeccionó el interior de su JAR** (la licencia prohíbe decompilar, estudiar y analizar, también con IA). Se intentó una descompilación al recibirlo, no produjo salida y la copia de trabajo se borró. Nada de este diseño usa su interior (§8).

### 1.2 El proyecto no dibuja el modelo del jugador
Ningún archivo del mod toca el modelo, la skin ni las capas del jugador; todos los modelos propios son de entidades (Echidna, Ballena, Mabeasts, Culto, Satella). El cuerpo visual del jugador será **terreno nuevo**, justo donde Punchy Moves, otros mods de skins y nuestras cinemáticas pueden chocar.

### 1.3 Puntos de integración existentes (verificados leyendo el código)
| Pieza | Dónde | Qué ofrece / qué hay que saber |
|---|---|---|
| Estado reversible del jugador | `Rewind.PLAYER_STATE` (`PlayerStateRegistry`) | Cada sistema registra captura y restauración; un fallo no frena a los demás. Lo usan `powers` y `guiltywhip`. Se restaura **después** de `applyPlayer` (inventario, XP, salud, hambre, efectos). |
| Captura de un checkpoint | `ZeroCheckpoint.save(p)` | Copia inventario, XP, salud, hambre, efectos, `Rewind.capture` (mundo) y `Rewind.capturePlayer` (registro de estado de jugador). |
| Muerte y retorno | `AFTER_DEATH` → `RbdService.begin` (cinemática) → `AFTER_RESPAWN` → `ZeroCheckpoint.restore` | La muerte es **real** (respawn vainilla) y después se restaura el checkpoint. `RbdService.shield` protege el retorno (hasta ~20 s). |
| Daño | `ServerLivingEntityEvents.ALLOW_DAMAGE` (7 registros en el mod) | Punto para repartir el daño; hay que fijar su orden (Return by Death primero). |
| Historial de checkpoints | `ZeroCheckpoint.history` (`Map<UUID, ArrayDeque<Checkpoint>>`, máx. 10) | **Solo en memoria**: no sobrevive a reiniciar el servidor; se vacía en `SERVER_STARTING` y `SERVER_STOPPED`. |
| Política de retorno | `CheckpointPolicy.select/push` | Muerte normal: usa el más nuevo y no consume. **Bucle de muertes:** descarta el más nuevo y retrocede uno (nunca vacía el historial). |
| Entidades e ítems al retornar | `Rewind.restoreEntities` | Restaura mobs e ítems del radio; **elimina** los ítems que no existían en el checkpoint (verificado en el código: contadores `moved/recreated/removed`). |
| Diario de bloques | `BlockJournal` | Un segmento por checkpoint; tope de 4.000.000 entradas por segmento, luego «no se guardan más cambios» (ver riesgo R7). |
| Cámara | `CameraCinematicMixin`, `DirectorCameraMixin`, `GardenVideoCameraMixin`, `ReviveCinematic` | Prioridad implícita por orden de código; sin árbitro único (§9.1). |
| Motor cinematográfico | `direct/`, `client/direct/` | Tomas, splines, handheld, guardia de cámara, ocultar HUD/mano, bloqueo de controles con salida de seguridad. |

### 1.4 Lo que no existe todavía
- **Liria:** no aparece en el código, los datos ni los documentos. NPC futuro; aquí solo se define su interfaz (§10.3).
- **Objetos médicos y sus recetas:** no hay. No se inventan recetas definitivas (§10.4).

---

## 2. Investigación técnica: mod de RLCraft y reutilización

- RLCraft (1.12.2) incluye **First Aid** de *ichttt* y *TechnikforLife* (1.6.20 en RLCraft 2.9.x): daño localizado en cabeza, torso, brazos, piernas y pies, con armadura por zona. Es Forge y de versiones antiguas.

| Opción | Versión / loader | Licencia | Veredicto |
|---|---|---|---|
| First Aid original (ichttt) | Forge 1.12.2 … 1.20.x | GPL-3.0 | No corre en Fabric 1.21.11. |
| First Aid New (maoruiQa) | Fabric 1.21.1 y 26.x (su changelog menciona líneas «legacy» 1.21.11) | GPL-3.0 (declarado) | Solo como referencia de ideas. Usarlo o copiarlo impondría GPL-3.0 y no cubre nuestras reglas. |
| Baidan546's Locational Health | Fabric 1.21.11, 8 partes | ARR (sin código público) | Mod aparte; no ampliable. Sus reglas no coinciden con las nuestras. |
| Otros forks (1.19.2, 1.20.1, etc.) | otras versiones | GPL / varias | Sin relevancia. |

- Licencia de ZeroCheckpoint: `All-Rights-Reserved` → incompatible con incorporar código GPL-3.0.
- **Decisión: sistema propio** («Cuerpo»), con comportamiento inspirado en First Aid pero escrito desde cero: (1) nuestras reglas (pérdida con ventana, retorno que recupera extremidades, checkpoints protegidos, desangrado) no existen en ninguna alternativa; (2) el estado debe colgar de `Rewind.PLAYER_STATE`; (3) licencias; (4) no hay port confirmado y mantenido para 1.21.11 que podamos extender.
- Coexistencia: si el modpack trae además First Aid New o el mod de Baidan habría **dos sistemas de salud**. Se declara `breaks` en `fabric.mod.json` para ambos (ids reales por confirmar en la implementación).

---

## 3. Modelo corporal

### 3.1 Partes, salud y estados
Ocho partes: cabeza, torso, brazo izquierdo, brazo derecho, pierna izquierda, pierna derecha, pie izquierdo, pie derecho. Cabeza y torso son **vitales**: a 0 el jugador muere (sin ventana).
Salud inicial (provisional, §0.2): cabeza 8, torso 12, brazos 6, piernas 8, pies 4 (suman 56). La barra vainilla pasa a ser un **resumen proporcional**; la fuente de verdad es el cuerpo.
Estados visibles de cada parte: **Sana** (≥ 75 %), **Lesionada** (25–75 %), **Crítica** (< 25 % o en ventana crítica), **Perdida** (extremidad confirmada como perdida; dura el ciclo, §6). «Inutilizada» deja de existir como estado recuperable.
«Brazo derecho = mano principal» se define con `getMainArm()`; con la opción A (§5.2) la mano activa pasa a ser la del brazo que queda.

### 3.2 Ventana crítica (~2 s)
Aplica a brazos, piernas y pies; **no** a cabeza ni torso.
1. Un golpe lleva la parte a 0 (o supera su salud restante): la parte entra en **estado crítico temporal** (no se pierde todavía). Cuenta en ticks de servidor (40 ticks; pausa-segura, no depende del reloj del cliente).
2. Durante la ventana el jugador puede aplicar un **tratamiento de emergencia** (objeto médico de uso instantáneo, §10.2). La ventana es independiente por parte.
3. Si recibe el tratamiento adecuado antes de que venza: la parte queda en **1 de salud, Crítica**, el objeto se consume y la parte **no puede volver a entrar en ventana durante un tiempo de refracción** (provisional 10 s) — un segundo golpe en ese lapso la pierde sin ventana.
4. Si vence sin tratamiento: **se confirma la pérdida**: la parte pasa a Perdida, empieza el desangrado que corresponda y se **suspenden los checkpoints** (§6).
5. Daño adicional recibido durante la ventana **no la extiende ni la reinicia**.
6. Medidas para que no sea «fácilmente reversible»: el tratamiento de emergencia es un objeto con coste, deja la parte en 1 de salud, tiene refracción y no cura el desangrado ya iniciado en otras partes.
7. La muerte (cualquiera) cancela las ventanas: el retorno restaura el estado del checkpoint.
8. Un jugador en ventana crítica en **ambos brazos** (o ambas piernas) y sin tratamiento pierde ambos al vencer → muerte (§3.3).

### 3.3 Restricciones naturales de supervivencia (ciclo actual) y tabla de consecuencias
Son reglas de **supervivencia del cuerpo durante el ciclo**; no son la protección de checkpoints (esa está en §6). **Sin tope artificial** de partes perdidas.

- **Pierna perdida ⇒ pie del mismo lado perdido.** El pie «perdido» es: su pool en 0 **o** la pierna de ese lado perdida. No hay estado «pierna perdida con pie funcional».
- **No se puede conservar** el par de brazos perdido ni el par de piernas perdido: completar el par **mata** (y se activa Return by Death, que restaura el estado del checkpoint, con las extremidades).
- **Sí se puede** llegar a: un brazo + una pierna (con su pie) + el otro pie. En ese caso ambos pies están perdidos → **arrastre obligatorio**.

| Situación (ciclo actual) | Muerte | Desangrado | Movilidad | Manos |
|---|---|---|---|---|
| Un brazo perdido | no | **Grave** | normal | solo la mano restante (§5.2); ítem de la mano perdida no se usa ni se ve |
| Ambos brazos perdidos | **sí** (retorno) | — | — | — |
| Un pie perdido (solo el pie) | no | Leve | caminar/correr con movilidad reducida, marcha irregular | normales |
| Una pierna perdida (y su pie) | no | **Grave** | solo caminar, sin correr, velocidad muy reducida, animación adaptada | normales |
| Ambas piernas perdidas | **sí** (retorno) | — | — | — |
| Ambos pies perdidos, sin ser ambas piernas | **no** inmediata | **Crítico** | **arrastre** (pose y cámara bajas) | normales |
| Cabeza o torso a 0 | **sí** | — | — | — |

- **Reparto del daño (no aleatorio):** por origen y lugar del impacto. Cuerpo a cuerpo y proyectiles: altura del punto de impacto respecto de la caja del jugador y lado respecto de su orientación; caídas: pies y piernas; explosiones: partes expuestas con atenuación; fuego, ahogo, veneno y magia: torso/cabeza o reparto fijo por tipo (tabla por definir; los daños propios de la Ballena y del Culto se leen por categoría **sin tocar sus archivos**). Armadura: yelmo → cabeza, peto → torso y brazos, grebas → piernas, botas → pies (criterio de First Aid, implementación propia).
- **Desborde:** el daño que sobra de una extremidad entra al torso con factor reducido y tope por golpe (valores provisionales), para que un solo golpe no mate por desborde.

---

## 4. Arquitectura: una sola capa reversible

```
 daño ─────────►  ┌──────────────────────────────┐
 tratamientos ─►  │ BodyService (servidor, único) │ ──► sincronización (dueño + cercanos)
                  │ reparto · ventana · pérdidas  │
                  │ desangrado · compuerta        │
                  └──────────────┬───────────────┘
                                 │ lee / escribe
                          ┌──────▼───────┐        ┌────────────────────────────┐
                          │  BodyState   │◄──────►│  Snapshot en el checkpoint  │
                          │ (estado vivo)│ captura│  Rewind.PLAYER_STATE "body" │
                          └──────────────┘ /rest. └────────────────────────────┘
```

- **Un único `BodyState` por jugador** con: salud por parte; ventanas críticas activas; partes perdidas del ciclo; desangrado (nivel, sangre); tratamientos activos; bolsa de reserva de objetos (§5.3); dolor. No hay una segunda copia «verdadera».
- **Snapshot:** se registra con `Rewind.PLAYER_STATE.register("body", captura, restauración)`. La captura es una copia inmutable completa; la restauración **sustituye por completo** el `BodyState` por el snapshot (no lo mezcla ni «reimpone» nada).
- **No existe `BodyPersistent` ni capa de historial de lesiones.** Se eliminan de la versión 2: la bolsa persistente, el invariante I1 y la «cicatrización de retorno».
- **Guardado en el jugador:** el `BodyState` vivo se guarda en los datos del jugador (attachment de Fabric con códec, `copyOnDeath`, como `PowerService`) **solo** para que el cuerpo actual sobreviva a guardar/cargar el mundo y al reinicio del servidor. No es una persistencia independiente que contradiga el retorno: la restauración de Return by Death sobrescribe ese estado vivo con el del checkpoint. (Interpretación de esta versión; ver riesgo R1 sobre el reinicio.)
- **`BodyService.applyDerived(player)`** (antes `reconcile`): tras **cualquier** cambio de `BodyState` (restauración, unión al servidor, cambio de dimensión, respawn) recalcula lo derivado: ranuras bloqueadas, atributos de movimiento, pose de arrastre, resumen de la barra vainilla, sincronización al cliente. Es idempotente y **no decide qué extremidades existen**; eso lo decide el `BodyState` restaurado.
- **Orden de restauración:** `applyPlayer` fija inventario, XP, hambre, efectos y la salud vainilla del checkpoint → `Rewind.restorePlayer` restaura el cuerpo → `applyDerived` vuelve a calcular el resumen vainilla desde las partes (y no al revés).

---

## 5. Funcionamiento por parte

### 5.1 Brazos
- Brazo perdido: esa mano **no puede usar objetos** (usar, atacar, colocar). Su ranura (la mano secundaria, o la principal según §5.2) queda bloqueada.
- Modelo: la parte se oculta/pliega en el modelo del jugador (estética cúbica; sin sangre dibujada; el muñón se resuelve con una manga lisa — decisión de arte).
- Ambos brazos perdidos = muerte. Las manos disponibles nunca llegan a cero.

### 5.2 Mano principal perdida — **opción A decidida**
Cuando se pierde la mano principal, el brazo restante pasa a ser la **mano activa**: el jugador sigue usando las funciones normales de Minecraft con la mano que conserva, y el juego (lógica y modelo) se comporta como si esa fuera su mano principal. Técnica prevista: sobrescribir qué brazo se considera principal (mixin sobre `Player#getMainArm`, cliente y servidor).
**No se implementa todavía.** Antes es **obligatorio** investigar y documentar las consecuencias (lista de investigación en §12.1) para: inventario, uso de objetos, interacciones con bloques, modelo del jugador, animaciones, skins y otros mods. Criterio: sin incompatibilidades innecesarias; si la investigación muestra que el mixin amplio es demasiado invasivo, se acota el alcance (por ejemplo, solo en la lógica del servidor y el modelo) o se documenta una alternativa concreta antes de implementar, sin cambiar la decisión de fondo (el brazo que queda actúa como mano activa).
La restauración por Return by Death devuelve el brazo perdido y, con él, la mano principal original.

### 5.3 Inventario y objetos de una extremidad perdida
- Al confirmarse la pérdida de un brazo: el ítem de su mano pasa a la primera ranura libre del inventario (se **mueve**, no se copia). Si no hay espacio, va a una **bolsa de reserva** dentro de `BodyState` (reversible); el jugador la vacía desde la sección «Cuerpo» cuando libere ranuras. Nada se suelta al mundo por esta vía.
- **No hay duplicados con Return by Death:** el checkpoint se tomó con todas las extremidades, con cada ítem en su ranura original. Al restaurar se reemplaza **todo** (inventario del checkpoint + `BodyState` del checkpoint, cuya bolsa está vacía), así que el ítem aparece una sola vez y en su mano original. Lo ocurrido después del checkpoint (movimientos, bolsa) se descarta junto con todo lo demás. Los ítems soltados después se eliminan al restaurar (`Rewind.restoreEntities` elimina los ítems que no existían en el checkpoint).
- Ranura bloqueada: no acepta ítems (arrastrar, intercambiar con `F`, atajos, hotbar) y no permanece seleccionada si queda inutilizable.

### 5.4 Piernas y pies
- Pie perdido (solo el pie): velocidad reducida moderada (modificador de atributo con id propio), marcha irregular, correr con penalización fuerte.
- Pierna perdida (y su pie): solo caminar, sin correr, salto muy reducido, velocidad muy reducida, animación de marcha adaptada.
- **Ambos pies perdidos (incluye pie por pierna):** arrastre — pose de nado/gateo forzada en tierra (vainilla ya usa `Pose.SWIMMING` al reptar bajo un bloque; se toma como base), velocidad mínima, cámara baja.
- Ambas piernas perdidas: muerte.
- Escaleras, escalada, nado y vehículos: tabla de interacciones a definir en implementación (mínimo viable: escalones de medio bloque sí, de uno no).

### 5.5 Desangrado
Modelo con un **volumen de sangre** (0–100 %) y una **tasa** según la herida (valores provisionales, §0.2):

| Nivel | Origen | Tasa | Tiempo hasta 0 % sin tratar | Se detiene con |
|---|---|---|---|---|
| Leve | pie perdido solo; partes Críticas | 0,2 %/s | ≈ 8 min | vendaje, o cede solo con el tiempo |
| Grave | brazo o pierna perdidos | 0,5 %/s | ≈ 3,5 min | torniquete (frena) + sutura (detiene) |
| Crítico | ambos pies perdidos | 1,3 %/s | ≈ 80 s | torniquete doble + sutura **urgente** |

- Efectos escalonados: < 70 % viñeta pálida y pulso discreto; < 40 % visión y sonido amortiguados, fatiga; < 20 % lentitud severa y temblor mínimo de cámara; 0 % = muerte (retorno).
- **Estabilizar no regenera nada:** detiene el desangrado y la sangre se repone de forma pasiva (más rápido comiendo, a definir).
- Indicadores discretos: íconos y color en la sección «Cuerpo», gota estilizada junto a la barra al sangrar (se oculta durante cinemáticas), pulso en la viñeta; partículas cúbicas pequeñas y apagadas a baja frecuencia (desactivables); nada realista ni explícito.
- Tick de desangrado: 1 vez por segundo en el servidor; sincronización por cambios de nivel o cada 5 s.
- **Todo el desangrado es parte del estado reversible** (§6.5): vuelve con el checkpoint.

---

## 6. Return by Death y protección de checkpoints (núcleo del diseño)

### 6.1 Principio
Cuando el protagonista pierde una extremidad **se suspenden automáticamente todos los guardados y actualizaciones de checkpoints**. El último checkpoint válido (con todas las extremidades) queda intacto; si el protagonista muere, Return by Death lo devuelve a ese checkpoint y **recupera las extremidades**; una vez restaurado correctamente el cuerpo, se reactiva el guardado. **No existe** otra vía de recuperar una extremidad.
Corolario: las pérdidas **duran el ciclo actual** y no sobreviven al retorno cuando el checkpoint conservado es anterior a la pérdida (que, por la suspensión, lo es siempre).

### 6.2 La compuerta de checkpoints (`BodyGate`)
La suspensión **no es un indicador aparte** que alguien tenga que acordarse de apagar: es una **condición derivada del estado corporal**, evaluada en cada intento de guardado.

`puedeGuardar(jugador)` es verdadero solo si **todas** son ciertas:
1. Ninguna extremidad está **Perdida**.
2. Ninguna extremidad está en **ventana crítica**.
3. No hay una **restauración corporal pendiente** de ese jugador (flag explícito que se activa al morir con la suspensión vigente y se apaga al verificar la restauración, §6.4).
4. Salvaguarda anti-bucle (provisional): sin desangrado Grave/Crítico y sangre ≥ 60 % (§6.5).
Ser derivada hace que **sobreviva** al guardar/cargar y al reinicio: si el jugador se conecta con una extremidad perdida, no se guarda nada.

### 6.3 Todas las rutas de guardado y cómo quedan cubiertas
Verificado en el código actual (`ZeroCheckpoint.java`): **todas** las rutas terminan en el método privado `save(ServerPlayer)`; ninguna otra clase lo llama, y `Rewind.capture/capturePlayer` solo se invocan desde `save`. Por eso hay **un único punto de control**: la primera línea de `save()` consulta la compuerta y devuelve sin hacer nada si está cerrada (en la implementación futura; hoy `save()` solo se detiene si hay un trabajo de restauración pendiente).

| Ruta actual | Dónde | Cobertura |
|---|---|---|
| Autoguardado cada 60 s | `onServerTick` → `save` | Compuerta en `save()`. Hoy ya se salta por: 30 s sin guardar tras reaparecer, trabajo de restauración pendiente y salud ≤ 0. |
| Guardado al unirse al servidor | `JOIN` → `save` | Compuerta en `save()`. **Importante:** sin ella, conectarse con una extremidad perdida guardaría un checkpoint inválido. |
| Guardado manual `/checkpoint` | comando → `save` | Compuerta en `save()`. Debe responder un error claro en español latino («No puedes guardar un punto de retorno con el cuerpo herido») en lugar de «Checkpoint saved.». |
| Actualización de checkpoints existentes | — | **No existe**: un `Checkpoint` es un `record` inmutable; el historial solo se modifica con `push` (agrega, y descarta el más viejo si hay más de 10), `select` en bucle (descarta el más nuevo) y `resetState`. Sin guardados, `push` no ocurre, así que el último válido no puede desplazarse por antigüedad. |
| Otros mecanismos | — | Revisados: ninguna otra clase crea o modifica puntos de retorno. Todo servicio nuevo que quiera guardar debe pasar por `save()`; se agrega una regla de revisión (prohibido crear `Checkpoint` fuera de `save`). |

### 6.4 Conservación del último checkpoint válido y reactivación
- **Invariante C1:** *todo checkpoint del historial fue tomado con la compuerta abierta*, es decir, con todas las extremidades presentes y ninguna en ventana crítica. Por tanto **ningún** checkpoint, nuevo ni antiguo, puede devolver a un estado con una extremidad perdida. Defensa en profundidad: `select()` rechazaría (y registraría como error) un snapshot con extremidad perdida; con C1 eso no debería ocurrir.
- **Nunca se sobrescribe ni elimina el último válido por una pérdida:** la pérdida no ejecuta ninguna operación sobre el historial. El único modo de que el historial pierda su elemento más nuevo es el **retroceso por bucle de muertes** (`CheckpointPolicy.select(loop)`), que es política de bucle existente (no una amputación) y retrocede a otro checkpoint igualmente válido por C1.
- **Secuencia con una pérdida:**
  1. Se confirma la pérdida (§3.2) → compuerta cerrada (condición 1) → no se guarda nada.
  2. (Opcional) el jugador sigue jugando con la extremidad perdida; ningún guardado ocurre.
  3. Muere (por lo que sea, incluido desangrado o completar un par) → se levanta la marca «restauración corporal pendiente» (condición 3).
  4. `AFTER_RESPAWN` → `restore()` → `applyPlayer` → `Rewind.restorePlayer` (restaura `BodyState` del checkpoint: extremidades, salud por parte, heridas y desangrado de ese momento) → `applyDerived`.
  5. **Verificación de restauración correcta:** `BodyState` actual == snapshot del checkpoint y ninguna extremidad perdida. Si falla, se registra el error y se mantiene la compuerta cerrada (condición 3) hasta lograr un estado coherente (se reintenta y, como último recurso, cuerpo sano; ver R1).
  6. Si la verificación pasa: se apaga la marca y la compuerta vuelve a evaluar solo las condiciones 1, 2 y 4 → abierta. A eso se suma el bloqueo existente de **30 s** sin autoguardado tras reaparecer y la espera a que terminen los trabajos de bloques (`jobs`).
- **Sin checkpoint** (jugador sin historial): el comportamiento vigente no cambia (respawn vainilla); ver R1 para el estado del cuerpo en ese caso.

### 6.5 Heridas y sangrado: restaurados desde el checkpoint, sin bucles de muerte inmediata
Al regresar, el cuerpo vuelve a **exactamente** lo que había en el checkpoint:
- salud de cada parte; heridas y estados (Lesionada/Crítica) que existían; **estados de desangrado y volumen de sangre** que existían; extremidades que estaban presentes;
- desaparecen las lesiones y el desangrado producidos después del checkpoint.
Cómo se evitan los ciclos de muerte por sangrado:
1. Los desangrados Grave y Crítico nacen **solo** de pérdidas de extremidad, y toda pérdida cierra la compuerta ⇒ **ningún checkpoint contiene un desangrado Grave/Crítico** (condición 4 lo refuerza).
2. Un checkpoint solo puede contener, como máximo, un desangrado Leve (muy lento) y sangre ≥ 60 % (salvaguarda provisional): volver a él nunca deja al jugador a segundos de morir.
3. El retorno concede el escudo de daño habitual de `RbdService` (hasta ~20 s) y 30 s sin autoguardado.
4. Existen tratamientos y consecuencias funcionales (§10.2) para el desangrado dentro del ciclo.

### 6.6 Cómo muere el cuerpo (causas)
La muerte por reglas corporales (cabeza/torso a 0, completar un par de brazos o piernas, sangre a 0) se produce con un **daño propio con tipo de daño dedicado** (por ejemplo `body_loss`, `bleeding`, definidos como recursos en la implementación) para que `AFTER_DEATH` y `RbdService.begin` puedan elegir la cinemática de muerte adecuada (§9). `RbdService` clasifica hoy por caída/ahogo/fuego/mob/otro; se añadirán las categorías corporales sin alterar las existentes.

### 6.7 Guardar/cargar, reinicio y caída del servidor
- El cuerpo vivo se guarda con los datos del jugador (§4) y **se escribe de inmediato al confirmar una pérdida** (se fuerza el guardado del jugador) para que un cierre forzado no deshaga la lesión.
- **Reinicio del servidor:** el historial de checkpoints está solo en memoria y se vacía al iniciar y detener el servidor. El cuerpo con una extremidad perdida sí vuelve al cargar el jugador, y la compuerta (derivada) sigue cerrada. **Pero no habrá checkpoint al cual regresar** → ver R1.
- Si más adelante los checkpoints se persisten en disco, el snapshot `"body"` debe serializarse con ellos (mismo códec, con versión de esquema).

### 6.8 Multijugador y muertes simultáneas
- Todo es **por jugador** y el servidor es la autoridad: attachment, snapshot, compuerta y marca de restauración pendiente son por UUID. No hay estado corporal compartido.
- Dos jugadores que mueren a la vez: cada uno recorre su propia secuencia `AFTER_DEATH → AFTER_RESPAWN → restore → verificación`. Las pérdidas de uno no suspenden los checkpoints de otro.
- Pérdida y muerte en el mismo tick (por ejemplo, una explosión): el orden dentro de `ALLOW_DAMAGE` debe cerrar la compuerta **antes** de que el jugador pueda morir; si la muerte ocurre en el mismo golpe, el retorno restaura el checkpoint de todas formas. Cubrirlo con una prueba específica.
- Muerte durante una restauración en curso: `ZeroCheckpoint` ya gestiona los trabajos pendientes (`finishPendingBlocks`); la verificación corporal solo depende del estado del jugador.
- Tratar a otro jugador (tratamientos sobre un objetivo): la API admite un objetivo desde el principio; el uso entre jugadores queda como extensión.
- Sincronización: el dueño recibe el cuerpo completo; los demás solo lo visual (partes perdidas y pose de arrastre).

### 6.9 Verificación de coherencia con el sistema actual
Escenarios recorridos contra el código de `ZeroCheckpoint`/`CheckpointPolicy`/`Rewind` y las reglas de este documento:

| # | Escenario | Resultado esperado | Estado en el código actual |
|---|---|---|---|
| E1 | Todas las extremidades; autoguardado, `/checkpoint` o unirse | Guarda con normalidad | Funciona hoy |
| E2 | Pierde un brazo; pasa el autoguardado | **No** guarda | Requiere la compuerta en `save()` (única entrada) |
| E3 | Pierde un brazo y escribe `/checkpoint` | Rechazado con mensaje | Requiere la compuerta |
| E4 | Pierde un brazo, se desconecta y vuelve | Al unirse **no** guarda (hoy `JOIN` guardaría) | **Brecha actual cerrada por la compuerta** |
| E5 | Pierde un brazo y muere por otra causa | Vuelve al último válido, con ambos brazos | `restore()` ya usa el más nuevo del historial |
| E6 | Pierde un brazo y muere varias veces seguidas (bucle) | Retrocede un checkpoint por bucle; todos válidos (C1) | `select(loop)` ya lo hace |
| E7 | Completa el par de brazos/piernas | Muere y vuelve con todas las extremidades | Requiere muerte con tipo de daño propio |
| E8 | Ambos pies perdidos sin tratar | Desangrado crítico; si muere, vuelve a un checkpoint sin sangrado grave | Garantizado por C1 + condición 4 |
| E9 | Reinicio del servidor con una extremidad perdida | Sin checkpoints | **Brecha: R1** |
| E10 | Dos jugadores, uno amputado | El otro sigue guardando | Compuerta por jugador |
| E11 | Pérdida durante `jobs` (restauración de bloques en curso) | No guarda (ya bloqueado) | Funciona hoy |
| E12 | Estancia larga con la extremidad perdida | Sin guardados durante todo ese tiempo | **Riesgos R6 y R7** |

---

## 7. Evaluación de bloqueos permanentes de la progresión

Con las reglas definitivas el cuerpo del ciclo solo empeora por pérdidas nuevas y **siempre** puede volver a un estado completo muriendo (Return by Death). Riesgos analizados:
1. **Bucle de muerte inmediata por sangrado:** descartado por C1 y la compuerta (§6.5).
2. **Dos manos obligatorias:** nunca quedan cero brazos (el par mata). Hay que **auditar** interacciones que exijan ambas manos (Cuña de Resonancia, ceremonia del té, Colgante del Jardín, ítems de la mano secundaria).
3. **Movimiento reducido o arrastre:** auditar saltos obligatorios, parkour de estructuras (templos, Árbol de Flugel, Santuario, salas de Pléyades) y huidas contra jefes con embestidas (Ballena, Culto). Si un tramo obligatorio no se puede en arrastre: alternativa de recorrido, ayuda contextual, o revisar el tramo. Se levanta una **tabla de verificación por estructura** (tarea futura). En el peor caso, morir devuelve el cuerpo completo (a costa de retroceder).
4. **Retroceso largo (R6):** al estar suspendidos los guardados, una muerte tardía devuelve al último punto válido, que puede estar lejos. Es consecuencia buscada, pero conviene medirla en pruebas.
5. **Suministros:** el tratamiento de emergencia de la ventana (§3.2) debe obtenerse **muy temprano**; sin él, la ventana no sirve de nada.
6. **Jefes con daño de área:** exponer sus ataques por categoría de daño para el reparto, sin modificar los archivos de la Ballena.

---

## 8. Punchy Moves y compatibilidad (caja negra)

- Punchy Moves forma parte del modpack; **no es una dependencia interna** de ZeroCheckpoint. El sistema corporal funciona **sin** él (modelo y animaciones vainilla).
- Reglas: no se descompila el JAR; no se copia código; no se analizan sus clases; **no se inventan APIs ni capacidades**. Solo se consideran integraciones mediante **documentación pública, API oficial o autorización expresa del autor** (publicada o verificable por los canales oficiales; un permiso relatado en una conversación no cambia su licencia).
- Lo que se sabe de forma pública: solo cliente; animaciones desde packs de recursos; cámara dinámica propia. Lo que **no** se sabe: cómo compone poses, en qué orden escribe, si ofrece puntos de enganche. Nada de eso se asume.
- Principios independientes de su interior:
  1. La verdad del cuerpo vive en el servidor; Punchy Moves nunca decide ni ve lesiones.
  2. Un único punto de salida visual propio (`BodyVisuals`) que decide qué partes ocultar, qué mano está disponible y qué pose de locomoción usar, aplicando **recortes** (ocultar/plegar, no reproducir animaciones competidoras). No se duplica ni se reemplaza su motor.
  3. Las animaciones que no son de Punchy (marcha irregular, cojera, arrastre, muerte) se implementan como **poses procedurales propias** sobre el modelo vainilla, cúbicas y compatibles con la skin.
  4. Compatibilidad futura solo mediante mecanismos permitidos (§12.2). Mientras tanto, el plan de pruebas manual (§13) detecta conflictos en juego.

---

## 9. Cámara y cinemáticas de muerte

### 9.1 Árbitro único de cámara (obligatorio antes de nuevas cinemáticas)
Hoy escriben la cámara, en el mismo gancho (`Camera#setup`, TAIL): `CameraCinematicMixin` (Escenas de la Ballena > intro Ballena > entrada Jardín > salida Jardín > RbD, por orden de código), `DirectorCameraMixin` (motor) y `GardenVideoCameraMixin` (prototipo de vídeo). Entre mixins distintos gana el último en aplicarse (orden no controlado). Punchy Moves (cámara de hombro) puede ser un cuarto participante.
**Árbitro (`CameraArbiter`):** lista ordenada de reclamantes; solo uno escribe por fotograma; cada cinemática pide y libera la cámara. Prioridad propuesta (de mayor a menor): **cinemática de muerte/RbD** > escenas de jefe (Ballena) > Jardín > motor demo > vídeo > cámara de Punchy/vainilla. Se implementa y prueba **antes** de agregar las cinemáticas de muerte corporales.

### 9.2 Tres sistemas, bien diferenciados
- **Daño localizado:** lesiones y consecuencias, con cambios visuales y funcionales.
- **Pérdida de extremidades:** actualiza modelo, animaciones, movimiento e interacción. **Sin cinemática propia**: no hay escenas de amputación ni una cinemática por cada pérdida.
- **Muerte:** el único momento donde se reproducen las cinemáticas.

### 9.3 Cinemáticas de muerte
Usan el modelo del protagonista, partes corporales de estilo Minecraft (cubos), animaciones de muerte, movimiento de cámara del motor, composición cinematográfica e integración con Return by Death (se insertan en la fase DEATH de `ReviveCinematic`; no se duplica la presentación de RbD). Breves, **omitibles** (mismo gesto del motor: 3 pulsaciones de saltar/agacharse, o Esc), sin bloquear más de lo necesario y multijugador-seguras (solo las ve el cliente del fallecido; los demás ven la caída normal).
Variantes según la causa (§6.6): 
- **Cabeza a 0:** plano especial: la cámara se separa del personaje con un movimiento de grúa del motor y termina en primer plano del cuerpo con la pieza de cabeza ausente; después continúa el flujo habitual de Return by Death.
- **Ambos brazos / ambas piernas:** versión corta con las piezas cúbicas correspondientes.
- **Desangrado:** versión sobria (el personaje cae; la composición, sin efectos explícitos).
- **Resto de causas:** la cinemática de muerte actual de RbD, sin cambios.
Todo resultado respeta la estética de Minecraft: **sin realismo gráfico ni escenas explícitas**.

### 9.4 Piezas visuales cúbicas
Solo se usan dentro de las cinemáticas de muerte, como **decoración de cliente** (no son entidades de servidor, no se guardan y duran lo que dura la escena). No pueden duplicarse con `Rewind` ni quedar en el mundo.

### 9.5 Prioridad temporal y recuperación del estado
Durante la cinemática, la pose del jugador la fija `BodyVisuals`/el motor (ya existen el bloqueo de controles y el ocultado de HUD/mano). Al terminar, el siguiente fotograma reaplica el estado corporal restaurado (qué partes hay, pose de locomoción) y entrega el control a Punchy Moves/vainilla.

---

## 10. Interfaz, medicina y NPC

### 10.1 Interfaz
Sección «Cuerpo» (pestaña o tecla propia, sin chocar con las existentes) con un muñeco cúbico de 8 partes coloreadas por estado (sana, lesionada, crítica, perdida con símbolo), nivel de sangre, desangrado, ventanas críticas activas, tratamientos y bolsa de reserva. En el HUD solo: el resumen de salud (barra vainilla proporcional) y, si hay desangrado, un indicador mínimo. Sin elementos permanentes nuevos. Se oculta durante cinemáticas con los servicios del motor (`DirectorClient.hold`).

### 10.2 Medicina (sin regeneración)
| Tratamiento | Efecto | Notas |
|---|---|---|
| **Tratamiento de emergencia** | Dentro de la ventana crítica: evita la pérdida (parte a 1 de salud) | uso instantáneo; consumible; refracción (§3.2) |
| Vendaje | Cura despacio partes Lesionadas/Críticas; cierra desangrado Leve | rápido de obtener |
| Torniquete | Frena el desangrado Grave/Crítico mientras está puesto (tiempo limitado) | uno por herida |
| Sutura (kit) | **Estabiliza** una pérdida del ciclo: detiene su desangrado | acción lenta e interrumpible |
| Reposición de sangre | Acelera recuperar sangre tras estabilizar | comida/consumible |
Ninguno recupera una extremidad perdida. Nombres provisionales. Estados y tratamientos son **parte del snapshot reversible**.

### 10.3 Liria (NPC futuro)
Interfaz mínima: `BodyService.treat(player, treatment)` con los tratamientos de §10.2 (sutura, estabilización, reposición de sangre). **No** puede restaurar partes perdidas. El diseño del NPC es tarea aparte.

### 10.4 Recetas
No se definen recetas definitivas. Antes hay que revisar el crafteo y los materiales del mod (hoy hay recetas del Colgante del Jardín y del Cristal de Protección; el resto de objetos viene de loot, estructuras o entidades) y la economía del primer arco.

---

## 11. Decisiones pendientes — **totalmente resuelta**

Las seis decisiones abiertas de la versión 2 quedaron cerradas:

| # | Tema | Resolución |
|---|---|---|
| 1 | Cicatrización de retorno / desangrado al volver | **Descartada.** El cuerpo (incluidos heridas y desangrado) vuelve **exactamente** como en el checkpoint; los checkpoints se suspenden con una pérdida, por lo que nunca contienen desangrado Grave/Crítico (§6.5). |
| 2 | Mano principal perdida | **Opción A.** Investigación previa obligatoria (§5.2, §12.1). |
| 3 | Tope de pérdidas | **Sin tope artificial.** Solo restricciones naturales (§3.3). |
| 4 | Ventana crítica antes de perder | **Sí, ≈ 2 s** (§3.2). |
| 5 | Salud por parte y tasas de sangrado | **Aceptados como valores iniciales provisionales** (§0.2). |
| 6 | Pierna perdida incluye al pie | **Sí** (§3.3). |

Decisiones **eliminadas** por contradecir las reglas definitivas: capa persistente de lesiones, invariante I1, bolsa persistente, cicatrización de retorno, cinemática de pérdida de extremidad, «primera vez» de las cinemáticas.

---

## 12. Riesgos técnicos pendientes para la implementación

### 12.1 Investigación obligatoria antes de implementar la opción A (mixin sobre `getMainArm`)
Verificar en los fuentes de 1.21.11 (con las asignaciones usadas por el proyecto) quién lee `Player#getMainArm()` y la opción de «mano principal» del cliente, y qué cambia si se sobrescribe. Puntos a investigar (**hipótesis a confirmar, no hechos**):
- **Inventario/GUI:** posición de la ranura de la mano secundaria en el HUD y el indicador de ataque; ranura de la mano secundaria en el inventario; intercambio con `F`.
- **Uso de objetos:** cuál mano se considera `MAIN_HAND`/`OFF_HAND` en `useItem`, bloqueo con escudo, arco/ballesta, tridente, comida, cubos; resolución de `InteractionHand` en cliente y servidor (que ambos coincidan).
- **Interacción con bloques:** `useItemOn`, colocación, rotura (animación de golpe), interacción con entidades.
- **Modelo del jugador:** qué brazo balancea al atacar (`swingingArm`/animación de ataque) y cuál sostiene el ítem en tercera persona; primera persona (`ItemInHandRenderer`: lado de la mano).
- **Animaciones:** que ningún animador muestre el brazo perdido; qué lee cada animador (opción del cliente vs. el método del jugador).
- **Skins:** modelo fino (`slim`) y grueso; capas de manga; el muñón sobre cada tipo.
- **Otros mods:** los que leen la opción del cliente en lugar del método, o dibujan ítems/brazos por su cuenta (combate, animaciones, vistas en primera persona, mochilas y alas del modpack).
- **Red:** el servidor y los demás clientes deben ver la misma mano activa (la opción de mano viaja del cliente al servidor al conectar; sobrescribirla requiere un estado sincronizado).
- **Alcance mínimo:** si el mixin amplio resulta invasivo, evaluar acotarlo (lógica de servidor + modelo) y documentar la alternativa antes de escribir código.

### 12.2 Compatibilidad con Punchy Moves (pendiente, solo por vías permitidas)
Conseguir documentación pública, API oficial o autorización expresa del autor; confirmar si ofrece una forma documentada de suprimir un brazo, bloquear un estado de locomoción o detectar cinemáticas; medir en juego el orden de escritura de poses (puede ganar él o nosotros) y su cámara de hombro frente al árbitro.

### 12.3 Lista de riesgos de implementación
| # | Riesgo | Mitigación prevista |
|---|---|---|
| R1 | **Reinicio del servidor:** el historial de checkpoints es solo memoria. Un jugador con una extremidad perdida que muere tras reiniciar no tiene checkpoint. Además, `JOIN` guarda un checkpoint al conectarse (bloqueado por la compuerta con extremidad perdida, así que tampoco habrá uno). | **Requiere decisión antes de implementar** (no cerrada en este documento): persistir los checkpoints en disco, o definir qué cuerpo recibe el jugador cuando no hay checkpoint al reaparecer. Sin la decisión, el comportamiento por defecto sería «respawn vainilla sin retorno» con el cuerpo sin definir. |
| R2 | Orden de eventos en el mismo tick (pérdida + muerte): cerrar la compuerta antes de que pueda morir y de que corra cualquier guardado. | Una sola ruta de daño en el servidor; prueba específica. |
| R3 | Conflictos de cámara entre sistemas y con la cámara de Punchy Moves. | Árbitro único (§9.1) antes de las cinemáticas. |
| R4 | Mixins sobre el modelo del jugador: coste por jugador y fotograma; choque con otros animadores. | Lógica mínima (máscara de bits cacheada); pruebas P1–P10. |
| R5 | `getMainArm` (§12.1). | Investigación previa. |
| R6 | Retroceso largo tras una pérdida (hasta el último checkpoint válido, posiblemente lejano). | Medir en pruebas; alertas al jugador al perder la extremidad («No puedes guardar un punto de retorno»). |
| R7 | **Diario de bloques sin tope de tiempo:** con los guardados suspendidos, el segmento actual de `BlockJournal` crece hasta 4.000.000 entradas; al llenarse «no se guardan más cambios» y el retorno no podría revertirlos. | Evaluar el comportamiento al llenarse; posible aviso o límite; decidir en implementación. |
| R8 | Otros servicios que lean/escriban `Rewind.PLAYER_STATE`: el cuerpo es un participante más; sus fallos no deben frenar a los demás (ya garantizado por `PlayerStateRegistry`). | — |
| R9 | `applyPlayer` ajusta la salud vainilla (≥ 1, o la máxima si el checkpoint trae ≤ 0): el resumen debe recalcularse desde las partes después. | `applyDerived` (§4). |
| R10 | Daño de otros mods o `/kill` que salte el reparto. | Estado de reserva: tratarlo como daño al torso. |
| R11 | Mods de salud/animación del modpack que dupliquen sistemas. | `breaks` en `fabric.mod.json`. |
| R12 | Interpretación de «sin persistencia independiente»: se guarda el **estado vivo** del cuerpo en los datos del jugador solo para sobrevivir a guardar/cargar (§4); el retorno lo sobrescribe. Confirmar que es lo que se pretende. | Revisar con el equipo antes de implementar. |

---

## 13. Plan de pruebas de la Etapa 1 (a ejecutar tras la implementación)

**Automático (sin Minecraft, ninguna prueba debe pasar de 6 min):** reparto de daño por origen; tabla de §3.3 (incluida «pierna implica pie»); ventana crítica (vence, tratamiento, refracción, daño extra); restricciones de supervivencia (pares mortales); **compuerta de checkpoints** (cierra con pérdida, ventana, restauración pendiente y desangrado/sangre bajos; abre solo cuando corresponde); **C1** (ningún checkpoint con extremidad perdida); retorno recupera extremidades, heridas y sangrado del checkpoint; verificación de restauración; ida y vuelta del códec; línea de tiempo del sangrado; mover (no copiar) ítems de la mano perdida.

**En juego (manual):** todas las rutas de guardado con una extremidad perdida (autoguardado, `/checkpoint`, unirse al servidor); pérdida → muerte por otra causa → retorno con extremidades; bucle de muertes con una extremidad perdida; completar un par; ambos pies sin tratar; reinicio del servidor; dos jugadores muriendo a la vez; pérdida y muerte en el mismo tick; cinemáticas de muerte con Escenas de la Ballena y Jardín activos (árbitro); omitir cinemática; skins fina/gruesa; zurdos y diestros con la opción A; inventario lleno al perder un brazo; matriz de compatibilidad:

| # | Prueba | Esperado |
|---|---|---|
| P1 | Caminar/correr/saltar sin lesiones, con y sin Punchy Moves | Igual que antes; sin errores en el registro |
| P2 | Brazo perdido: atacar, usar, interactuar | Ninguna animación muestra ese brazo actuando; el ítem de esa mano no aparece |
| P3 | Mano principal perdida (diestro y zurdo) | La mano restante actúa como principal; sin brazo «fantasma» |
| P4 | Un pie o una pierna perdidos | Marcha irregular/cojera visibles; sin carrera |
| P5 | Ambos pies perdidos | Arrastre propio; ninguna animación pone de pie al personaje |
| P6 | Cinemática de muerte | La cámara/poses de la cinemática ganan; después se restaura la animación correcta |
| P7 | Retorno con extremidades recuperadas | Sin manos invisibles ni ítems duplicados; pose correcta desde el primer fotograma |
| P8 | Cámara de hombro de Punchy durante cinemáticas | No se pelea con el motor ni con el árbitro |
| P9 | Skin fina y gruesa, capas de armadura | Parte oculta coherente |
| P10 | Multijugador: ver a otro jugador con pérdidas | Se ve la lesión; sin desincronización |

Nada de esto se ha ejecutado.

---

## Fuentes
- RLCraft Wiki, lista de mods (First Aid, ichttt y TechnikforLife, 1.6.20): https://rlcraft.wiki.gg/wiki/Mod
- First Aid New (port, GPL-3.0): https://modrinth.com/project/first-aid-new y https://www.curseforge.com/minecraft/mc-mods/first-aid-new
- Baidan546's Locational Health (ARR, Fabric 1.21.11): https://modrinth.com/project/FsWDc9mc
- Punchy! Moves (página pública): https://www.curseforge.com/projects/1748527 · licencia ARR del mod.
- Código del proyecto revisado: `ZeroCheckpoint.java`, `CheckpointPolicy.java`, `Rewind.java`, `PlayerStateRegistry.java`, `BlockJournal.java`, `RbdService.java`, `PowerService.java`, `CameraCinematicMixin.java`, `MOTOR_CINEMATICO.md`.
