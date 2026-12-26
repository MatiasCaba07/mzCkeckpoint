# Daño localizado por partes del cuerpo — diseño (Etapa 1)

Estado: **solo diseño**. No hay código, no se compiló y no se probó nada. Versión 2 (26-dic-2026): incorpora las reglas nuevas del encargo
(extremidades permanentes, desangrado, Return by Death que no deshace lesiones) y **reemplaza** cualquier propuesta anterior que permitiera regenerar extremidades.
Rama de documentación: `docs/dano-localizado` (parte de `main`). No toca código ni a la otra instancia que trabaja en la Ballena.

> Nota sobre «la documentación de la Etapa 1 / primer arco»: en el repositorio no existe un conjunto de documentos con ese nombre
> (hay «Etapa 1» de otros temas en `AUDITORIA.md`, `CAMBIOS.md` y `ESTADO_DEL_PROYECTO.md`). Este archivo queda como documento propio de la
> característica; cuando exista el índice del primer arco se lo enlaza desde ahí.

---

## 0. Resumen de decisiones (para revisar primero)

1. **Sistema propio, sin dependencia de First Aid.** Motivos en §2 (licencias GPL-3.0 / ARR, versión, integración con Return by Death).
2. **Dos capas de estado corporal** (§4): una **persistente** que sobrevive a Return by Death, al reinicio del servidor y a la muerte (lesiones permanentes) y una
   **reversible** que sí participa de `Rewind.PLAYER_STATE` (salud por parte, desangrado, tratamientos en curso). Después de cada restauración, una función
   idempotente (`reconcile`) vuelve a imponer la capa persistente.
3. **Una parte de brazo, pierna o pie que llega a 0 de salud se pierde para siempre.** Desaparece el estado «Inutilizada» recuperable de la propuesta anterior (§3.2).
4. **Invariante clave:** la capa persistente **nunca** puede guardar una combinación mortal (ambos brazos o ambas piernas). La pérdida que mata se revierte con el
   retorno; si no, el jugador volvería muerto en bucle (§6.1).
5. **Retorno ≠ regeneración:** al volver, las pérdidas permanentes se conservan y sus heridas viejas vuelven *cerradas* (sin desangrado); el desangrado solo nace de pérdidas nuevas (§6.2).
   **Decisión pendiente tuya** (marcada con ⚑ en §11).
6. **Punchy Moves:** no se estudió su interior (licencia, §1). La compatibilidad se diseña como caja negra, con un punto de integración propio y plan de pruebas manual (§8).
7. **Cámara:** hoy tres sistemas escriben la cámara en el mismo gancho; hace falta un árbitro único antes de agregar cinemáticas corporales (§9).

---

## 1. Hallazgos previos al diseño

### 1.1 Punchy Moves en este proyecto
- **ZeroCheckpoint no integra Punchy Moves.** Buscado en código, `build.gradle`, `fabric.mod.json`, documentos e historial de commits: sin una sola referencia. El mod depende solo de
  Fabric Loader, Fabric API y Minecraft (`suggests`: `respawnrecap`). Punchy Moves convive en tu modpack como mod aparte.
- Según su página pública, Punchy Moves es un mod **solo de cliente** que agrega animaciones de tercera persona y una cámara dinámica; **no trae animaciones propias**: vienen de packs de recursos
  (menciona Fluid & Foolish). Su archivo declara `environment: client` y licencia ARR.
- La licencia de ese JAR (All Rights Reserved) prohíbe expresamente decompilar, estudiar, extraer o analizar su código, y extiende la prohibición a las herramientas de IA; añade que ningún
  usuario puede conceder ese permiso en nombre de los autores. **Por eso no se inspeccionó su contenido**, aunque se haya recibido el archivo, y no se usó nada de su interior en este diseño.
  Se intentó una descompilación al recibirlo y no produjo salida; la copia de trabajo se borró.
- **Sobre el permiso de los autores:** una afirmación relayada en el chat no alcanza según su propia licencia (§7 y §8). Caminos válidos: (a) que los autores lo publiquen por escrito
  (licencia o comunicado oficial) o entreguen documentación/API pública, (b) que alguien con ese permiso estudie el mod y pase *especificaciones* (no código), (c) seguir con el diseño de
  caja negra de este documento.

### 1.2 El proyecto no dibuja el modelo del jugador
Ningún archivo del mod toca el modelo, la skin ni las capas del jugador. Todos los modelos propios son de entidades (Echidna, Ballena, Mabeasts, Culto, Satella).
Es decir: **el cuerpo visual del jugador será terreno nuevo** y es justo donde Punchy Moves, otros mods de skins y nuestras cinemáticas pueden chocar.
Las cinemáticas actuales evitan el problema con «cámara separada» (oculta la mano de primera persona) o con primera persona pura.

