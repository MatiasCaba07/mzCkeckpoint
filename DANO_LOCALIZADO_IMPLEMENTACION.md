> **OBSOLETO en lo relativo a vida por parte, sangre, ventana crítica y tratamientos: ver `CUERPO_FIRSTAID.md`.** Lo demás (Return by Death, bolsa, registro de suspensión) sigue vigente.

# Daño localizado — implementación (rama `feature/dano-localizado-implementacion`)

Diseño de referencia: `DANO_LOCALIZADO_ETAPA1.md` rev. 3.9. Este documento describe **lo que realmente existe en el código**, qué se comprobó y qué no.

## 1. Resumen honesto del estado

| Nivel | Qué es | Cómo se comprobó |
|---|---|---|
| **Verificado ejecutando** | Núcleo puro `com.mzcheckpoint.body` (partes, balance, estado, localización de daño, movimiento, puerta, bolsa, política de equipo A11, registro en disco, clasificación COMPLETA/DEGRADADA/FALLIDA, jugadores simulados) y API aditiva de `PlayerStateRegistry` | `python3 tools/run_pure_tests.py` (ver §6) |
| **Escrito, NO compilado, NO ejecutado** | Conexión con Minecraft: `body/mc/BodyService`, `body/mc/McItemCodec`, ganchos en `ZeroCheckpoint`, entrada en `fabric.mod.json`, claves de idioma | Solo lectura de código + `javac` sin dependencias (sin errores de sintaxis; los símbolos de Minecraft/Fabric no se pudieron resolver). La compilación real es el CI. |
| **NO hecho** | Ver §5 | — |

Nada de lo del segundo nivel se da por funcionando. No hubo ninguna prueba dentro del juego.

## 2. Qué hace el sistema (según el código)

- **Ocho partes** con salud independiente (cabeza 8, torso 12, brazos 6/6, piernas 8/8, pies 4/4) en `BodyBalance`; todos los valores provisionales se leen de `config/mzcheckpoint-cuerpo.properties` (se crea con los valores por defecto; copia de referencia en `data/mzcheckpoint/body/balance.properties`) y **se validan contra límites**: un valor fuera de rango, ilegible o incoherente se ignora, se usa el valor por defecto y se registra el problema.
- **Daño localizado determinista** (`DamageLocalizer`): cuerpo a cuerpo y proyectil por altura y lado del impacto (rayo contra la caja del jugador); caída → pies/piernas; explosión → partes expuestas; fuego, ahogamiento, veneno y magia → tabla fija. Cabeza y torso a 0 = muerte. Un miembro a 0 abre la **ventana crítica de 40 ticks**; si termina sin tratamiento se confirma la pérdida. Tratamiento de emergencia: queda a 1 de salud con 10 s refractarios. El exceso se desvía al torso con factor y tope.
- **Pérdidas**: brazo perdido no se usa (bloqueo de uso/ataque por evento de Fabric); ambos brazos = muerte; pierna perdida implica pie perdido, sin correr, movilidad y salto reducidos; ambas piernas = muerte; ambos pies sin ambas piernas = gatear (velocidad y salto; la **pose** de gateo no está hecha). Sin regeneración automática. Una pérdida suelta no dispara cinemática de muerte.
- **Sangrado**: Leve 0,2 %/s, Grave 0,5 %/s, Crítico 1,3 %/s (provisional); vendaje, torniquete (máx. 2), sutura, reposición de sangre; sangre 0 = muerte (una sola vez). Tratamientos hoy solo por `/cuerpo admin tratar …` (los objetos de tratamiento no están diseñados).
- **Return by Death**: `"body"` y `"bolsa"` son participantes de `Rewind.PLAYER_STATE`; no se guarda con miembro perdido, ventana crítica, registro de suspensión, sangre < 60 % ni sangrado Grave/Crítico (`BodyGate`, aplicado al principio de `ZeroCheckpoint.save()` y en `/checkpoint` con mensaje); el último punto válido no se sobrescribe. Registro de suspensión en disco (`<mundo>/mzcheckpoint/suspendidos/<uuid>/registro.txt`, escritura atómica, CRC, esquema versionado), **escrito al abrirse la ventana, antes de confirmar la pérdida**; si no se puede escribir, la pérdida se evita con tratamiento de emergencia automático. `SUSPENDIDO → RESTAURANDO` al morir; solo la verificación del servidor con `COMPLETA`/`DEGRADADA` lo borra; `FALLIDA` nunca; ilegible = se conserva sin tocar y el guardado sigue cerrado; rehidratación al unirse y reanudación si estaba en `RESTAURANDO`.
- **Bolsa** (`Bag`): códec versionado, una entrada por vía (mano secundaria por brazo perdido, grebas, botas → máximo 3, derivado de las vías de entrada; ninguna vía nueva sin aprobación). Un objeto sale de su casilla solo después de que la bolsa lo aceptó; si no entra, **queda donde estaba**. Entrega parcial: lo que no se acepta sigue en la bolsa y se registra. Texto ilegible/versión desconocida: se conserva idéntico y no se toca. La bolsa se copia al morir (`copyOnDeath`) para que nunca se pierda por sí sola.
- **A11 (política conservadora, decidida)**: grebas se mueven a la bolsa si falta una pierna; botas si falta un pie o una pierna; el peto no depende de los brazos. Se guardan intactas, no se equipan mientras falte la parte, y vuelven al inventario cuando el cuerpo se recupera (solo si hay un espacio libre). Sin mixin (comprobación por tick).
- **Jugadores simulados (D1)**: `instanceof FakePlayer` + lista de coincidencia **exacta** en `config/mzcheckpoint-simulados.txt` (`uuid:<UUID>` / `name:<nombre>`; sin comodines, tope 32). Salvaguardas: una lista que dejaría fuera a **todos** los jugadores reales se ignora; se registra a cada excluido; un jugador real excluido por la lista recibe un aviso. Sin heurísticas. Se usa en el conteo de `refreshMode`, en `save()` y en `AFTER_DEATH`. Nota: los bots de Carpet **no** son `FakePlayer` de Fabric: requieren la lista.
- **Indicador de estado**: barra de acción cada 2 s con partes dañadas, sangre y nivel de sangrado, y `/cuerpo`. Funciona con clientes sin el mod (textos con `translatableWithFallback`).