### 1.3 Puntos de integración que ya existen (verificados leyendo el código)
| Pieza | Dónde | Qué ofrece |
|---|---|---|
| Estado reversible del jugador | `Rewind.PLAYER_STATE` (`PlayerStateRegistry`) | Cada sistema registra captura/restauración; un fallo en uno no frena al resto. Ya lo usan `powers` y `guiltywhip`. Se restaura **después** de `applyPlayer` (inventario, salud, hambre, efectos). |
| Estado persistente por jugador | Data attachments de Fabric (`PowerService`: `AttachmentRegistry.create(..).persistent(CODEC).copyOnDeath()`) | Se guardan con los datos del jugador (sobreviven a reinicio) y pasan por la muerte. Precedente directo para la capa persistente. |
| Muerte y retorno | `ServerLivingEntityEvents.AFTER_DEATH` → `RbdService.begin` (cinemática) → `AFTER_RESPAWN` → `ZeroCheckpoint.restore` | La muerte es **real** (respawn vanilla) y luego se restaura el checkpoint. Un escudo de daño (`RbdService.shield`) cubre el retorno. |
| Daño | `ServerLivingEntityEvents.ALLOW_DAMAGE` (7 usos en el mod: RbD, Jardín, Cristales, Látigo…) | Punto donde interceptar y distribuir daño. Hay que fijar un orden respecto de los demás. |
| Checkpoints | `ZeroCheckpoint.history` | **En memoria**: no sobreviven a un reinicio del servidor (ver §7.3). |
| Cinemáticas | `CameraCinematicMixin` (Escenas de la Ballena, intro de la Ballena, Jardín entrada/salida), `DirectorCameraMixin` (motor), `GardenVideoCameraMixin` (prototipo de vídeo), `ReviveCinematic` (RbD) | Prioridad implícita por orden de código; sin árbitro único (§9). |
| Motor cinematográfico | `direct/` + `client/direct/` | Tomas, splines, handheld, guardia de cámara, devolución suave, ocultar HUD/mano, bloqueo de controles con salida de seguridad. |

### 1.4 Lo que **no** existe todavía
- **Liria:** no aparece en el código, los datos ni los documentos del repositorio. Se trata como NPC futuro: aquí solo se define la **interfaz** que necesitará (§10.3).
- **Objetos médicos:** no hay vendajes ni recetas relacionadas. Los pocos objetos y recetas del mod son del Jardín, cristales, Culto y Látigo; no se inventan recetas definitivas (§10.4).

---

## 2. Investigación técnica: ¿qué mod de RLCraft y se puede reutilizar?

- RLCraft (1.12.2) incluye **First Aid** de *ichttt* y *TechnikforLife* (versión 1.6.20 en RLCraft 2.9.x) — «amplía el sistema de salud vainilla para respetar las partes del cuerpo» (RLCraft Wiki, lista de mods).
  Daño localizado: cabeza, torso, brazos, piernas y pies, con armadura por zona. Es el original; es de Forge y de versiones antiguas.
- Opciones modernas para Fabric:

| Opción | Versión / loader | Licencia | Veredicto |
|---|---|---|---|
| First Aid original (ichttt) | Forge 1.12.2 … 1.20.x | GPL-3.0 | No corre en Fabric 1.21.11. |
| **First Aid New** (maoruiQa) | Fabric 1.21.1 y 26.x; su changelog menciona líneas «legacy» 1.21.11 de Fabric/NeoForge | GPL-3.0 (declarado, «coherente con el original») | Funciona como referencia de **ideas** (reglas de reparto, API de extensión para tratamientos). Usarlo como dependencia o copiar código forzaría licencia GPL-3.0 sobre código derivado y no cubre nuestras reglas (permanencia, RbD). |
| Baidan546's Locational Health | Fabric **1.21.11**, 8 partes (cabeza, pecho, brazos, piernas, pies) | **ARR** (sin código público) | Solo usable como mod aparte; no se puede ampliar ni leer. Sus reglas (cabeza/pecho vitales, Slowness/Weakness) no coinciden con las nuestras. |
| Otros forks de First Aid (1.19.2, 1.20.1, Vitality Aids…) | otras versiones | GPL / varias | Sin relevancia para 1.21.11. |

- Licencia de ZeroCheckpoint: `All-Rights-Reserved`. Incorporar código GPL-3.0 es incompatible con eso.
- **Decisión recomendada: sistema propio** («Cuerpo»), inspirado en el comportamiento de First Aid pero escrito desde cero. Razones: (1) nuestras reglas centrales (permanencia, retorno que no deshace lesiones, desangrado,
  cinemáticas) no existen en ninguna alternativa; (2) la capa reversible debe colgar de `Rewind.PLAYER_STATE`; (3) licencias; (4) ningún port confirmado y mantenido para 1.21.11 que podamos extender.
- Riesgo de convivencia: si el modpack instala además First Aid New o el mod de Baidan, **dos sistemas de salud** se pisarían. Se declara `breaks` en `fabric.mod.json` para ambos ids (a confirmar sus ids reales).

---

## 3. Modelo corporal

### 3.1 Partes y salud
Ocho partes: cabeza, torso, brazo izquierdo, brazo derecho, pierna izquierda, pierna derecha, pie izquierdo, pie derecho.
- Cabeza y torso: **vitales** (a 0 mueren, sin importar nada más).
- «Brazo derecho = mano principal» se mapea con `player.getMainArm()`: en un jugador zurdo el brazo principal es el izquierdo.
- **Valores iniciales de salud por parte: a calibrar con pruebas.** Propuesta de partida (no copiada de ningún mod): cabeza 8, torso 12, cada brazo 6, cada pierna 8, cada pie 4 (puntos de vida vainilla; suman 56, escala mayor que la vainilla de 20).
  La barra vainilla pasa a ser un **resumen** (proporcional) y no la fuente de verdad.
- Cada parte tiene un **estado visible**: Sana (≥ 75 %), Lesionada (25–75 %), Crítica (< 25 %), **Perdida** (0, solo brazos/piernas/pies; permanente). Cabeza/torso a 0 = muerte, no «perdida».
  (El estado «Inutilizada» de la primera propuesta desaparece: bajo las reglas nuevas, a 0 la extremidad se pierde.)

### 3.2 Reglas de pérdida (definitivas para este diseño)
- Un brazo, pierna o pie que llega a 0 queda **Perdido** de forma permanente.
- **Pie perdido:** pool del pie en 0 **o** pierna del mismo lado perdida (la pierna lleva al pie). Así se evita el caso ambiguo «pierna perdida pero pie sano».
- Tabla de consecuencias:

| Pérdida | Muerte | Desangrado | Movilidad | Manos |
|---|---|---|---|---|
| Un brazo | no | **Grave** (hasta tratar) | normal | solo la mano restante; ítems de la mano perdida no se usan ni se ven |
| Ambos brazos | **sí** (retorno) | — | — | — |
| Una pierna (+ su pie) | no | **Grave** | solo caminar (sin correr/saltar normal), velocidad muy reducida, marcha adaptada | normales |
| Ambas piernas | **sí** (retorno) | — | — | — |
| Un pie (solo el pie) | no | Leve | caminar/correr con movilidad reducida, marcha irregular | normales |
| **Ambos pies** (incluye pie por pierna perdida), sin ser ambas piernas | **no** inmediata | **Crítico** (mucho más grave) | no camina: **se arrastra** (pose y cámara bajas) | normales |
| Cabeza o torso a 0 | sí | — | — | — |

- **Reparto del daño (no aleatorio):** según origen y lugar del impacto: golpe cuerpo a cuerpo y proyectiles → por altura del punto de impacto respecto de la caja del jugador (cabeza/torso/piernas) y lado respecto
  de su orientación (brazos/piernas del lado golpeado); caídas → pies y piernas; explosiones → todas las partes expuestas con atenuación; fuego, ahogo, veneno, magia → torso/cabeza o reparto fijo por tipo (tabla a definir con el equipo
  de Ballena/Culto para sus daños propios). Armadura: yelmo → cabeza, peto → torso y brazos, grebas → piernas, botas → pies (mismo criterio que First Aid, implementación propia).
- **Desborde:** el daño que sobra de una extremidad que cae a 0 pasa al torso con un factor reducido y un tope por golpe, para que un solo golpe no mate por el desborde (valores a calibrar).
- **Pérdida por un solo golpe:** primer golpe que lleva una extremidad a 0 la pierde; no hay «segunda oportunidad». (⚑ opción: ventana de 1–2 s de «Crítica» antes de perder, solo si las pruebas muestran muertes injustas.)

---

## 4. Arquitectura: dos capas

```
                     ┌───────────────────────────────┐
 daño ───────────►   │  BodyService (servidor, único) │ ──► payloads de sincronización
 tratamientos ───►   │   reparto · pérdidas · sangrado │      (dueño + jugadores cercanos)
                     └───────┬───────────────┬───────┘
         capa PERSISTENTE    │               │   capa REVERSIBLE
   BodyPersistent (attachment│               │   BodyTemporal
   persistent+copyOnDeath)   │               │   (Rewind.PLAYER_STATE "body")
   · partes perdidas (bits)  │               │   · salud por parte (partes no perdidas)
   · historial (cuándo/causa)│               │   · desangrado: nivel, reloj, sangre
   · cicatrizadas: sí/no     │               │   · tratamientos en curso, dolor
   · versión de esquema      │               │
                     └───────┴───────┬───────┘
                                     ▼
                        BodyReconcile.apply(player)   ← idempotente, tras CADA restauración
```

### 4.1 Capa persistente — `BodyPersistent`
- **Dónde:** attachment de Fabric `persistent(CODEC).copyOnDeath()` (igual que `PowerService`). Se guarda en los datos del jugador: sobrevive a reinicios y a la muerte; **no** se incluye en `Rewind.PLAYER_STATE`.
- **Contenido:** máscara de las 6 partes que pueden perderse; por pérdida: `gameTime`, causa (tipo de daño), `escarificada` (la herida ya está cerrada); contador de retornos con pérdidas; versión de esquema (con `optionalFieldOf` y valores por defecto para migrar).
- **Invariante I1:** la máscara nunca contiene ambos brazos ni ambas piernas. Al intentar guardar la pérdida que completaría el par, se **mata** al jugador (fin de la cadena) pero **no** se escribe esa pérdida (§6.1).
- **Única API de escritura:** `BodyService.lose(player, part, cause)`. Ninguna otra clase modifica la máscara (facilita auditar y probar).
- **Escritura inmediata:** al perder una parte se fuerza el guardado de los datos del jugador (`PlayerList#save` del jugador) para que un «cierre forzado» no deshaga la lesión (anti-exploit por caída del servidor).