## 3. Decisiones técnicas tomadas (sin cambiar reglas de Return by Death)

1. **Registro persistido con alcance `PERSONAL`.** El registro guarda posición + cuerpo del punto válido; **no** serializa el `Checkpoint` completo (inventario, efectos, diario de bloques). Tras un reinicio, la muerte con un registro hace un retorno **personal** (posición + cuerpo; el inventario, la XP y la bolsa actuales **no se tocan**; así no hay pérdida ni duplicación). Dentro de la misma sesión, el retorno sigue siendo el completo de siempre. Esto es el alcance `PERSONAL` ya definido en §6.10, pero **R1 («mismo checkpoint tras reiniciar») queda cumplido solo en parte**: tras reiniciar no se rebobinan inventario ni bloques.
2. **Clasificación**: `Rewind.restoreTimeAndWeather` y el diario de bloques no informan fallos, así que hoy una degradación de esas capas **no es detectable**: se toman como restauradas si la restauración no falló. En la práctica el resultado observable es COMPLETA o FALLIDA. Para detectar DEGRADADA hay que hacer que esas capas informen (cambio aditivo pendiente, mismo patrón que `PlayerStateRegistry.restoreReporting`).
3. **Verificación**: «cuerpo == snapshot» se verifica como «el participante `body` restauró sin error en esta ronda» + sin miembros perdidos ni ventana + jugador vivo (no se conoce cuál checkpoint eligió `CheckpointPolicy` en un bucle de muertes).
4. **Salud vainilla y corporal**: el cuerpo recibe el daño desde `ServerLivingEntityEvents.AFTER_DAMAGE` con `damageTaken` (lo que vainilla realmente restó, tras armadura y efectos; no se llama si el daño fue cancelado). Además la salud vainilla nunca supera la fracción sana del cuerpo (tope que solo baja; al curar el cuerpo sube el tope y la regeneración vainilla rellena).
5. **Brazo principal**: se lee con `LivingEntity#getMainArm()` (ya usado y compilado en `WhipWorld`), así que los zurdos tienen la mano principal en el brazo izquierdo para el bloqueo de manos y la bolsa. No se usa `setMainArm`.
6. El cliente recibe `RestoreDonePayload(boolean)` sin cambios: la verificación del servidor puede devolver `false` aunque el teletransporte se hiciera, y se envía un mensaje de chat con DEGRADADA/FALLIDA. **No** se amplió el protocolo.

## 4. D5 (pérdida/duplicación de objetos sin diario válido)

Sigue **abierta**. El retorno personal tras reinicio no revierte inventario, así que no pierde ni duplica objetos; el retorno completo en sesión es el de siempre. No se cambió ninguna regla.

## 5. Lo que NO está hecho (y por qué)

- **Representación visual del cuerpo**: hecho: pose de gateo real (mixin `PlayerPoseMixin` con `require = 0` + respaldo por tick), cojera (velocidad que oscila con un ritmo de 24 ticks cuando falta un pie o pierna), partículas cúbicas rojas en la parte que sangra (visibles a todos, incluso sin el mod), barra de acción. Modelo del jugador (escrito, sin compilar ni probar): el servidor envía a cada cliente con el mod las partes perdidas (`BodySyncPayload`, al cambiar y al empezar a rastrear al jugador); el cliente las guarda (`BodyVisualClient`) y los mixins `BodyRenderStateMixin`/`BodyExtractMixin`/`BodyModelMixin` ocultan el brazo o la pierna perdidos (con manga, pantalón y armadura, que son `HumanoidModel` con el mismo estado), acortan la pierna si falta el pie y reducen su vaivén; `BodyFirstPersonMixin` quita el brazo en primera persona si falta el brazo principal y la mano secundaria está vacía. Solo se restaura lo que el propio mixin cambió, así que los jugadores sanos y otros mods no se ven afectados. Pendiente/limitaciones: el objeto en la mano principal perdida sigue dibujándose flotando; las mangas se ocultan solo si son hijas del brazo en 1.21.11; no hay cámara propia (no hace falta; `CameraGuard` y los mixins de cinemáticas no se tocan). `CameraArbiter` y `FloatingSweep` **no existen** en el repositorio; la cámara no se modifica (el gateo cambia la altura de ojos por vainilla).
- **Objetos de tratamiento**: ahora existen (`BodyItems`: vendaje, torniquete, kit de sutura, kit de emergencia, bolsa de sangre) con textura, modelo, receta y texto; clic derecho sobre uno mismo. Recetas y valores provisionales.
- **Serialización completa del `Checkpoint`** (ver §3.1) y del diario de bloques en disco.
- **Capa 5** (entidades/ítems): fuera de la implementación inicial, como se aprobó.
- **Cliente incompatible / ampliación de `RestoreDonePayload`**, atenuación de explosiones por línea de visión, desvío al torso por armadura.
- **Prueba en el juego** de cualquier cosa, multijugador, cliente incompatible, reinicio real del servidor, `FakePlayer` real.
- Archivo de idioma de español latino separado (hoy `es_es` con redacción neutra).

## 6. Pruebas

Comando: `python3 tools/run_pure_tests.py [filtro]`. Resultados de esta rama en `PRUEBAS_DANO_LOCALIZADO.md`.

| Prueba exigida | Estado |
|---|---|
| Salud independiente de las 8 partes; daño y pérdida funcional; sangrado; restricciones de movimiento | **Ejecutada** (`BodyCoreSim`), solo lógica pura |
| Bolsa y entregas parciales; sin duplicación/borrado | **Ejecutada** (`BagSim`, `LifecycleSim`) |
| Guardado/carga | **Ejecutada** el códec y el registro en disco; no la persistencia real de attachments |
| Reinicio del servidor, restauración interrumpida, suspensión de guardado, lesión posterior al checkpoint | **Simulada** con las clases puras (`LifecycleSim`, `RestoreSim`); **no** con un servidor real |
| Muerte y RbD, jugadores simulados, multijugador | Lógica pura ejecutada (`RestoreSim`, `LifecycleSim`); **la conexión con Minecraft no se probó** |
| Cliente incompatible | **No se pudo** (no se amplió el protocolo) |
| Pruebas dentro del juego | **No se pudieron** ejecutar |