### 4.2 Capa reversible — `BodyTemporal`
- Registrada con `Rewind.PLAYER_STATE.register("body", capture, restore)`. La captura es una copia inmutable (salud por parte, desangrado, tratamientos activos, dolor).
- Al restaurar: se aplican los valores del checkpoint y **luego** `reconcile`. Si el checkpoint no tiene el snapshot (jugador sin cuerpo registrado, checkpoint anterior a la característica) se parte de un cuerpo sano + capa persistente.

### 4.3 `BodyReconcile.apply(player)` — la pieza central
Se ejecuta (idempotente) en: (1) `ZeroCheckpoint.restore`, justo **después** de `Rewind.restorePlayer`; (2) `ServerPlayerEvents.AFTER_RESPAWN` (por si no hay checkpoint); (3) unión al servidor; (4) cambio de dimensión; (5) tras `copyOnDeath`.
Pasos, siempre en este orden:
1. Leer la capa persistente (la verdad sobre qué partes faltan).
2. Forzar en la capa reversible: salud 0 / `Perdida` para esas partes; si el snapshot trae una parte «sana» que persistentemente está perdida, **gana la persistente**.
3. Recalcular el desangrado: pérdidas ya cicatrizadas aportan 0; el desangrado del snapshot solo se conserva si corresponde a una pérdida **no** persistente (ver §6.2).
4. **Inventario y manos** (§5.3): ninguna ranura de una mano perdida puede contener un ítem; mover sin duplicar.
5. Movimiento: reaplicar modificadores (atributos con ids propios) y estado de arrastre.
6. Sincronizar al cliente (una sola vez, un payload).
Es **idempotente**: dos ejecuciones seguidas dan el mismo resultado; es crítico porque pueden coincidir respawn y restauración.

---

## 5. Funcionamiento por parte

### 5.1 Brazos
- Brazo perdido (mano = la que corresponda por `getMainArm()`): su mano **no puede usar objetos** (usar/atacar/colocar). Si se pierde la mano principal queda utilizable la otra: ver §5.2.
- **Modelo:** la parte se oculta/pliega en el modelo del jugador; el ítem de esa mano no se dibuja. Estética cúbica; sin sangre dibujada; el muñón se resuelve con una textura/«manga» lisa (decisión de arte).
- **Pieza separada:** al perder la parte aparece una **pieza cúbica decorativa** cerca del jugador (§9.3). No es un ítem recogible: no hay nada que duplicar.
- Ambos brazos = muerte, y se activa Return by Death (la pérdida letal no se guarda, §6.1).

### 5.2 Mano principal perdida (jugador diestro sin brazo derecho)
Vainilla usa la ranura de la mano principal para casi todo. Opciones:
- **A (recomendada):** una sola «mano activa» = el brazo que queda; se sobrescribe qué brazo es el principal para la lógica y el dibujo mediante un mixin en `Player#getMainArm` (cliente y servidor). Todo el juego (incluido el modelo) se comporta como un jugador zurdo. Riesgo: mods que lean la opción del cliente en vez del método.
- **B:** mantener ranuras y mover lógicamente los objetos a la mano restante en cada tick. Más frágil y propenso a duplicar.
Se pide decisión (⚑ §11); este diseño asume **A** y lo prueba en juego antes de nada.

### 5.3 Inventario y objetos de extremidades perdidas
- **Brazo perdido y mano secundaria (offhand):** la ranura de la mano secundaria queda bloqueada (se refleja en el cliente y no acepta ítems); el ítem que estaba allí pasa a la primera ranura libre del inventario. Si no hay espacio: **bolsa de reserva persistente** (pequeña lista en `BodyPersistent`, devuelta cuando haya espacio al abrir la sección «Cuerpo»). Nada se suelta al mundo.
- **Mano principal perdida:** el ítem de la mano pasa igual a la ranura libre (la selección de hotbar sigue siendo válida mientras el ítem esté en la hotbar).
- **Anti-duplicado con Return by Death:** el snapshot del checkpoint tiene el ítem donde estuviera entonces (p. ej., en la mano que luego se perdió). `reconcile` lo mueve **desde esa ranura** al inventario libre/bolsa (mover, no copiar); nunca se crea un ítem nuevo. Como la bolsa es persistente y **no** se restaura con el retorno, el ítem solo puede estar en un sitio a la vez: o en el inventario restaurado o en la bolsa, y `reconcile` comprueba que no aparezca en ambos (comparación por la pila exacta que se movió: se guarda un marcador de origen).
- Los ítems soltados por el jugador *después* del checkpoint ya son tratados por `Rewind` (entidades-ítem del radio se restauran al estado del checkpoint); el diseño no añade ítems al mundo, así que no hay interacción.

### 5.4 Piernas y pies
- Un pie perdido: velocidad reducida moderada (modificador de atributo con id propio), marcha irregular, se puede correr con penalización fuerte.
- Una pierna perdida (y su pie): solo caminar, sin correr, velocidad muy reducida, sin salto normal (altura muy reducida); animación de marcha adaptada.
- Ambos pies perdidos: **arrastre** (el jugador pasa a pose de nado/gateo forzada; vainilla tiene `Pose.SWIMMING` en tierra al reptar bajo un bloque: se reutiliza como base), velocidad mínima, cámara baja.
- Ambas piernas perdidas: muerte (retorno).
- Escaleras, escalada, nado y vehículos: tabla de interacciones a definir en implementación (¿se puede nadar arrastrándose? ¿subir escalones de 1 bloque? mínimo viable: escalones de medio bloque sí, de 1 no).

### 5.5 Desangrado (nuevo)
Modelo con un **volumen de sangre** oculto (0–100 %) y una **tasa** según la herida; los indicadores son discretos.

| Nivel | Origen | Tasa inicial (a calibrar) | Tiempo hasta la muerte sin tratar | Se detiene con |
|---|---|---|---|---|
| Leve | pie perdido solo; partes Críticas | 0,2 %/s | ~8 min | vendaje, o solo (cede en unos minutos) |
| Grave | brazo o pierna perdidos | 0,5 %/s | ~3,5 min | torniquete (frena) + sutura/Liria (detiene) |
| **Crítico** | ambos pies perdidos | 1,3 %/s | **~80 s** | torniquete doble + sutura **urgente** |

- Efectos escalonados por sangre restante: <70 % viñeta pálida y pulso discreto; <40 % visión y sonido amortiguados, fatiga; <20 % lentitud severa y fallos de control (temblor de la cámara mínimo); 0 % = muerte (retorno).
- Cuando se estabiliza: no se recupera la extremidad; la sangre se repone de forma **pasiva** (lenta) y más rápido comiendo (a definir).
- **Indicadores visuales:** íconos y color en la sección «Cuerpo», una gota estilizada junto a la barra al sangrar (se oculta bajo las cinemáticas), el pulso en la viñeta; **nada realista ni explícito**; partículas cúbicas pequeñas y neutras (polvo/«gotas» de pixel rojo apagado a baja frecuencia) o ninguna si el jugador las desactiva.
- Tick de sangrado: **1 vez por segundo** en el servidor (no por tick); sincronización por cambios de nivel o cada 5 s.

---

## 6. Return by Death y lesiones permanentes

### 6.1 Reglas
- RbD restaura **el mundo y el estado reversible**; **no** toca la capa persistente.
- **I1 (invariante):** la capa persistente nunca contiene un conjunto mortal. La pérdida que completa ambos brazos o ambas piernas **mata y no se persiste**: al volver, el jugador queda con las pérdidas *anteriores* (p. ej., un brazo) y no con las dos.
  Sin I1 el jugador volvería con ambos brazos ausentes → muerte inmediata → retorno → bucle sin salida. I1 convierte la «segunda pérdida» en una muerte con coste (es *la* consecuencia), sin bloquear la campaña.
- Retorno a un checkpoint **anterior** a una lesión permanente: `reconcile` reaplica la pérdida (paso 1–2 de §4.3). Ejemplo del encargo: ambos brazos → pierde el izquierdo → muere por otra causa → vuelve al checkpoint con ambos brazos → **sigue sin brazo izquierdo**.
- Muerte por desangrado: es una muerte normal → RbD. Las pérdidas siguen.

### 6.2 Qué pasa con el desangrado al volver (⚑ decisión tuya)
Propuesta: **al volver, las heridas de pérdidas ya registradas están cerradas** (`escarificada = true`), sin desangrado, y el jugador recibe el breve escudo habitual de RbD. El desangrado solo se origina en pérdidas *nuevas*.
Sin esto: si el jugador perdió ambos pies sin tratar y murió desangrado, volvería sangrando → morir de nuevo → bucle (bloqueo). **No regenera nada**: solo evita el bucle. Alternativa más dura (no recomendada): conservar el desangrado y dar al retorno un margen fijo de 90 s para tratarse.

### 6.3 Reinicio del servidor, guardado y carga
- La capa persistente vive en los datos del jugador: carga con el jugador; versión de esquema para migrar.
- La capa reversible está **solo en memoria** (como los checkpoints actuales). Tras reiniciar no hay checkpoints → no hay retornos; el cuerpo permanente sí se mantiene. Si más adelante los checkpoints se persisten en disco, `BodyTemporal` debe serializarse con ellos (codec propio, mismo esquema).
- Cierre forzado/caída: la pérdida se guarda de inmediato (§4.1); el sangrado se recupera con el reloj reanudado al cargar (nivel guardado en la capa reversible del jugador o, si falta, nivel por pérdidas no cicatrizadas).

### 6.4 Multijugador y muertes simultáneas
- Todo por jugador; el servidor es la autoridad. El cliente solo recibe estado (payload al dueño con el cuerpo completo, a los jugadores cercanos solo lo visual: partes perdidas y pose de arrastre).
- Dos jugadores que mueren a la vez: cada uno tiene su attachment, su snapshot y su `reconcile`; no hay estado compartido. Orden de eventos por jugador: `AFTER_DEATH` → `AFTER_RESPAWN` → `restore` → `reconcile`.
- Muerte durante una restauración en curso: `ZeroCheckpoint` ya maneja ese caso con trabajos pendientes; `reconcile` no depende del estado del trabajo (solo de los datos del jugador).
- Ayudar a otro jugador (tratar heridas ajenas): se deja como extensión; el tratamiento se aplica sobre `BodyService` indicando el objetivo (soportado por la API desde el principio).