## 7. Cómo compilar y probar

1. Lógica pura (sin Minecraft): `python3 tools/run_pure_tests.py` (los fallos heredados `LifausPlainsSim`, `FinaleSim`, `SceneSim` son anteriores a esta rama).
2. Compilar: GitHub Actions (`build`) o `./gradlew build` en una máquina con acceso a `maven.fabricmc.net`. **Si falla, los errores esperables están en `body/mc/BodyService.java`, `body/mc/McItemCodec.java` y en los ganchos de `ZeroCheckpoint.java`** (APIs no verificadas: `ServerPlayer.kill(ServerLevel)`, `AttributeInstance.addOrReplacePermanentModifier`, `UseItemCallback` con `InteractionResult`, `TagParser.parseCompoundFully`, `RegistryOps.create`, `Inventory.getFreeSlot`, `ResourceKey.identifier`, `FakePlayer`).
3. Verificar mixins pendientes: `./gradlew genSources`, abrir `LivingEntity`/`Player` y confirmar `getMainArm`/`setMainArm` y el método de soltar al morir; recién entonces escribir los mixins.
4. En el juego: `/cuerpo`, `/cuerpo admin dano leg_l 8`, `/cuerpo admin tratar emergencia leg_l`, `/checkpoint` (debe rechazar con una pierna perdida), `config/mzcheckpoint-cuerpo.properties`, `config/mzcheckpoint-simulados.txt`.

## 8. Pérdida de miembros y cinemáticas de muerte (pasada 4) — sin compilar, sin probar en Minecraft

Nada de esto se compiló ni se ejecutó. Todo lo visual es una **implementación escrita a ciegas**: no se afirma que se vea o funcione en el juego.

### Motor reutilizado (no hay motor nuevo)
`direct/` (`Sequence`, `Shot`) + `client/direct/DirectorClient`, el mismo que usan la Ballena y Petelgeuse (commit `c044f0c`, `PetelClient`: planos relativos al sujeto adelante/derecha/arriba, `.cut()/.morph()/.flash()/.bars()`). `DirectorClient` ganó `play(mc, seq, surviveDeath, hurtGraceS)` y `playing()`: permite seguir una escena con el jugador muriendo (muerte) o tolerar daño el primer segundo (pérdida). `play(mc, seq)` se comporta como antes.

### Cinemáticas de muerte (integradas con Return by Death)
- `cinematic/DeathScene` (lógica pura): categorías ACCIDENT, COMBAT, CREATURE, NARRATIVE, CINEMATIC, BOSS (la mayor prioridad gana), nivel mínimo (narrativa, cinemática y jefe nunca son el parpadeo corto), plan de planos por categoría, poses del cuerpo.
- `cinematic/DeathContext` (servidor): clasifica la muerte. Jefe: Leviatán y sus partes, dragón y wither. Otros sistemas (Lobo Gigante, Petelgeuse, escenas del Arco 1) se anotan con `DeathContext.register(provider)`: **ninguno está registrado todavía** (esas ramas no están en esta).
- `RbdPayload` lleva la categoría; `RbdService.begin` la calcula y puede subir el nivel. El cliente solo puede subirla (si está reproduciendo una escena del Jardín, de la Ballena o del motor).
- `ReviveCinematic`: fase nueva `SCENE` antes de `DEATH` (solo si el nivel no es el parpadeo corto). Reproduce el plano con el motor, cierra la pantalla de muerte de vanilla, y pasa a `DEATH` al terminar, al saltarla (saltar/agacharse 3 veces, ver pendiente) o a los 1,5 s de margen. ESC, desconexión y el plazo máximo siguen saliendo por `release` (siempre manda el ack, sin doble activación). El resto de la presentación de RbD, el respawn, la restauración y la devolución del control no cambian.
- Pose del cuerpo al morir (`DeathPosePayload` a todos los que ven el cuerpo → `DeathPoseClient` → `BodyModelMixin`): solo mueve partes que existen; un miembro perdido sigue oculto.
- Solo hay cinemática cuando Return by Death tiene punto de retorno (es donde ya se llamaba `RbdService.begin`); sin punto, muerte vanilla.