---

## 7. Evaluaciones pedidas

### 7.1 Persistencia entre ciclos
Cada ciclo de muerte/retorno conserva las pérdidas. Con I1 y con la regla de cicatrización, el estado corporal del jugador **solo puede empeorar por pérdidas nuevas**, y el peor estado persistible es «un brazo, una pierna (y su pie), más el otro pie» = arrastre permanente con una mano.

### 7.2 Posibles bloqueos permanentes de la progresión
Riesgos y mitigaciones (hay que **auditar** cada paso obligatorio de la campaña contra el peor estado persistible):
1. **Bucle de muerte inmediata:** evitado por I1 y por la cicatrización de retorno (§6).
2. **Acciones que exigen dos manos:** como nunca se persisten ambos brazos, siempre queda una. Auditar interacciones que hoy piden ambas manos o la mano secundaria (p. ej., Cuña de Resonancia, ceremonia del té, Colgante del Jardín, ítems de uso con la mano secundaria).
3. **Movimiento:** con arrastre no se puede saltar ni correr: auditar saltos obligatorios, parkour de estructuras (templos, Árbol de Flugel, Santuario, salas de Pléyades), huidas contra jefes con embestidas (Ballena, Culto). Si algún tramo es obligatorio y no se puede en arrastre: (a) rampa/escalón alternativo, (b) ayuda contextual (p. ej. puntos de apoyo), (c) revisar el diseño del tramo. Se levanta una **tabla de verificación por estructura** (futuro).
4. **Jefes con ataques de área:** el daño por partes puede matar rápido a un jugador sin piernas; la Ballena y el Culto deberían exponer sus ataques por categoría de daño para el reparto (coordinar con la instancia de la Ballena **sin** tocar sus archivos: solo leer su tipo de daño).
5. **Acumulación de consecuencias:** ⚑ pedirte decisión: ¿tope de pérdidas persistentes (p. ej. 3 partes de las 6) más allá del cual el daño a esas partes pasa al torso? Sin tope, se llega al peor estado descrito arriba (jugable con las mitigaciones).
6. **Sin tratamiento disponible:** el primer tratamiento (vendaje y torniquete) debe ser **barato y obtenible muy temprano**, para que ningún bucle lleve a un punto sin suministros (el inventario restaurado ya cubre parte de eso).

### 7.3 Punto de partida ya conocido
`ZeroCheckpoint.history` es un `HashMap` en memoria (los checkpoints no sobreviven a reiniciar el servidor). Esto condiciona §6.3 y debe tenerse presente en el plan de pruebas de reinicio.

---

## 8. Compatibilidad con Punchy Moves (diseño de caja negra)

Lo que **se sabe** (información pública): es solo de cliente; su motor de animación y su cámara de tercera persona se ejecutan en el cliente; las animaciones llegan por packs de recursos. Lo que **no se sabe** (no se inspeccionó): cómo compone poses, en qué orden escribe, ni qué API de extensión ofrece (si la hay).

Principios de diseño que no dependen de su interior:
1. **La verdad del cuerpo vive en el servidor** (§4) y se sincroniza al cliente; Punchy Moves nunca ve ni decide lesiones.
2. **Un único punto de salida visual** (`BodyVisuals` en el cliente) que, para cada jugador, decide: qué partes ocultar, qué mano está disponible, qué pose de locomoción usar. La implementación inicial usa **mixins propios** y se ejecuta **al final** de la composición de pose, para ganar sobre otros animadores.
3. **No duplicar ni reemplazar** su sistema: no se registran animaciones paralelas ni se desactiva su motor. Cuando un jugador tiene lesiones, se **recorta** lo que se muestra (ocultar/plegar brazo, ocultar ítem) en lugar de reproducir animaciones nuevas competidoras.
4. **Si Punchy Moves vuelve a escribir la pose después de nosotros** (posible por orden de mixins) hay que reordenar por prioridad de mixin o pedir a los autores un punto de enganche documentado. Esto se detecta en pruebas, no se asume.
5. Animaciones nuevas necesarias que **no** pertenecen a Punchy: marcha irregular, cojera, arrastre. Se implementan como poses procedurales propias aplicadas sobre el modelo vainilla (cúbicas, compatibles con la skin); si Punchy aporta animaciones equivalentes mediante un pack de recursos documentado, se puede evaluar usarlas como opción.
6. **Compat opcional:** sin Punchy Moves el sistema funciona igual (modelo vainilla). Con él instalado se ejecuta el plan de pruebas.

### 8.1 Qué se necesita de los autores (peticiones concretas, por escrito)
- Autorización escrita pública (o licencia actualizada) para estudiar/compilar y para usar sus animaciones con ZeroCheckpoint; **o** documentación de su API/puntos de enganche (para que un jugador/arte pueda suprimir brazos, bloquear estados de locomoción y detectar cinemáticas).
- Confirmar que un mod externo puede forzar «no animar este brazo / usar esta locomoción».