### Pérdida de miembros
- `DetachedLimb` (entidad visual, `noSave`, `shouldBeSaved() = false`): cae con física simple y queda en el suelo; al ser una entidad rastreada la ven todos. Se borra sola si el dueño conectado ya no tiene la parte perdida (restauración, tratamiento) y a los 5 min. Al cargar el mundo **no reaparece**: lo único persistente es el estado del cuerpo (`BodyState`). Al entrar de nuevo no se vuelve a crear.
- Aspecto: cubos del skin estándar 64x64 del dueño (capa exterior incluida; el pie es el tercio inferior de la pierna, aproximado). La armadura y los objetos en mano **no** se dibujan en el miembro.
- `LimbLossPayload` → `LimbLossScene` (solo el dueño, ~3 s: plano cerrado, destello rojo, plano de retroceso; no se reproduce durante una escena de muerte ni de otro motor). Sonido de hueso y de daño en el servidor.
- Equipo: el objeto en la mano de un brazo perdido se vacía del estado de dibujo (por reflexión, nombres de campo sin verificar; si no existen no pasa nada).
- Marcha: con pierna o pie perdido el torso se balancea al ritmo de la cojera del servidor (24 ticks) y los brazos que quedan se abren; con un brazo perdido el torso se inclina un poco.

### Pendiente / no hecho (actualizado en la segunda revisión, ver `DANO_LOCALIZADO_REVISION_2.md`)
- Resuelto en la segunda revisión, sin probar: reacción al perder el miembro, armadura en el miembro desprendido, sonidos propios por categoría, corte de escena con 3 saltos (estaba roto), pantalla de muerte de vanilla tapando la escena, mangas/pantalones y objeto de mano.
- Sigue sin hacer: skin delgado (brazos de 3 px), teñido/ribetes/brillo de la armadura del miembro, música propia (solo efectos), revisión de muerte con 2 o más jugadores en grupo.
- Registrar los jefes y escenas del Arco 1 / Petelgeuse en `DeathContext` cuando esas ramas se integren (Petelgeuse expone `inCinematic()`).
- Todo lo visual y de sonido está sin probar; los riesgos que solo se ven al ejecutar están en `DANO_LOCALIZADO_REVISION_2.md` §4.
- Las pruebas `tools/com/mzcheckpoint/cinematic/DeathSceneSim.java` y `body/LimbReactionSim.java` están escritas **sin ejecutar**.

## 9. Tercera revisión (2026-12-29) — resumen; el detalle está en `DANO_LOCALIZADO_REVISION_2.md` §5–10
**Implementación (código escrito, sin compilar):** auditoría de muertes con integración real de la Ballena (`LifausService.isParticipant`); una sola escena por muerte (servidor y cliente); contadores de mixins y `/cuerpodiag`; brazos delgados y escala en el miembro desprendido; inclinación de cabeza y torso en la reacción; fundido de salida de la escena; sonidos nivelados.
**Revisión estática:** firmas de `extractRenderState`, `submit`, `updatePlayerPose` y campos públicos de `HumanoidModel` confirmadas con fuentes públicas de 1.21.11; el resto sigue sin confirmar.
**Verificación pendiente (solo en el juego):** que cada mixin se aplique (`/cuerpodiag`), el aspecto de miembros, equipo y poses, las cámaras, los sonidos al oído y la mezcla con la presentación, el cuerpo visible durante la escena, y el comportamiento con varios jugadores.
**No integrado por no existir en esta rama:** Lobo, Petelgeuse, escenas de los arcos y la maldición de Mabeast.

## 10. Cuarta etapa
Integración de Petelgeuse (por id, preparada), maldición de Mabeast (implementada) y ámbitos narrativos (preparados). Ver tabla en `DANO_LOCALIZADO_REVISION_2.md`.