### 8.2 Plan de pruebas de compatibilidad (en juego, manual)
| # | Prueba | Esperado |
|---|---|---|
| P1 | Caminar/correr/saltar sin lesiones, con y sin Punchy | Igual que antes; sin errores en el registro. |
| P2 | Brazo izquierdo perdido: atacar, usar, interactuar | Ninguna animación muestra ese brazo actuando; el ítem de esa mano no aparece. |
| P3 | Brazo principal perdido (diestro y zurdo) | La mano restante actúa como principal; sin brazo «fantasma». |
| P4 | Un pie / una pierna perdidos | Marcha irregular/cojera visibles; sin patadas de carrera de Punchy. |
| P5 | Ambos pies perdidos | Arrastre propio; Punchy no vuelve a poner al personaje de pie. |
| P6 | Cinemática de pérdida y de muerte | La cámara/poses de la cinemática ganan; al terminar se restaura la animación correcta de Punchy. |
| P7 | Respawn + retorno con pérdidas previas | No aparecen manos invisibles ni ítems; pose correcta desde el primer fotograma. |
| P8 | Cámara de hombro de Punchy durante cinemáticas | No se pelea con el motor (ver §9). |
| P9 | Skin delgada (slim) y gruesa, capas de armadura | Parte perdida oculta, capas de armadura/manga coherentes. |
| P10 | Multijugador: ver a otro jugador con pérdidas | Se ve la lesión; sin desincronización. |

---

## 9. Cinemáticas y cámara

### 9.1 Estado actual y conflicto
Tres sistemas distintos escriben la cámara en el mismo gancho (`Camera#setup`, TAIL): `CameraCinematicMixin` (Escenas de la Ballena > intro Ballena > entrada Jardín > salida Jardín > RbD), `DirectorCameraMixin` (motor) y `GardenVideoCameraMixin` (prototipo de vídeo).
La prioridad **actual** de `CameraCinematicMixin` es el orden del código; entre mixins distintos gana el último que se aplica (orden no controlado). Además, si Punchy Moves usa una cámara de hombro, es un cuarto participante.
**Propuesta (documental):** un **árbitro único de cámara** (`CameraArbiter`) con una lista ordenada de reclamantes; solo uno escribe por fotograma. Antes de agregar cinemáticas corporales hay que implementarlo y probarlo.

Prioridad propuesta (de mayor a menor): muerte/RbD > cinemática corporal letal > escenas de jefe (Ballena) > Jardín > cinemática corporal de pérdida > motor demo > vídeo > cámara de Punchy/vainilla.
Una cinemática de pérdida **no interrumpe** una escena de jefe ni del Jardín: se **encola** y se reproduce al terminar (o se omite si la ventana ya pasó), registrando el estado igual.

### 9.2 Diseño de las cinemáticas
Breves (2–3 s), **omitibles** (mismo gesto del motor: 3 pulsaciones de saltar/agacharse o Esc), sin bloquear el juego más de lo necesario, multijugador-seguras (solo el cliente del afectado las ve).
- **Pérdida de brazo:** el motor orbita brevemente al jugador, la pieza cúbica del brazo queda en el suelo, el resorte de la cámara vuelve al jugador; control devuelto de inmediato si sobrevive.
- **Pérdida de pierna/pie:** primer plano de la nueva condición (cámara baja), luego devolución suave.
- **Muerte por cabeza:** la cámara se separa en un movimiento largo (plano de grúa del motor), termina en primer plano del cuerpo con la pieza de cabeza ausente, y continúa el flujo habitual de RbD.
- **Ambos brazos / ambas piernas (muerte):** versión corta de la muerte con la última pieza.
- **Primera vez:** se reproduce solo la primera vez que esa parte se pierde en la progresión (la historia está en la capa persistente), no tras cada retorno que reaplique la misma pérdida.
- Estética: cubos de Minecraft, sin sangre dibujada ni detalle explícito.

### 9.3 Piezas visuales separadas
Decoración **solo de cliente** (no es entidad de servidor, no se guarda, vida limitada ~60 s, visible a jugadores cercanos por un payload). Así **no puede duplicarse** con `Rewind` (que restaura entidades del servidor) ni con ninguna carga de mundo.

### 9.4 Prioridad temporal sobre animaciones normales y recuperación
Durante la cinemática, la pose del jugador la fija `BodyVisuals`/el motor (bloqueo de controles y ocultar HUD/mano ya existen). Al terminar, `BodyVisuals` **reaplica el estado completo** (qué partes faltan, pose de locomoción) en el siguiente fotograma, y entrega el control a Punchy Moves/vainilla.

---

## 10. Interfaz, medicina y NPC

### 10.1 Interfaz
- Sección «Cuerpo» (pestaña/tecla propia, sin chocar con teclas existentes) con un muñeco cúbico de 8 partes coloreadas por estado: sana, lesionada, crítica, **perdida** (con símbolo), más el nivel de sangre, desangrado y tratamientos activos.
- En el HUD solo aparecen: el resumen de salud (barra vainilla proporcional) y, si hay desangrado, un indicador mínimo; sin elementos permanentes nuevos.
- Se oculta bajo cinemáticas con los servicios del motor (`DirectorClient.hold`).

### 10.2 Medicina (sin regeneración)
| Tratamiento | Efecto | Notas |
|---|---|---|
| Vendaje | Cura despacio partes Lesionadas/Críticas; cierra desangrado Leve | rápido de obtener |
| Torniquete | Frena el desangrado Grave/Crítico mientras está puesto (tiempo limitado) | uno por herida |
| Sutura (kit) | **Estabiliza** una pérdida: detiene el desangrado de esa herida para siempre (`escarificada`) | acción lenta, interrumpible |
| Reposición de sangre | Acelera recuperar sangre tras estabilizar | comida/consumible |
No se agrega **ninguna** forma de recuperar una extremidad (ni pociones, NPC, magia o recetas), como se decidió. Los nombres son provisionales.

### 10.3 Liria (NPC, futuro)
Interfaz mínima prevista: `BodyService.treat(player, treatment)` con los mismos tratamientos de §10.2 (sutura, estabilización, reposición de sangre); **no** puede restaurar partes perdidas.
El diseño del NPC (ubicación, diálogo, coste) es tarea aparte: hoy no existe en el repositorio.

### 10.4 Recetas
No se definen recetas definitivas. Antes hay que revisar el sistema de crafteo y los materiales del mod (hoy solo hay recetas del Colgante del Jardín y del Cristal de Protección; el resto de objetos viene de loot, estructuras o entidades) y decidir con la economía del primer arco.

---

## 11. Decisiones pendientes (⚑) para revisar contigo

1. ⚑ **Cicatrización de retorno** (§6.2): al volver, ¿las heridas de pérdidas previas vuelven cerradas (recomendado) o conservan el desangrado con un margen?
2. ⚑ **Mano principal perdida** (§5.2): opción A (jugar con la restante como principal) o B.
3. ⚑ **Tope de pérdidas persistentes** (§7.2): ¿sin tope o máximo 3 de 6?
4. ⚑ **Ventana de «Crítica»** antes de perder una parte (§3.2): ¿sí/no?
5. ⚑ Valores de salud por parte y tasas de sangrado (§3.1, §5.5): partir de la propuesta y calibrar en pruebas.
6. ⚑ ¿Se acepta que la pierna perdida incluya al pie del mismo lado (§3.2)?

---

## 12. Riesgos de rendimiento y sincronización
- Sangrado a 1 Hz y sincronización solo por cambios: coste despreciable.
- `ALLOW_DAMAGE` en cada golpe: el reparto es aritmética simple (sin consultas pesadas); orden respecto de los otros 6 usos del evento a fijar (RbD primero).
- Mixins en `PlayerModel`/renderer: ejecutan por jugador visible y por fotograma; mantener lógica mínima (lectura de una máscara de bits cacheada por jugador).
- Desincronización: dueño recibe el cuerpo completo; terceros solo máscara de partes + pose; reenvío al entrar en rango y en cada `reconcile`.
- Condiciones de carrera: `AFTER_RESPAWN`, restauración por trabajos, sincronización y `reconcile` pueden solaparse: por eso `reconcile` es idempotente y lo último en ejecutarse tras cada restauración.
- Compatibilidad: otros mods de salud/animación; mixins que sobrescriben `getMainArm` (§5.2).
- Pruebas automáticas: lógica pura sin Minecraft (reparto, invariantes, reconcile, codec, línea de tiempo de sangrado) en `tools/com/mzcheckpoint/body/BodySim.java`, ninguna de más de 6 minutos; lo visual y lo de red solo en juego.

---

## 13. Plan de pruebas de la Etapa 1 (resumen)
**Automático (sin Minecraft, futuro):** reparto de daño por origen; tabla de §3.2 (incluida «pierna implica pie»); invariante I1 (nunca guardar un conjunto mortal); `reconcile` idempotente y con prioridad persistente; ida y vuelta del codec; migración de esquema; sangrado (tiempos de §5.5); anti-duplicado de ítems.
**En juego:** ciclo completo de pérdida → muerte por otra causa → retorno (conserva pérdida); reinicio del servidor; dos jugadores muriendo a la vez; cinemáticas con Escenas de la Ballena y Jardín activos (cola, árbitro); omitir cinemática; matriz P1–P10 de Punchy Moves (§8.2); skins slim/gruesa; retorno con inventario lleno; zurdos.
Nada de esto se ha ejecutado.

---

## Fuentes
- RLCraft Wiki, lista de mods (First Aid, ichttt y TechnikforLife, 1.6.20): https://rlcraft.wiki.gg/wiki/Mod
- First Aid New (port, GPL-3.0): https://modrinth.com/project/first-aid-new y https://www.curseforge.com/minecraft/mc-mods/first-aid-new
- Baidan546's Locational Health (ARR, Fabric 1.21.11): https://modrinth.com/project/FsWDc9mc
- Punchy! Moves (página pública): https://www.curseforge.com/projects/1748527 · licencia ARR del mod en su propio archivo.
- Código del proyecto citado: `Rewind.java`, `PlayerStateRegistry.java`, `ZeroCheckpoint.java`, `RbdService.java`, `PowerService.java`, `CameraCinematicMixin.java`, `MOTOR_CINEMATICO.md`.
