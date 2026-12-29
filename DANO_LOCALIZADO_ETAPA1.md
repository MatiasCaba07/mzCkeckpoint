# Daño localizado por partes del cuerpo — diseño cerrado (Etapa 1)

**Estado: diseño cerrado, sin implementar.** Versión 3.9 (27-dic-2026). No hay código, no se compiló y no se probó nada.

> **Revisión 3.9 (resolución de D1–D7; solo documental).** Se agrega **§12.8**, que registra lo que indicaste sobre las decisiones D1–D7 de la auditoría de la 3.8 (§12.7, que se conserva sin cambios). **Decididas:** D1 (P-A5.1 + P-A5.2), D2 (P-A6.2), D6 (**opción A**: hora y clima se restauran como hasta ahora y la capa 3 es **complementaria**) y, en parte, D4 (archivo de balance y claves de traducción) y D7 (capacidad de la bolsa derivada de sus vías de entrada). **Siguen abiertas:** D3 (A7: se exige verificar con `genSources`; ningún mixin con nombres Yarn), **D5 (A9: la pérdida y duplicación de objetos se documenta como limitación importante y se evalúan seis opciones compatibles con RD2, sin elegir ninguna)**, el nuevo pendiente **A11** (armadura de piernas y pies), el archivo de español latino y P-A4.2/P-A4.3. Por la decisión D6 se actualizan la tabla de capas y las definiciones de resultado (§6.10, §6.11, §6.12.0); no se tocó ninguna otra decisión aprobada.

> **Revisión 3.8 (auditoría de A4–A10; sin decisiones nuevas).** Se agrega la sección **§12.7**: auditoría de A5, A6, A7, A8, A9, A10 y de la capacidad, persistencia y recuperación de la bolsa (A4), con hechos verificados (código de `origin/main`, configuración del repositorio, documentación pública), propuestas con riesgos e impacto en Return by Death, limitaciones y siete decisiones que requieren tu aprobación (D1–D7). **Ningún pendiente se marca como resuelto**: todos siguen abiertos hasta tu respuesta. **A7 no pudo verificarse contra los fuentes de 1.21.11** (no hay acceso de red a Fabric/Mojang desde este entorno). Se corrigen dos puntos documentales sin cambiar decisiones: el tiempo derivado de «Grave» en §5.5 (200 s = 3 min 20 s) y el tipo del dato de la mano principal en §12.1 (`TrackedData<Arm>`). Los apartados A4–A10 de §12.6 remiten a §12.7.

> **Revisión 3.7 (dos correcciones puntuales; no cambia ninguna otra decisión).** (1) **G7** se separa del protocolo de restauración: es una **excepción del retorno normal sin registro persistido** (§6.11.2b) y **no** se clasifica como `COMPLETA`, `DEGRADADA` ni `FALLIDA`; esto **corrige** la 3.6, que lo presentaba como una omisión que produce `DEGRADADA`. Dentro del protocolo con registro, G7 no puede ocurrir (R13 fuerza `loop=false`). (2) **§6.10 regla 8:** se reemplaza la frase ambigua sobre `FALLIDA`: el registro **nunca** se borra con `FALLIDA`, y **solo se reanuda** si la restauración ya estaba iniciada y el registro estaba en `RESTAURANDO`; si no se inició, se conserva en su fase actual y espera la siguiente oportunidad válida. A5–A10 y la capacidad de la bolsa siguen pendientes.

> **Revisión 3.6 (tres aclaraciones; no cambia ninguna decisión aprobada).** (1) **A10:** hora y clima dejan de figurar como capa obligatoria en la tabla de §6.10; su clasificación queda **explícitamente condicionada a A10** (pendiente) y se define una regla transitoria de cálculo (§6.10). (2) **`FALLIDA`:** se distingue la restauración **iniciada** que debe reanudarse de la **no iniciada** (por ejemplo, cliente incompatible), que conserva el registro en su fase actual y espera la siguiente oportunidad válida, **sin crear un trabajo `RESTAURANDO`** (§6.12.0, §6.12.1, §6.10 regla 4). (3) **G7:** el teletransporte omitido por G7 es una **omisión** (no una exclusión por diseño) y produce `DEGRADADA`; además se verificó en el código que **no puede ocurrir con un registro vigente** (§6.10, §6.11, §6.12). Siguen pendientes A5–A10 y la capacidad de la bolsa.

> **Revisión 3.5 (coherencia final y clientes incompatibles).** Revisión documental de coherencia entre §5, §6, §11 y §12, sin cambiar ninguna decisión aprobada. Se agrega: la **decisión sobre clientes incompatibles** (decisión 28, §6.12.1); una **tabla única de capas obligatorias por alcance y modo** (§6.10) de la que dependen todas las demás secciones; **definiciones inequívocas** de `COMPLETA`, `DEGRADADA` y `FALLIDA` y su efecto sobre el registro (§6.12.0); una **tabla de incertidumbres** que garantiza que ninguna duda provoca una reversión global (§6.11.11); y la regla de que **ninguna respuesta del cliente puede borrar un registro persistido** (§6.10 regla 8). Se corrigieron incoherencias detectadas: la verificación de §6.10 regla 2 mencionaba entidades (capa 5, que está excluida) y la 3.4 dejaba abierta la política ante un cliente incompatible. Siguen pendientes A5–A10, sin soluciones inventadas.

> **Revisión 3.4 (RD1–RD3, A1–A4).** Ajustes documentales aprobados sobre la 3.3: **RD1** queda restringido a una sola ruta (§6.11.6); **RD2** se corrige separando la **restauración del jugador** de la **restauración del mundo** (§6.11.4b): la falta de diario no invalida por sí sola un snapshot personal válido; **RD3** se precisa (duda sobre exclusividad ⇒ `PERSONAL`); **A1** aprobado: `COMPLETA` se evalúa sobre las capas obligatorias del alcance y el resultado registra capas restauradas, excluidas y omitidas (§6.10, §6.12); **A2** aplica RD1 con su alcance restringido; **A3** se documenta como compatibilidad de protocolo (§6.12); **A4** queda como capacidad pendiente de especificación (§5.3, §12.6). **A5–A8 siguen pendientes y sin resolver**; se agregan dos puntos informativos nuevos (A9, A10). Sigue siendo solo diseño; la 3.3 no se reemplaza, se ajusta.

> **Revisión 3.3 (R17, S1–S6, G1–G7, `RestoreDonePayload` y decisiones menores).** Decisiones incorporadas: **R17** resuelta con una **bolsa de objetos persistente** del jugador (decisión 19, §5.3 y §6.11.5); la arquitectura **S1–S6** queda aprobada pero la **capa 5 (entidades e ítems) queda fuera de la implementación inicial** (decisión 20, §6.10); **G1–G7** son **requisitos obligatorios** de integración con `ZeroCheckpoint` (decisión 21, §6.11); `RestoreDonePayload` debe transmitir `COMPLETA`/`DEGRADADA`/`FALLIDA` y el cliente no puede tratar lo degradado o fallido como completo (decisión 22, §6.12); y tres decisiones menores: liberación de referencias de jugadores desconectados, conteo sin espectadores ni jugadores simulados, y transición de modo atómica (decisión 23, §6.11.8–§6.11.10). Esta revisión **no** reemplaza la 3.2: la amplía. Sigue siendo solo diseño.

> **Revisión 3.2 (aprobación de R13 y R14; separación un jugador / multijugador).** Se aprobaron **R13** (decisión 16, §6.4) y **R14** con condiciones (decisión 17, §6.10), y se agregó el punto obligatorio de **multijugador** (decisión 18, §6.11). **Corrección importante:** el análisis de §12.4 (filas e y f) y de §12.5 (punto 2) de la revisión 3.1 se hizo sobre el `main` local (`cbf892a`), donde el diario era global y el retorno revertía el mundo con cualquier número de jugadores. `origin/main` ya incorpora el **modo mundo compartido** (Etapa A, `ZeroCheckpoint.java` y `docs/arco1/ARQUITECTURA_MULTIJUGADOR.md`): con 2 o más jugadores conectados el retorno **no** revierte bloques, contenedores, entidades ni hora, y no toca a los demás. La afirmación «comportamiento actual, no se cambia» era **obsoleta** y quedó corregida. Lo que sigue pendiente es que **el daño localizado encaje en ese modo**: hay siete puntos de integración que hoy lo romperían (§6.11, G1–G7).

> **Revisión 3.1.** Se confirmaron las decisiones **R1** (el último checkpoint válido sobrevive al reinicio del servidor, §6.10) y **R12** (sin persistencia independiente, §4 y §6.7), y se documentó el análisis que faltaba: **R6** rollback largo (§12.4), **R7** diario de bloques durante una suspensión prolongada (§12.5) y **`getMainArm`** (§12.1). Solo se modificó este archivo. Las afirmaciones marcadas «verificado» salen del código del repositorio o de fuentes citadas; las marcadas «hipótesis» **no** se comprobaron contra los fuentes de Minecraft 1.21.11 (no hay acceso a ellos desde este entorno) y deben confirmarse antes de implementar.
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
| Sección 11 | Decisiones | Resueltas; las ambigüedades abiertas están en §12.6 (3.4) |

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
14. **R1 confirmada — el último checkpoint válido sobrevive al reinicio del servidor.** Mientras el cuerpo tenga una extremidad perdida (o en ventana crítica, o con restauración pendiente) el último checkpoint válido se conserva **de forma segura en disco**, también tras guardar y cerrar el servidor; **nunca se sobrescribe** durante la suspensión. En Return by Death se restaura ese checkpoint, se restaura el estado corporal exacto de su snapshot, se **verifica** que la restauración terminó bien y solo entonces se reactivan los guardados normales (§6.10). Esto **no** vuelve permanentes las lesiones ni crea progresión corporal independiente.
15. **R12 confirmada — sin persistencia independiente.** El estado corporal puede usar un *attachment* persistente del jugador **solo** para sobrevivir al guardado y la carga del mundo. No hay una segunda capa de lesiones permanentes ni datos corporales que eviten o contradigan a Return by Death; **el snapshot de Return by Death es la autoridad** y las lesiones posteriores al checkpoint desaparecen al regresar (§4, §6.7).
16. **R13 aprobada — la suspensión es inviolable.** Con un registro de suspensión: no se retrocede ni se descarta ningún checkpoint del historial; se conserva intacto el último válido; no hay guardados nuevos hasta verificar la restauración corporal; una nueva muerte durante la restauración la termina o la reanuda de forma segura; al verificar vuelve la política normal del bucle de muertes (§6.4).
17. **R14 aprobada con condiciones — implementación por capas** en este orden: (1) jugador e inventario, (2) estado corporal, (3) hora y clima, (4) diario de bloques y contenedores, (5) entidades e ítems. No se presenta una restauración parcial como Return by Death completo; no se duplican objetos; el registro no se borra si la restauración no terminó y no se verificó; si falta un códec o parte del snapshot, se detecta, se registra y se informa la degradación; la política de entidades e ítems debe quedar definida y aprobada antes de implementar esa capa (§6.10, §6.11).
18. **Multijugador: el daño localizado respeta la separación de modos.** Un jugador: Return by Death puede revertir el mundo. Dos o más: la muerte de uno **no** revierte bloques, contenedores ni entidades, ni afecta inventario, posición o progreso de los demás; el sistema corporal **no puede reintroducir un rollback global** (§6.11).
19. **R17 resuelta — bolsa de objetos persistente.** Si lo que hay que devolver al inventario no cabe, se entrega **solo lo que entra**, el resto queda en una **bolsa persistente asociada al jugador**, que puede vaciarse más tarde. **Nunca** se elimina, se sobrescribe ni se suelta nada al mundo (§5.3, §6.11.5).
20. **S1–S6: arquitectura aprobada; la capa 5 (entidades e ítems) queda expresamente fuera de la implementación inicial.** No se modifica ni se presenta como terminada (§6.10).
21. **G1–G7 son requisitos obligatorios** de integración con `ZeroCheckpoint` (§6.11.2).
22. **`RestoreDonePayload` transmite el resultado real** (`COMPLETA`, `DEGRADADA`, `FALLIDA`); el cliente no interpreta lo degradado o fallido como completo (§6.12).
23. **Decisiones menores:** (a) se liberan las referencias a diarios de jugadores desconectados sin perder la persistencia necesaria (§6.11.8); (b) espectadores y jugadores simulados no cuentan como jugadores activos (§6.11.9); (c) la transición entre modo individual y compartido es **atómica** y no permite guardados durante la transición (§6.11.10).
24. **RD1/A2 aprobados con alcance restringido; RD2 corregida; RD3 aprobada.** La supresión del soltado de objetos se limita a la ruta «registro individual rehidratado tras un reinicio y sin snapshot de entidades»; no altera muertes normales ni drops de otras entidades (§6.11.6). La falta de referencia al diario no invalida un snapshot personal válido; restauración del jugador y del mundo se separan (§6.11.4b). Ante incertidumbre se usa `PERSONAL` y nunca se arriesga una reversión global (RD3).
25. **A1 aprobado.** `COMPLETA` se evalúa sobre las capas obligatorias del alcance correspondiente; la capa 5 sigue fuera de la implementación inicial; cada restauración registra explícitamente las capas restauradas y las excluidas (§6.10, §6.12).
26. **A3: compatibilidad de protocolo documentada.** Una versión incompatible se detecta y se comunica; una respuesta incompatible nunca se interpreta como restauración correcta y nunca borra un registro pendiente (§6.12.1).
27. **A4: la capacidad de la bolsa no se limita arbitrariamente.** Capacidad y consecuencias de persistencia siguen **pendientes de especificación** (§5.3, §12.6).
28. **Clientes incompatibles (decide el equipo, sobre A3).** No se impide el acceso general al servidor; **no se ejecuta una restauración incompatible**; se informa el problema; se **conserva el registro persistido**; no se declara éxito ni se elimina el registro hasta que **el servidor** verifique la restauración (§6.12.1).
29. **Coherencia consolidada.** Una sola tabla de capas obligatorias por alcance y modo (§6.10), una sola definición de `COMPLETA`/`DEGRADADA`/`FALLIDA` (§6.12.0), una tabla de incertidumbres con la condición única de reversión del mundo (§6.11.11) y la regla de que ninguna respuesta del cliente borra un registro (§6.10 regla 8). Las demás secciones remiten a ellas.
30. **Aclaraciones de la revisión 3.6 (no cambian decisiones):** hora y clima condicionados a A10 (**resuelto en la 3.9**, decisión 36); `FALLIDA` con restauración iniciada vs. no iniciada; G7 y su relación con el registro vigente (**corregido en la 3.7**: G7 es una excepción del retorno sin registro y queda fuera de los resultados del protocolo).
31. **Correcciones de la revisión 3.7 (no cambian otras decisiones):** G7 separado del protocolo (§6.11.2b); regla 8 de §6.10 precisada (reanudación solo con `RESTAURANDO` iniciado).
32. **Revisión 3.8: auditoría documental de A4–A10 (§12.7).** No toma decisiones; deja propuestas D1–D7 pendientes de aprobación.
33. **D1 (revisión 3.9): bots.** Aprobadas P-A5.1 (todo `FakePlayer` queda fuera del conteo, de los guardados, de Return by Death, del cuerpo y de la bolsa) y P-A5.2 (lista de exclusión configurable), con cuidado de no excluir jugadores reales por error. **P-A5.3 no se aprueba** (§12.8.1).
34. **D2 (revisión 3.9): restauración de `"body"`.** Aprobada P-A6.2: variantes aditivas de `PlayerStateRegistry` que informan fallos y ausencias; `restore` y `capture` existentes no cambian (§12.7.2, §12.8).
35. **D4 (revisión 3.9): balance e idiomas.** Aprobados el archivo de datos de balance y las claves de traducción, incluidas en `es_es` y `en_us`; el archivo de español latino queda por evaluar; los valores siguen provisionales (§12.8.3).
36. **D6 (revisión 3.9): hora y clima, opción A.** La capa 3 es **complementaria**; su omisión por causa técnica produce `DEGRADADA`; en `PERSONAL` y en mundo compartido no se toca (§12.8.5). Cierra A10.
37. **D7 (revisión 3.9): bolsa.** Capacidad derivada de las vías de entrada (hoy, una pila por pérdida de brazo); toda vía nueva requiere aprobación. La armadura de piernas y pies queda pendiente (A11) (§12.8.6).
38. **D3 y D5 siguen abiertas (revisión 3.9).** D3: ningún mixin se escribe sin verificar los nombres Mojang con `genSources`. D5: la pérdida y duplicación de objetos sin diario válido es una limitación importante y **no** se acepta como definitiva; las opciones están evaluadas en §12.8.4.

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

- **Un único `BodyState` por jugador** con: salud por parte; ventanas críticas activas; partes perdidas del ciclo; desangrado (nivel, sangre); tratamientos activos; dolor. (La bolsa de objetos **no** forma parte de `BodyState`: es un almacén aparte, §5.3.) No hay una segunda copia «verdadera».
- **Snapshot:** se registra con `Rewind.PLAYER_STATE.register("body", captura, restauración)`. La captura es una copia inmutable completa; la restauración **sustituye por completo** el `BodyState` por el snapshot (no lo mezcla ni «reimpone» nada).
- **No existe `BodyPersistent` ni capa de historial de lesiones.** Se eliminan de la versión 2: la capa persistente de **lesiones** (con su «bolsa persistente» de entonces), el invariante I1 y la «cicatrización de retorno». La **bolsa de objetos** de la decisión 19 es otra cosa: guarda objetos, no lesiones; no contradice a R12 porque no es estado corporal y sigue la misma política de rebobinado que el inventario (§5.3).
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
**Resultado de la investigación (§12.1):** la lógica de uso (`MAIN_HAND`/`OFF_HAND`) no depende de qué brazo es el principal; lo que cambia es **qué brazo se dibuja/anima y de qué lado va la ranura secundaria del HUD**. Consecuencia derivada, **a confirmar**: con un solo brazo, la ranura bloqueada es siempre la **secundaria** (ranura 40), sea cual sea el brazo perdido, y el ítem de la mano principal **no se mueve**: pasa a dibujarse en el brazo que queda. Ver el ajuste a §5.1/§5.3 en §12.1.

### 5.3 Inventario y objetos de una extremidad perdida
- Al confirmarse la pérdida de un brazo: el ítem de la mano inutilizable (la secundaria, ranura 40; ver §12.1) pasa a la primera ranura libre del inventario (se **mueve**, no se copia). Si no hay espacio, va a la **bolsa de objetos** del jugador (decisión 19). Nada se suelta al mundo por esta vía.
- **Bolsa de objetos (decisión 19, resuelve R17).** Almacén **propio del jugador**, separado de `BodyState` (y por tanto de R12): guarda objetos, no lesiones.
  - **Persistencia:** *attachment* del jugador con códec y `copyOnDeath`, como el cuerpo; sobrevive a guardar/cargar, a reinicios y a la muerte vainilla. **Capacidad y persistencia siguen pendientes de especificación (A4):** este documento no fija un límite ni garantiza que cualquier cantidad sea viable (ver las consecuencias listadas en §12.6).
  - **Entrega:** al recuperar la extremidad (y en cualquier momento, desde la sección «Cuerpo») se intenta pasar el contenido al inventario: **se entrega solo lo que entra** (por pilas, incluidas pilas parciales); el resto **permanece en la bolsa**. La entrega mueve (quita de la bolsa y agrega al inventario en una sola operación del servidor): nunca copia.
  - **Nunca** se elimina, se sobrescribe ni se suelta al mundo. Un fallo de entrega deja el objeto en la bolsa y se registra.
  - **Política de rebobinado = la del inventario.** Modo individual (registro `COMPLETO`): la bolsa se captura en el checkpoint con la clave `"bolsa"` de `Rewind.PLAYER_STATE` y se restaura junto con el inventario, de modo que ningún objeto se pierde ni se duplica entre ambos. Mundo compartido (registro `PERSONAL`): ni el inventario ni la bolsa se rebobinan; el snapshot de `SafePoint` lleva solo `"body"`. Retirar un objeto de la bolsa es un movimiento a un inventario con la misma política, así que no abre una vía de duplicación.
- **No hay duplicados con Return by Death:** el checkpoint se tomó con todas las extremidades. En modo individual con exclusividad cierta se reemplaza **todo** junto (inventario, bolsa y `BodyState` del checkpoint), así que cada objeto aparece una sola vez. En mundo compartido (o sin exclusividad) no se rebobina nada de eso (§6.11). Los objetos soltados y las entidades dependen de la capa 5, que queda **fuera de la implementación inicial** (§6.10, decisión 20); mientras tanto rige, **solo en su ruta restringida**, el requisito derivado RD1 de §6.11.6.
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
| Grave | brazo o pierna perdidos | 0,5 %/s | ≈ 3 min 20 s (200 s) | torniquete (frena) + sutura (detiene) |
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
3. No existe un **registro de suspensión** de ese jugador (§6.10): el registro se crea al cerrarse la compuerta por una pérdida o ventana crítica, pasa a la fase `RESTAURANDO` al morir, y solo se borra al verificar la restauración (§6.4). Es la **fuente de verdad** de la condición «restauración pendiente», porque sobrevive al reinicio.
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
  5. **Verificación de restauración correcta:** `BodyState` actual == snapshot del checkpoint y ninguna extremidad perdida. Si falla, se registra el error y se mantiene la compuerta cerrada (condición 3) hasta lograr un estado coherente (se reintenta y solo como último recurso explícito, cuerpo sano; ver §6.10 «Casos límite»).
  6. Si la verificación pasa: se apaga la marca y la compuerta vuelve a evaluar solo las condiciones 1, 2 y 4 → abierta. A eso se suma el bloqueo existente de **30 s** sin autoguardado tras reaparecer y la espera a que terminen los trabajos de bloques (`jobs`).
- **Sin checkpoint** (jugador sin historial y sin registro de suspensión): el comportamiento vigente no cambia (respawn vainilla). Tras el reinicio del servidor ya no es el caso de un jugador con extremidad perdida: su registro de suspensión se rehidrata como único elemento del historial (§6.10). El único estado sin checkpoint posible con una pérdida es una **inconsistencia** (registro ausente por un fallo de disco o una migración); se trata como error registrado (§6.10, «Casos límite»).
- **Política de suspensión inviolable (R13 aprobada, decisión 16).** Mientras exista un registro de suspensión (§6.10), en **ambos modos** (§6.11):
  1. **No se retrocede ni se descarta ningún checkpoint** del historial (ni `CheckpointPolicy.select(loop)` ni el equivalente del modo compartido): el último válido queda intacto. Es coherente con `CheckpointLock`, que ya prohíbe retroceder mientras está activo.
  2. **No hay guardados nuevos** (ninguna ruta, §6.3) hasta que la restauración corporal se **verifique**.
  3. **Otra muerte durante la restauración:** se **termina o reanuda de forma segura**: en modo individual `finishPendingBlocks` completa de golpe los bloques pendientes antes de leer el diario; el cuerpo se restaura otra vez desde el **mismo** snapshot (idempotente); el registro sigue en `RESTAURANDO`; la verificación se hace solo tras la última restauración. Si el servidor cae en ese punto, el registro persistido permite reanudar (§6.10 regla 4).
  4. **Después de verificar** el registro se borra y se **recupera la política normal del bucle de muertes** (`DeathLog`, retroceso de un checkpoint por bucle). La marca de bucle pendiente de una muerte ocurrida durante la suspensión se consume sin retroceder y no se arrastra.
  5. Contrapartida aceptada: durante la restauración no hay escape de bucle de muertes por retroceso; la ventana dura lo que tarde en verificarse.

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
- **Reinicio del servidor (R1, resuelta en §6.10):** el historial general sigue siendo solo memoria y se vacía al iniciar y detener el servidor (comportamiento actual, sin cambios). Lo único que se persiste es el **registro de suspensión** de cada jugador con el cuerpo herido: contiene su último checkpoint válido, el diario de bloques y la fase. Al reconectarse se rehidrata como único elemento del historial; Return by Death funciona igual que sin reinicio.
- **R12 (sin persistencia independiente):** el *attachment* del cuerpo existe solo para que el estado vivo cruce el guardado/carga. Al restaurar, `Rewind.restorePlayer` lo **sobrescribe** con el snapshot del checkpoint; no se lee ningún dato corporal «anterior» para decidir el resultado. Cualquier lesión posterior al checkpoint se pierde al regresar, tanto sin reinicio como con él.
- Si más adelante los checkpoints se persisten en disco, el snapshot `"body"` debe serializarse con ellos (mismo códec, con versión de esquema).

### 6.8 Multijugador y muertes simultáneas
- **Los dos modos (un jugador / mundo compartido) y la protección del mundo están en §6.11.** Lo de esta sección es lo común a ambos.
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

### 6.10 Registro de suspensión: conservar el último checkpoint válido tras un reinicio (R1)

**Objetivo.** Que un jugador con el cuerpo herido que muere después de reiniciar el servidor vuelva al mismo checkpoint válido, con el mismo cuerpo, que habría recibido sin el reinicio. Hoy el historial (`history`) y el diario (`BlockJournal`) viven solo en memoria y `resetState()` los borra en `SERVER_STARTING` y `SERVER_STOPPED` (verificado en `ZeroCheckpoint.java`).

**Qué se persiste (y qué no).** Solo el checkpoint de un jugador con la compuerta cerrada, no el historial completo. Ubicación propuesta: carpeta propia dentro del mundo (p. ej. `<mundo>/mzcheckpoint/suspendidos/<uuid>/`), con versión de esquema. Contenido:
| Parte | Estado actual del código | Qué hace falta |
|---|---|---|
| Datos del jugador del checkpoint (dimensión, posición, rotación, inventario, XP, salud, hambre, efectos) | `record Checkpoint` con `ItemStack`, `MobEffectInstance` | Serialización NBT (códecs de ítems y efectos ya existen en el juego) |
| Snapshots de `Rewind.PLAYER_STATE` (incluye `"body"`, `"powers"`, `"guiltywhip"`) | Valores `Object` sin códec (verificado en `Rewind.WorldSnap.player`) | Cada participante debe aportar un códec. `"body"` es obligatorio y nuevo; los otros dos requieren trabajo en esos sistemas |
| Hora, clima, `gameTime` | Campos simples en `WorldSnap` | Trivial |
| Entidades (`MobSnap`, `ItemSnap`) | `Component`, `ItemStack`, efectos y un `Object extra` (estado `RewindAware`) sin códec | Códec propio por tipo con `extra`; ver «Degradación» abajo |
| Diario de bloques del segmento | `BlockJournal.Seg` en memoria: `BlockState` + NBT de la entidad de bloque, indexado por `ServerLevel` (referencia de sesión) | Formato en disco con paleta de estados (por nombre y propiedades, no por id interno), dimensión por clave, NBT de entidades de bloque |
| Fase | No existe | Campo `fase` del registro (ver abajo) |

**Máquina de estados del registro (fuente de verdad de la compuerta, §6.2 condición 3):**
| Fase | Se entra cuando | Se sale cuando |
|---|---|---|
| *(sin registro)* | estado normal | la compuerta se cierra por ventana crítica o pérdida |
| `SUSPENDIDO` | se abre la ventana crítica de una extremidad o se confirma la pérdida (**escritura previa**: el registro se escribe a disco **antes** de confirmar la pérdida; copia temporal + renombrado atómico + sincronización) | (a) la ventana termina sin pérdida (tratamiento de emergencia) y el cuerpo vuelve a estar sano → se borra el registro; (b) el jugador muere → `RESTAURANDO` |
| `RESTAURANDO` | muere con el registro vigente; se escribe **antes** de aplicar el retorno | La restauración se **verifica** (abajo) → se borra el registro y la compuerta se evalúa solo con 1, 2 y 4 |

**Reglas.**
1. **Nunca se sobrescribe** el registro mientras exista; si el jugador sigue lesionándose no se escribe otro. Solo se borra al verificar la restauración o al volver a un cuerpo sano sin pérdida (a).
2. **Verificación (qué significa «terminó bien»):** (i) las **capas obligatorias del alcance y modo** de la tabla de §6.10 terminaron sin excepción (bloques revertidos y reaplicado de jugador exitoso `playerReappliedSuccess` donde corresponda; **ninguna condición menciona entidades**: la capa 5 está excluida); (ii) el `BodyState` actual es igual al snapshot del checkpoint y no tiene extremidades perdidas; (iii) el jugador está vivo. Si algo falla, el registro **no** se borra y la compuerta queda cerrada.
3. **Rehidratación:** en `JOIN`, si existe un registro, se reconstruye y se coloca como único elemento del historial **que corresponde al modo vigente** (`history` si está solo, `safePoints` si el mundo es compartido; §6.11) **antes** de que el `JOIN` intente guardar (la compuerta lo bloquearía igualmente). Si el modo cambia después, se aplican las conversiones de §6.11.3.
4. **`RESTAURANDO` es reanudable:** el diario en disco no se borra hasta verificar; si el servidor cae durante la restauración, al reiniciar se repite desde el principio (aplicar estados de bloque es idempotente) y el cuerpo se vuelve a restaurar del snapshot persistido. **Solo** un registro que **ya está** en `RESTAURANDO` (restauración **iniciada**) se reanuda. Una restauración que **nunca comenzó** (por ejemplo, por un cliente incompatible, §6.12.1) deja el registro en su fase actual: **no** se escribe `RESTAURANDO` ni se crea ningún trabajo hasta la siguiente oportunidad válida.
5. **Cierre ordenado:** en `SERVER_STOPPING` se garantiza que todo registro tenga su escritura completa y sincronizada.
6. **Alcance del registro (§6.11):** `COMPLETO` (creado con un jugador: contiene el `Checkpoint` completo y su diario) o `PERSONAL` (creado en mundo compartido, o convertido al pasar a compartido: solo punto de regreso + snapshot `"body"`, **sin diario ni entidades**). Un registro `PERSONAL` **nunca** vuelve a `COMPLETO`.
7. Un registro por jugador. **Jamás** se persiste ni se usa un diario de bloques en el modo compartido.
8. **Ninguna respuesta, mensaje ni desconexión del cliente puede borrar, modificar ni dar por verificado un registro.** Solo la **verificación del servidor** (regla 2) lo borra, y solo con resultado `COMPLETA` o `DEGRADADA`. Con `FALLIDA` el registro **nunca se borra**. **Únicamente se reanuda** si la restauración **ya estaba iniciada** y el registro estaba en `RESTAURANDO` (regla 4). Si la restauración **no llegó a iniciarse**, el registro se conserva **en su fase actual** (sin escribir `RESTAURANDO` ni crear trabajo) y espera la **siguiente oportunidad válida** (§6.12.0). Ningún mensaje del cliente al servidor interviene en esta decisión.
9. **Efecto del resultado sobre el registro:** `COMPLETA` y `DEGRADADA` (verificadas) → se borra; `FALLIDA` → se conserva: en `RESTAURANDO` si la restauración ya había comenzado (**iniciada**, se reanuda), o en la fase en que estaba si **no llegó a comenzar** (§6.12.0).

**Casos límite.**
- *Caída entre abrir la ventana y la escritura:* la escritura es previa a la confirmación, así que o existe el registro o la pérdida no se confirmó.
- *Registro presente, cuerpo sano, fase `SUSPENDIDO` al reconectar:* la ventana terminó sin pérdida antes de una caída → se borra el registro.
- *Pérdida en el *attachment* y ningún registro* (fallo de disco o datos anteriores a esta función): inconsistencia. Se registra el error, la compuerta sigue cerrada y, como **último recurso explícito** (no es la vía normal), al morir el jugador recibe respawn vainilla con el cuerpo sano para no dejarlo atrapado. Debe quedar un aviso claro en el registro del servidor.
- *Registro corrupto o de otra versión de esquema:* se rechaza, se conserva el archivo (no se borra) y se aplica el caso anterior.
- *El jugador nunca vuelve:* el registro se conserva; no caduca por tiempo.

**R14 aprobada con condiciones (decisión 17): capas, orden y reglas.**
| Capa | Contenido | Modo individual | Mundo compartido |
|---|---|---|---|
| 1 | Jugador e inventario | Del checkpoint | **No se rebobina** el inventario ni la XP (se conservan los actuales; Etapa A); solo posición |
| 2 | Estado corporal (`"body"`) | Del snapshot | Del snapshot |
| 3 | Hora y clima | Del checkpoint (**capa complementaria**, decisión 36) | **No se tocan** (son del mundo de todos) |
| 4 | Diario de bloques y contenedores | Revertidos | **No existe** (§6.11) |
| 5 | Entidades e ítems | **Fuera de la implementación inicial** (decisión 20). Diseño aprobado en S1–S6; no se implementa ni se presenta como terminada | **No se tocan** |
**Capas obligatorias por alcance y modo — referencia única (decisión 29).** El **alcance** (`COMPLETO`/`PERSONAL`) y el **modo** se fijan **al iniciar** la restauración. «Obligatoria» significa: sin ella no hay verificación y el resultado es `FALLIDA` (§6.12.0). «Complementaria» significa: está en alcance, pero si se omite el resultado es `DEGRADADA`. «Excluida» significa: no corresponde al alcance o está fuera de la implementación inicial; se registra con su motivo y **no** degrada. «**Condicionada a A10**» significaba que la clasificación no estaba decidida; **desde la 3.9 ya no se usa**: A10 se resolvió con la opción A y la capa 3 es **complementaria** (decisión 36). **Omitida** = estaba en alcance y no se restauró por una **causa técnica** o por la **regla del modo** (un cambio de modo durante la restauración, §6.11.3).
| Alcance y modo | Obligatorias | Complementarias | Condicionadas a A10 (resuelta en 3.9: columna vacía) | Excluidas (motivo) |
|---|---|---|---|---|
| Individual, exclusivo, **diario válido e íntegro** (`COMPLETO`) | 1 jugador (posición y datos: inventario, XP, salud, hambre, efectos, bolsa); 2 cuerpo; 4 bloques y contenedores | Demás `PLAYER_STATE` (`powers`, `guiltywhip`); **3 hora y clima** | — | 5 (`FUERA_DE_ALCANCE_INICIAL`); la lluvia si el encuentro de la Ballena ya terminó (`EXCLUIDA_POR_REGLA_EXISTENTE`) |
| Individual, exclusivo, **sin diario válido** | 1 jugador; 2 cuerpo | Demás `PLAYER_STATE`; **3 hora y clima** (se restaura igual, §12.8.5); capa 4 «a lo que haya» **solo** si el diario existe pero está incompleto | — | 4 con `SIN_DIARIO_POR_POLITICA` (referencia liberada por política, §6.11.8); 5; la lluvia si el encuentro de la Ballena ya terminó. Si el diario **debía** existir y falta o es ilegible, la capa 4 cuenta como **omitida** (→ `DEGRADADA`), no como excluida |
| Individual, **no exclusivo** o con duda (`PERSONAL`) | Posición y cuerpo | — | — | 1 en inventario/XP/efectos/bolsa; 3 y 4 (`SIN_EXCLUSIVIDAD`); demás `PLAYER_STATE`; 5 |
| Mundo compartido | Posición y cuerpo | — | — | Todo lo demás (`MODO_COMPARTIDO`); 5 |
**Capa 3 (hora y clima), decisión 36 (A10, opción A).** Es **complementaria** en los dos casos individuales exclusivos (con o sin diario válido): (i) **no** interviene en la verificación ni produce `FALLIDA`; (ii) **sí** cuenta para `COMPLETA`/`DEGRADADA`: si se omite por una causa técnica el resultado es `DEGRADADA`; (iii) su estado se marca en `capasRestauradas` o `capasOmitidas`; (iv) el comportamiento actual de `restoreTimeAndWeather` se **mantiene**; para que su fallo sea detectable debe informarlo (hoy es `void` y solo escribe en el log). La regla transitoria de la 3.6 queda **sustituida** por esta. En `PERSONAL` y en mundo compartido la capa no se toca.

**G7 queda fuera de esta tabla y de los resultados del protocolo.** Es una excepción del retorno normal **sin registro** (§6.11.2b). Dentro del protocolo con registro, la **posición es obligatoria** y el teletransporte siempre se ejecuta y se verifica; no admite omisión por G7.

Si el modo o el alcance **cambian durante** la restauración,

**Condiciones aprobadas.**
1. **No se presenta una restauración parcial como Return by Death completo.** Cada restauración termina con un resultado explícito: `COMPLETA`, `DEGRADADA(capas omitidas y motivo)` o `FALLIDA`. La degradada se informa al jugador (texto en español latino) y al registro del servidor; no se envía como éxito pleno. Hoy `RestoreDonePayload` solo lleva un booleano: hará falta ampliarlo (cambio de protocolo futuro, fuera de este documento).
2. **No se duplican objetos** (ver política de abajo y §6.11).
3. **El registro no se borra** si la restauración no terminó y no fue verificada; una degradada **verificada en sus capas obligatorias** sí lo borra (con aviso).
4. **Detección:** al guardar el registro y al rehidratarlo se comprueba que cada participante de `Rewind.PLAYER_STATE` tenga códec y que cada parte del snapshot esté presente. Lo faltante se registra, se marca en el registro y se informa. **Nunca** se fabrican datos para llenar un hueco.
5. **Política segura de entidades e ítems — arquitectura S1–S6 aprobada (decisión 20); su implementación pertenece a la capa 5, que queda fuera de la implementación inicial y no se presenta como terminada:**
   - S1. No se descarta ni se recrea nada por radio si el snapshot de entidades de ese checkpoint no está **completo y vigente en esta sesión** (un snapshot rehidratado sin códec cuenta como ausente).
   - S2. Los objetos de muerte del jugador se identifican **exactamente** (los `ItemEntity` creados por su muerte, capturados por UUID en el tick de la muerte) y en modo individual se descartan **siempre**, con snapshot completo o no. Es la única excepción a S1. En mundo compartido no existen (no se sueltan).
   - S3. Solo se recrea lo que existía en el checkpoint y cuyo UUID no está presente ahora.
   - S4. Sin códec o con el snapshot incompleto: **no se toca ninguna entidad** (salvo S2); queda `DEGRADADA`.
   - S5. Nunca se tocan jugadores, tipos protegidos (`PROTECTED` en `Rewind`) ni nada fuera del radio de captura.
   - S6. El radio general de descarte actual (`itemsComplete=true`) es del modo individual y no se amplía.
   - *Mientras la capa 5 no exista*, ninguna de S1–S6 se aplica por código nuevo: solo el requisito derivado RD1 (§6.11.6), limitado a su única ruta, impide la duplicación en el caso que la capa 5 habría cubierto.

### 6.11 Un jugador y multijugador: dos modos que no se mezclan (decisión 18)

**Regla.** El sistema corporal **respeta** la separación ya aprobada y presente en `origin/main`; no introduce ningún rollback global. En modo individual, Return by Death puede revertir el mundo; en mundo compartido, la muerte de un jugador **no** revierte bloques, contenedores ni entidades, y **no** afecta el inventario, la posición ni el progreso de los demás.

**1. Qué hace hoy `origin/main` (verificado leyendo el código de `ZeroCheckpoint.java` en `origin/main`; no se compiló ni se probó).**
| Elemento | Modo individual | Mundo compartido (`shared`, 2 o más jugadores conectados) |
|---|---|---|
| Qué se guarda | `Checkpoint` completo (inventario, XP, efectos, `Rewind.WorldSnap` con entidades, `PLAYER_STATE` y el segmento del diario) | `SafePoint`: dimensión, posición, rotación y `gameTime`. **Nada más** |
| Al morir | `restore()`: teletransporte + `applyPlayer` + `Rewind.restorePlayer` + hora/clima + diario + entidades | `returnShared()`: **solo teletransporte** al punto; no toca bloques, entidades, hora ni a otros |
| Inventario y XP | Se reponen del checkpoint | **No se rebobinan**: `keepBelongings` (mixin) evita que se suelten objetos y `keepInventory` conserva inventario y XP |
| Diario de bloques | Activo | `BlockJournal.reset()` al entrar al modo; `active=false`; `startSegment` solo se llama desde `save()` individual |
| Cambio de modo | Al pasar a compartido: termina los bloques pendientes, `history.clear()` y `BlockJournal.reset()` | Al volver a estar solo: `safePoints.clear()` y se guarda un punto nuevo a cada jugador |
| Bucle de muertes | `CheckpointPolicy.select(h, loop)` | `select(h, loop && !CheckpointLock.locked())`; si es un bucle sin punto más viejo, se queda en el reaparecer normal |
| Bloqueo de guardado | `CheckpointLock` (global, en memoria, por eventos/jefes): no se crea ni se retrocede mientras esté activo | Igual |

**2. Puntos donde el daño localizado, tal como estaba diseñado, chocaría con ese modo — G1–G7 son requisitos OBLIGATORIOS de integración con `ZeroCheckpoint` (decisión 21, confirmados).** Ninguna parte del sistema corporal puede darse por integrada si alguno de ellos falta.
| # | Choque | Requisito |
|---|---|---|
| G1 | `SafePoint` no lleva el snapshot corporal y `returnShared` no llama a `Rewind.restorePlayer`: con una extremidad perdida, morir en mundo compartido **no la recuperaría**. | `SafePoint` incorpora **solo** el snapshot `"body"`; `returnShared` restaura **solo** la clave `"body"` (no `powers` ni `guiltywhip`, que la Etapa A no toca). Requiere poder restaurar una clave suelta de `PlayerStateRegistry` (hoy `restore(player, snapshot, ...)` recorre todos los participantes: verificar/ampliar la API). |
| G2 | `refreshMode` hace `history.clear()` al pasar a compartido y `safePoints.clear()` al volver a estar solo: con un registro de suspensión **destruiría el último checkpoint válido**. | Excepción explícita: el checkpoint suspendido **no se borra**; se **convierte** (§6.11.3). |
| G3 | `refreshMode` llama a `save(p)` a todos al cambiar de modo. | La compuerta lo detiene por jugador; no se crea un punto nuevo para quien tiene registro. |
| G4 | Un registro creado en modo individual lleva diario y `Checkpoint` completo; en compartido eso no puede usarse. | Campo `alcance` del registro: `COMPLETO` / `PERSONAL` (§6.10). |
| G5 | `CheckpointLock` es **global** y la compuerta corporal es **por jugador**. | Son independientes: `save()` consulta ambas (`BodyGate` del jugador **y** `CheckpointLock`). La pérdida de un jugador **no** activa `CheckpointLock` ni suspende a los demás. Un `CheckpointLock` que se libera **no** reabre la compuerta corporal. |
| G6 | `AFTER_DEATH` decide la cinemática según si hay punto en `safePoints` o `history`. | Con un registro vigente se considera que hay punto en el modo correspondiente (el registro rehidratado lo coloca ahí). |
| G7 | `returnShared` con `trapped` (bucle sin punto más viejo) **no teletransporta**. | Ver §6.11.2b: es una **excepción del retorno normal sin registro**, fuera del protocolo de restauración. El cuerpo se restaura siempre; la posición es independiente. |

**2b. G7: excepción del retorno normal sin registro (no es un resultado del protocolo).**
- **Ámbito:** solo `returnShared` en una muerte **sin registro de suspensión vigente**. El «retorno normal» es el que ya existe en `origin/main`; el **protocolo de restauración** es el que tiene registro persistido (§6.10, §6.12.0).
- **Comportamiento:** con `trapped` (`loop && !CheckpointLock.locked() && pick != null && !pick.steppedBack()`, verificado en `origin/main`) no se teletransporta: el jugador queda en el punto de reaparición normal porque el peligro no fue revertido. El cuerpo se restaura igualmente (requisito G7).
- **Fuera de la clasificación:** esta excepción **no** se evalúa como `COMPLETA`, `DEGRADADA` ni `FALLIDA`, no genera ni borra registro (no existe) y no figura en las tablas de capas de §6.10.
- **Por qué no ocurre con registro:** R13 fuerza `loop=false` mientras haya registro, por lo que `trapped` es falso y el teletransporte siempre se ejecuta. Dentro del protocolo, la posición es obligatoria.
- **Comunicación al cliente:** el cliente **no** puede tratar esta excepción como una restauración completada ni como uno de los tres resultados; la forma exacta de señalarla (por ejemplo, un indicador de excepción separado del `resultado`) queda **por especificar** al implementar el payload.
- **Distinto de «sin punto de retorno»** (`pick == null`): ese caso no es G7 y sigue lo definido en §6.12.0.

**3. Conversiones de modo con un registro de suspensión vigente.**
| Cambio | Qué pasa con el registro | Qué se pierde (y por qué es seguro) |
|---|---|---|
| Individual → compartido (entra otro jugador) | `COMPLETO` → `PERSONAL`: se **escribe primero** el registro `PERSONAL` (punto de regreso + `"body"`), luego `refreshMode` termina los bloques pendientes, borra el diario en memoria **y los archivos del diario en disco** de ese registro, y se vacía `history` como hoy. En `RESTAURANDO`, los bloques pendientes se terminan **antes** de convertir y no se revierten más. | Inventario del checkpoint, entidades, hora/clima y diario: en compartido no se rebobinan de todos modos. Nunca queda un diario «a medias» activo. |
| Compartido → individual (quedan solos) | Sigue `PERSONAL`: la restauración es **personal** aunque el mundo vuelva a ser individual (el registro dejó de ser exclusivo: no hay diario ni entidades que aplicar y el inventario actual se conserva). `refreshMode` **no** borra el punto suspendido al limpiar `safePoints`. | Nada nuevo. Lo que se guarde después de verificar vuelve a ser `COMPLETO`. |
| Cualquiera durante `RESTAURANDO` | La restauración termina como `PERSONAL`; el resultado se informa como `DEGRADADA(por cambio de modo)`. | Capas 3–5 que estaban en alcance al iniciar quedan **omitidas** por la regla de compartido (de ahí `DEGRADADA`). |

**4. Qué se restaura en cada modo (por alcance del registro).**
| Elemento | `COMPLETO` (individual, exclusivo, con diario) | `PERSONAL` (compartido o sin exclusividad) |
|---|---|---|
| Posición, rotación | Sí | Sí (siempre, dentro del protocolo con registro). La excepción G7 pertenece al retorno normal sin registro (§6.11.2b) |
| Inventario y XP | Del checkpoint | **Conservados los actuales; no se sueltan** |
| Cuerpo (`"body"`) | Sí, del snapshot | Sí, del snapshot |
| Otros `PLAYER_STATE` (`powers`, `guiltywhip`) | Sí | **No** |
| Hora y clima | Sí (**capa complementaria**, decisión 36) | **No** |
| Bloques y contenedores | Sí (diario) | **No** |
| Entidades e ítems | Según la política S1–S6 | **No** |
| Otros jugadores | Ninguno se ve afectado | Ninguno se ve afectado |

**4b. Restauración del jugador y restauración del mundo son decisiones separadas (RD2 corregida, decisión 24).** La falta de referencia al diario **no invalida por sí sola** un snapshot personal válido. Se evalúan dos condiciones independientes: **exclusividad** (ningún otro jugador activo desde el checkpoint, §6.11.7) y **diario válido** (existe e íntegro para ese checkpoint).
| Situación | Jugador | Mundo |
|---|---|---|
| Individual, exclusividad cierta, diario válido (`COMPLETO`) | **Completa**, como el Return by Death aprobado: inventario, XP, efectos, salud, cuerpo, bolsa y demás `PLAYER_STATE` | **Se revierte** (bloques y contenedores; hora y clima: capa complementaria, decisión 36) |
| Individual, exclusividad cierta, **sin diario válido** (referencia liberada por desconexión, §6.11.8; diario no disponible o incompleto) | **Completa**, igual que arriba | **No se revierten bloques ni contenedores** (la reversión del mundo requiere un diario válido); la hora y el clima **sí** vuelven del checkpoint, como hace hoy `restore()` (decisión 36). Si el diario existe pero está incompleto: se revierte solo lo registrado y el resultado es `DEGRADADA`; si debía existir y falta o es ilegible, no se revierte nada y el resultado es `DEGRADADA` (tabla de §6.10) |
| Individual, **sin exclusividad** o con duda sobre ella (`PERSONAL`) | Solo **posición y cuerpo**; inventario, XP y bolsa actuales se conservan | **No** |
| Mundo compartido | Solo **posición y cuerpo**; inventario, XP y bolsa actuales se conservan; no se sueltan objetos | **No** |
**Condición única para revertir el mundo** (§6.11.11): modo individual **y** exclusividad cierta **y** diario válido **y** cliente compatible. Si falta cualquiera, no se revierte el mundo.

Riesgo residual **conocido y heredado** (no se cambia aquí): en la segunda fila, al rebobinar el inventario sin revertir el mundo, un objeto que el jugador dejó en un contenedor después del checkpoint puede quedar duplicado. Es el comportamiento actual de `restore()` cuando el diario de un checkpoint ya no existe (A9).

**5. Integración del cuerpo con el inventario conservado y la bolsa (R17 resuelta, decisión 19).** Al perder un brazo, el ítem afectado se **mueve** al inventario o, si no cabe, a la **bolsa de objetos** (§5.3). En mundo compartido el inventario no se rebobina, así que al recuperar la extremidad el ítem **ya está** en el inventario (o en la bolsa) y no hay duplicado. Al recuperar la extremidad se intenta entregar el contenido de la bolsa al inventario: **entra solo lo que cabe y el resto sigue en la bolsa**, persistente y recuperable después. **No se suelta nada al mundo, no se elimina ni se sobrescribe** (en mundo compartido ya está prohibido soltar objetos). En modo individual, bolsa e inventario se rebobinan juntos desde el checkpoint (§5.3).

**6. Protección del diario de bloques (resumen verificable).**
1. El diario solo se activa y solo se revierte en **modo individual** con registro `COMPLETO` o sin registro; en compartido está inactivo.
2. El sistema corporal **no llama** al diario ni a `takeRevert` por su cuenta: solo `restore()` individual lo hace, como hoy.
3. Guarda adicional (defensa en profundidad): antes de `takeRevert`, `restore()` vuelve a comprobar `shared` y el `alcance` del registro; si alguno indica compartido o `PERSONAL`, **no** revierte y lo registra como error de integración.
4. La rotación de segmentos y los segmentos fríos en disco de §12.5 **solo existen en modo individual** y se eliminan al cambiar a compartido; `startSegment` nunca se invoca con `shared=true`.
5. Ningún archivo de diario en disco sobrevive a un cambio a compartido ni se reutiliza después: tras volver a estar solo se empieza un diario nuevo con un checkpoint nuevo.
6. Los registros `PERSONAL` no tienen referencia a diario (`seg` nulo), así que no pueden fijar segmentos en memoria.

**7. Verificación en cada alcance.** Es la de §6.10 regla 2, con las capas obligatorias de la tabla de §6.10. `COMPLETO`: obligatorias del alcance completas, `BodyState` == snapshot, jugador vivo. `PERSONAL`: `BodyState` == snapshot, **teletransporte hecho** (sin excepciones dentro del protocolo; G7 no pertenece a él, §6.11.2b), jugador vivo, inventario y XP intactos.

**6. Requisitos derivados (nacen de las decisiones 19–23; se suman a G1–G7, sin renumerarlos).**
| # | Requisito |
|---|---|
| RD1 | **Impedir la duplicación de objetos en una sola ruta (decisión 24).** Aplica **solo cuando se cumplen las tres condiciones a la vez:** (a) el jugador tiene un registro de suspensión `COMPLETO` que fue **rehidratado tras un reinicio** en esta sesión; (b) ese registro **no tiene snapshot de entidades**; (c) el jugador **muere con ese registro vigente**. Efecto: se cancela únicamente el `dropAllDeathLoot` **de ese jugador**, ampliando la condición que ya consulta `ZeroCheckpoint.keepBelongings(p)` (usada por `SharedDeathDropsMixin`, que solo actúa sobre `ServerPlayer`), con un conjunto de UUID de jugadores en esa situación. **No** altera: muertes normales (sin registro rehidratado, o con snapshot de entidades en memoria); registros `PERSONAL`; otros jugadores; los drops de mobs ni de ninguna otra entidad; el mundo compartido (que ya tiene su propia regla). El jugador se retira del conjunto al borrarse o convertirse su registro. **Ninguna otra ruta puede agregar jugadores a ese conjunto** (prueba negativa obligatoria en §13). Si la restauración se **difiere** por un cliente incompatible (§6.12.1), la cancelación del soltado sigue vigente: el jugador conserva su inventario (`keepInventory`) y no hay pérdida ni duplicación. *Límite de lo verificado:* el propio mixin existente declara su objetivo `dropAllDeathLoot` como «UNVERIFIED (1.21.11)»; esa verificación queda pendiente (A7). |
| RD2 | **Corregida (decisión 24):** sin referencia a diario **no** significa sin restauración personal. En modo individual con exclusividad cierta, un snapshot personal válido se restaura **completo** aunque no haya diario, y solo se omite la reversión del mundo. La regla de «puntos personales sin inventario» queda **solo** para los casos sin exclusividad y el mundo compartido (§6.11.4b). |
| RD3 | **Regla de duda (aprobada).** Si no se puede establecer con certeza que un registro o checkpoint sigue siendo **exclusivo** del jugador (escritura de conversión fallida, datos ausentes), se trata como `PERSONAL` (posición y cuerpo; sin reversión del mundo). Si la duda es **solo** sobre la validez del diario, no se revierte el mundo y el jugador se restaura según RD2. **Nunca** se arriesga una reversión global. |

**7. Un registro `COMPLETO` solo es válido mientras su dueño haya sido el único jugador activo desde el checkpoint.** Cuando **cualquier otro** jugador activo se conecta (aunque el dueño esté desconectado y el servidor siga «con un jugador»), el registro del dueño pasa a `PERSONAL` con escritura previa. Así una restauración posterior del dueño no puede revertir lo que otro jugador hizo mientras tanto.

**8. Jugadores desconectados: liberar referencias sin perder persistencia (decisión 23a).**
- Al desconectarse un jugador, sus checkpoints **en memoria** pierden la referencia al diario (`seg`) y `BlockJournal.prune` deja de retener esos segmentos. Su snapshot personal **sigue siendo válido** (RD2): en modo individual restaura al jugador por completo, sin revertir el mundo. Al reconectarse, `JOIN` crea un checkpoint nuevo como hoy.
- Su **registro de suspensión** (persistido) **no se toca**: conserva en disco su punto de regreso, `"body"` (y `"bolsa"` si es `COMPLETO`), fase y alcance, y, si es `COMPLETO`, su diario **en disco** (segmentos fríos, §12.5). Solo se libera la copia en memoria. Esa persistencia es la «necesaria»: sin ella, el reinicio con una extremidad perdida (R1) no tendría checkpoint.
- Si otro jugador activo se conecta, el registro del desconectado pasa a `PERSONAL` y se borran sus archivos de diario (punto 7).
- Efecto secundario aceptado y documentado: tras una reconexión, el retroceso por bucle de muertes hacia un checkpoint anterior a la desconexión restaura al jugador (RD2) pero **no** revierte el mundo (A9 sobre su riesgo residual).

**9. Quién cuenta como jugador activo (decisión 23b).** El conteo que decide el modo individual/compartido incluye solo a los jugadores **conectados**, **no espectadores** y **no simulados**. Hoy `refreshMode` cuenta `getPlayers().size()` (incluye ambos): debe cambiar.
- *Justificación técnica:* un espectador no coloca ni rompe bloques ni abre contenedores, así que su presencia no cambia el mundo que se rebobinaría; un jugador simulado no es una persona que conserve su propio progreso. Contarlos haría que un espectador (o un bot de pruebas) desactivara el retorno del mundo para un jugador que juega solo.
- *Cambio de modo de juego:* si un jugador entra o sale de espectador, el conteo cambia y se aplica la **misma transición atómica** (§6.11.10).
- *Jugadores simulados:* se excluyen del conteo, **no** tienen cuerpo, registro de suspensión ni bolsa propios, y quedan fuera del autoguardado del sistema corporal. Detección con la clase `FakePlayer` de la API de Fabric (hipótesis: verificar que existe y se importa en 1.21.11). Los bots de otros mods que no usan esa clase **podrían contarse como jugadores**: riesgo conocido (R21), pendiente de definir una detección adicional.
- *Reserva (*salvo justificación técnica documentada*):* un jugador simulado que **sí** modifique bloques sin ser reversible junto a su dueño sería una razón para contarlo. Si se documenta un caso real, se revisa esta regla; hoy no hay ninguno.

**10. Transición atómica entre modo individual y compartido (decisión 23c).** El cambio de modo ocurre por completo dentro de **un único tick de servidor** y con una marca de **transición** (`TRANSICION`) que bloquea todo guardado mientras dura. No existe estado intermedio observable.
1. Se activa `TRANSICION`. **Todas** las rutas de guardado (autoguardado, `JOIN`, `/checkpoint`, el guardado de `refreshMode` para todos) comprueban esta marca **antes** que la compuerta, `CheckpointLock` y cualquier otra condición, y regresan sin hacer nada. `/checkpoint` responde «Espera un momento: el servidor está cambiando de modo».
2. Se terminan de golpe los bloques de los trabajos de restauración pendientes (`finishPendingBlocks`, ya existente).
3. Se **escriben** los registros que se convierten a `PERSONAL` (escritura previa, síncrona y pequeña: sin diario).
4. Se libera el diario en memoria; los archivos de diario de los registros convertidos se marcan para borrado (el borrado puede diferirse: ya no los referencia ningún registro).
5. Se cambia `shared` y se vacía el historial según la dirección, con la excepción de G2 (el checkpoint suspendido se conserva).
6. Se desactiva `TRANSICION`.
7. Solo entonces se guardan los puntos nuevos de los jugadores (sujetos a su compuerta), ya en el modo nuevo.
- **Ninguna espera asíncrona dentro de la transición.** Si una escritura falla: la transición **no se aborta** (la seguridad del mundo compartido manda), el registro afectado se trata como `PERSONAL` en memoria (RD3), se reintenta la escritura y se registra el error.
- **Muerte entre el fallecimiento y la reaparición:** el modo para el soltado de objetos se decide al **morir** (`keepBelongings`) y el modo para la restauración, al **reaparecer**; la transición no interfiere porque ambos ocurren en el hilo del servidor y comprueban `TRANSICION`. Si cambia el modo entre ambos momentos se aplica la fila «Cualquiera durante `RESTAURANDO`» de §6.11.3.

**11. Incertidumbre: ninguna duda provoca una reversión global (decisión 29).** Regla única: **el mundo solo se revierte si se cumplen a la vez** modo individual, exclusividad cierta, diario válido e íntegro y cliente compatible. Toda incertidumbre se resuelve hacia el alcance **más pequeño**.
| Incertidumbre | Resultado | Nunca |
|---|---|---|
| Exclusividad dudosa (escritura de conversión fallida, datos ausentes, otro jugador posiblemente conectado) | `PERSONAL`: posición y cuerpo | Revertir el mundo; rebobinar inventario, XP o bolsa |
| Validez del diario dudosa (ilegible, ausente, de otra versión) | Sin reversión del mundo; el jugador según RD2 | Aplicar un diario dudoso |
| Cambio de modo en curso | Marca `TRANSICION` (§6.11.10): no se guarda ni se decide nada a medias | Guardar o restaurar bajo un modo indefinido |
| Registro corrupto o de otra versión de esquema | Se conserva el archivo; sin reversión del mundo; caso límite de §6.10 | Borrar el registro; adivinar su contenido |
| Reinicio durante la restauración con alcance ilegible | Se trata como `PERSONAL` | Reanudar como `COMPLETO` |
| Estado de un jugador ilegible (¿espectador? ¿simulado?) | **Se cuenta como jugador activo** (lleva a mundo compartido) | Excluirlo del conteo por duda |
| Jugador simulado no detectado (A5) | Cuenta como jugador (lleva a mundo compartido: lado seguro) | — |
| Cliente incompatible | No se ejecuta la restauración (§6.12.1) | Restaurar sin poder informar el resultado |
Los errores de conteo **hacia «más jugadores»** son seguros (activan el mundo compartido); hacia «menos jugadores» no deben ocurrir.

### 6.12 Resultado de la restauración y `RestoreDonePayload` (decisión 22)

**Estado actual (verificado en `origin/main`, no compilado).** `RestoreDonePayload` es un `record` con un solo `boolean success`; el servidor lo envía con `sendRestoreDone(p, success)`. El cliente (`RestoreDoneClient`) guarda un `Boolean` y `ReviveCinematic` hace `if (r != null) restored = true`: **trata cualquier respuesta, incluso `false`, como restauración terminada**. Además `RbdService.restored(p)` se llama aunque el reaplicado haya fallado. Ese es exactamente el comportamiento que esta decisión prohíbe.

**6.12.0 Definiciones inequívocas de `COMPLETA`, `DEGRADADA` y `FALLIDA` (decisión 29).** Se evalúan siempre sobre la tabla de §6.10 (alcance y modo fijados al iniciar la restauración). Las capas **excluidas** nunca cuentan ni como éxito ni como degradación.
| Resultado | Condición exacta | Registro de suspensión | Aviso al jugador |
|---|---|---|---|
| `COMPLETA` | La verificación (§6.10 regla 2) se superó **y** todo lo que estaba en alcance (obligatorias y complementarias, **incluida la capa 3 en los casos en que aplica**) se restauró; no hay nada omitido | **Se borra** | Retorno normal |
| `DEGRADADA` | La verificación se superó (con las obligatorias del alcance **final**) **y** al menos un elemento que estaba en alcance quedó **omitido**: complemento sin códec o ausente, diario incompleto o que debía existir y falta, o capas del alcance inicial perdidas por un cambio de modo. La capa 3 (hora y clima), complementaria, cuenta como omitida si falló por una causa técnica (decisión 36) | **Se borra** (verificada) | Aviso con las capas omitidas |
| `FALLIDA` **iniciada** | La restauración **ya comenzó** (se escribió `RESTAURANDO` o se creó el trabajo) y **no** se verificó: excepción, obligatoria incompleta, jugador desconectado a mitad de trabajo, caída del servidor | **Se conserva en `RESTAURANDO`** y **se reanuda** (§6.10 regla 4) | Aviso (si el cliente puede recibirlo) |
| `FALLIDA` **no iniciada** | La restauración **nunca comenzó** en este intento: cliente incompatible (§6.12.1), sin punto de retorno, registro ilegible | **Se conserva en la fase en que estaba** (`SUSPENDIDO` o la que tuviera); **no** se escribe `RESTAURANDO` ni se crea trabajo; se espera la **siguiente oportunidad válida** (abajo). Sin registro no hay nada que conservar | Aviso (si el cliente compatible puede recibirlo) |
Invariantes: `COMPLETA` jamás tiene elementos omitidos; `DEGRADADA` jamás ocurre si falla una obligatoria; **ninguna `FALLIDA` borra el registro**; solo el **servidor** decide el resultado; la capa 5 siempre es excluida. **La excepción G7 (§6.11.2b) no se clasifica con estos tres resultados.** **Siguiente oportunidad válida** tras una `FALLIDA` no iniciada: (a) la próxima muerte del jugador con cliente compatible y registro legible, que inicia la restauración desde la fase actual; (b) al unirse con cliente compatible, **solo** si el registro ya estaba en `RESTAURANDO` (restauración iniciada antes), que entonces se reanuda. La distinción iniciada/no iniciada es **interna del servidor** y del registro del servidor; el payload sigue siendo `FALLIDA` (§6.12).

**Diseño.**
| Campo | Contenido |
|---|---|
| `resultado` | `COMPLETA` (0), `DEGRADADA` (1), `FALLIDA` (2). Un `byte`; un valor desconocido se lee como `FALLIDA` |
| `version` | Entero de versión del protocolo (primer campo; §6.12.1) |
| `capasRestauradas` | Máscara de bits (capas 1–5) de lo restaurado |
| `capasExcluidas` | Máscara de bits de lo excluido por alcance o por estar fuera de la implementación inicial (no degrada el resultado; el motivo queda en el registro del servidor) |
| `capasOmitidas` | Máscara de bits de lo que **estaba en alcance** y no se restauró por una causa técnica (determina `DEGRADADA`/`FALLIDA`); `0` con `COMPLETA` |
El servidor es la **única autoridad**: el cliente no calcula el resultado, solo lo muestra. Se reemplaza el `record` y su códec (hoy `writeBoolean`/`readBoolean`) por uno nuevo con identificador propio (§6.12.1).

**Cuándo se envía cada valor (servidor).**
| Caso | Resultado |
|---|---|
| Verificación superada y todo lo del alcance restaurado (§6.12.0) | `COMPLETA` |
| Verificación superada pero algo del alcance quedó **omitido** (§6.12.0) | `DEGRADADA` (con `capasOmitidas`) |
| La verificación no se superó (**iniciada**) o la restauración no llegó a comenzar (**no iniciada**: cliente incompatible, sin punto, registro ilegible) (§6.12.0) | `FALLIDA` |
`COMPLETA` y `DEGRADADA` **no se envían hasta la verificación** de §6.10 regla 2; `FALLIDA` se envía en cuanto se determina (si el cliente compatible puede recibirla). Mientras tanto no hay `COMPLETA`.

**6.12.1 Compatibilidad de protocolo (A3, decisión 26).**
- **Identificador nuevo:** el resultado viaja en un payload con identificador propio (p. ej. `restore_result`) y un campo `version` al inicio; `restore_done` (booleano) deja de enviarse. Así ningún lado puede leer los datos nuevos con el códec viejo.
- **Servidor nuevo, cliente viejo:** `ServerPlayNetworking.canSend(player, TYPE)` es falso porque el cliente no registró el tipo. El servidor lo **detecta**, lo registra una vez en su registro y **lo comunica** al jugador con un mensaje de chat estándar (no depende del mod): «Tu versión del mod es incompatible: no se puede mostrar el resultado del retorno.»
- **Cliente nuevo, servidor viejo:** si llega un `restore_done` heredado (booleano), se trata como **respuesta incompatible**: se informa al jugador y **no** se marca como restaurado, aunque el booleano sea `true`.
- **Versión o resultado desconocido:** `version` distinta de la conocida, o un `resultado` fuera de 0–2, se tratan como `FALLIDA` con el aviso de incompatibilidad; **nunca** como completa.
- **Efecto sobre el registro de suspensión:** ninguna respuesta, mensaje ni desconexión del cliente puede borrar, modificar ni dar por verificado el registro (§6.10 regla 8). Una respuesta incompatible no lo borra y tampoco se usa para darlo por verificado.
- **Política ante un cliente incompatible (decisión 28):**
  1. **No se impide el acceso** al servidor.
  2. **Detección:** al unirse, con `canSend` del tipo del resultado y un saludo de versión del cliente (mecanismo exacto a definir al implementar); se marca al jugador como incompatible en memoria y se re-evalúa al morir.
  3. **No se ejecuta ninguna restauración** para ese jugador (ni `restore()` ni `returnShared`, ni la cinemática de retorno): es una restauración **no iniciada** (§6.12.0). **No se escribe `RESTAURANDO` ni se crea ningún trabajo** que luego haya que reanudar. Su muerte sigue el respawn vainilla, **sin tocar el historial ni el registro**.
  4. **Se informa:** mensaje de chat estándar («No se pudo ejecutar el retorno: tu versión del mod es incompatible con la del servidor.») y entrada en el registro del servidor con `FALLIDA(CLIENTE_INCOMPATIBLE)`.
  5. **El registro persistido se conserva en la fase en que estaba** y la compuerta sigue cerrada. No se declara éxito ni se borra nada hasta que **el servidor** verifique una restauración real. Se espera la **siguiente oportunidad válida** (§6.12.0): la próxima muerte con cliente compatible; o, al unirse con cliente compatible, la reanudación **solo** si el registro ya estaba en `RESTAURANDO` por una restauración iniciada antes.
  6. Un cliente incompatible **no** afecta a los demás jugadores ni al modo del mundo.

**Cliente (comportamiento requerido).**
- `RestoreDoneClient` guarda el resultado (no un booleano) y `consumeRestoreResult()` lo devuelve tipado.
- `ReviveCinematic` marca `restored = true` **solo** con `COMPLETA` y `DEGRADADA`; con `FALLIDA` **no** entra al flujo de éxito: libera el control y muestra el aviso.
- `DEGRADADA` y `FALLIDA` muestran un aviso en español latino, por ejemplo: «El retorno se completó solo en parte.» y «No se pudo completar el retorno.» (textos provisionales). Nunca se muestra la animación o el mensaje de retorno completo para ellos.
- `RbdService.restored(p)` se invoca solo con `COMPLETA` o `DEGRADADA`.
- Un resultado ausente o ilegible se trata como `FALLIDA`, nunca como completo.
- La pantalla «Cuerpo» (§10.1) puede mostrar la última degradación para que el jugador sepa qué faltó.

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
Sección «Cuerpo» (pestaña o tecla propia, sin chocar con las existentes) con un muñeco cúbico de 8 partes coloreadas por estado (sana, lesionada, crítica, perdida con símbolo), nivel de sangre, desangrado, ventanas críticas activas, tratamientos y bolsa de objetos. En el HUD solo: el resumen de salud (barra vainilla proporcional) y, si hay desangrado, un indicador mínimo. Sin elementos permanentes nuevos. Se oculta durante cinemáticas con los servicios del motor (`DirectorClient.hold`).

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

## 11. Decisiones — resueltas; las ambigüedades que siguen abiertas están en §12.6

Las seis decisiones abiertas de la versión 2 quedaron cerradas, y las revisiones 3.1 a 3.7 cerraron otras diecisiete (la 3.9 decidió D1, D2, D6 y parte de D4 y D7, filas 24 y 25):

| # | Tema | Resolución |
|---|---|---|
| 1 | Cicatrización de retorno / desangrado al volver | **Descartada.** El cuerpo (incluidos heridas y desangrado) vuelve **exactamente** como en el checkpoint; los checkpoints se suspenden con una pérdida, por lo que nunca contienen desangrado Grave/Crítico (§6.5). |
| 2 | Mano principal perdida | **Opción A.** Investigación previa obligatoria (§5.2, §12.1). |
| 3 | Tope de pérdidas | **Sin tope artificial.** Solo restricciones naturales (§3.3). |
| 4 | Ventana crítica antes de perder | **Sí, ≈ 2 s** (§3.2). |
| 5 | Salud por parte y tasas de sangrado | **Aceptados como valores iniciales provisionales** (§0.2). |
| 6 | Pierna perdida incluye al pie | **Sí** (§3.3). |
| 7 | R1: reinicio del servidor con una extremidad perdida | **Confirmada** (decisión 14): el último checkpoint válido se conserva en disco; no se sobrescribe; se restaura, se verifica y recién entonces se reactivan los guardados (§6.10). |
| 8 | R12: persistencia independiente | **Confirmada** (decisión 15): solo *attachment* de tránsito; el snapshot de Return by Death manda (§4, §6.7). |
| 9 | R13: suspensión durante bucles y restauraciones | **Aprobada** (decisión 16): sin retroceso, sin guardados, restauración terminada o reanudada de forma segura, política normal tras verificar (§6.4). |
| 10 | R14: persistencia por capas | **Aprobada con condiciones** (decisión 17): orden de capas, sin presentar lo parcial como completo, sin duplicados, registro solo se borra al verificar, degradación detectada e informada; política de entidades e ítems pendiente de aprobación antes de la capa 5 (§6.10). |
| 11 | Un jugador frente a multijugador | **Requisito aprobado** (decisión 18): el cuerpo respeta el modo compartido de `origin/main`; no hay rollback global (§6.11). G1–G7 **confirmados como obligatorios** (decisión 21). |
| 12 | R17: bolsa en mundo compartido | **Resuelta** (decisión 19): bolsa de objetos persistente; solo se entrega lo que entra; nada se elimina, sobrescribe ni suelta (§5.3, §6.11.5). |
| 13 | S1–S6 y capa 5 | Arquitectura **aprobada**; la capa 5 queda **fuera de la implementación inicial** (decisión 20, §6.10). |
| 14 | `RestoreDonePayload` | Transmite `COMPLETA`/`DEGRADADA`/`FALLIDA`; el cliente no trata lo degradado o fallido como completo (decisión 22, §6.12). |
| 15 | Decisiones menores | Liberación de referencias de desconectados; conteo sin espectadores ni simulados; transición atómica (decisión 23, §6.11.8–10). |
| 16 | RD1/A2, RD2, RD3 | RD1 restringido a una sola ruta; RD2 corregida (jugador y mundo separados); RD3 aprobada (decisión 24, §6.11). |
| 17 | A1: significado de `COMPLETA` | Aprobado sobre las capas obligatorias del alcance; capas restauradas, excluidas y omitidas registradas (decisión 25). |
| 18 | A3: compatibilidad de protocolo | **Resuelta** (decisiones 26 y 28, §6.12.1): no se impide el acceso; no se ejecuta una restauración incompatible; se informa; el registro se conserva y solo lo borra la verificación del servidor. |
| 19 | A4: capacidad de la bolsa | **No decidida**: pendiente de especificación (decisión 27). |
| 20 | Clientes incompatibles | Decisión 28 (§6.12.1). |
| 21 | Coherencia entre §5, §6, §11 y §12 | Decisión 29: tabla de capas (§6.10), definiciones de resultado (§6.12.0), tabla de incertidumbres (§6.11.11), regla 8 de §6.10. |
| 22 | Aclaraciones de la 3.6 | A10 condicionada (resuelta en la 3.9, decisión 36); `FALLIDA` iniciada/no iniciada (decisión 30). Su punto sobre G7 fue **corregido en la 3.7** (fila 23). |
| 23 | Correcciones de la 3.7 | G7 es una excepción del retorno normal sin registro, fuera de los resultados del protocolo; regla 8 de §6.10 precisada (decisión 31). |
| 24 | Auditoría de la 3.8 | A4–A10 auditados en §12.7; **sin decisiones**: propuestas D1–D7 pendientes de aprobación. |
| 25 | Resolución de la 3.9 | D1, D2 y D6 decididas; D4 y D7 en parte; D3 y D5 abiertas; nuevo A11 (decisiones 33 a 38, §12.8). |

Decisiones **eliminadas** por contradecir las reglas definitivas: capa persistente de lesiones, invariante I1, la «bolsa persistente» **de lesiones** de la versión 2 (no la bolsa de objetos de la decisión 19), cicatrización de retorno, cinemática de pérdida de extremidad, «primera vez» de las cinemáticas.

---

## 12. Riesgos técnicos pendientes para la implementación

### 12.1 Investigación de `getMainArm` (opción A) — resultado

**Qué se pudo y qué no.** No hay acceso a los fuentes de Minecraft 1.21.11 en este entorno (no se pueden generar con Loom aquí). Lo siguiente combina lo **verificado** en el código del repositorio y en fuentes públicas citadas, y lo que queda como **hipótesis** para confirmar leyendo los fuentes reales (`genSources`) antes de escribir el mixin.

**Verificado**
- En 1.21.11 (documentación de Yarn) `LivingEntity.getMainArm()` es **abstracto** y existe `PlayerLikeEntity.getMainArm()` / `setMainArm(Arm)`: el método ya **no** se declara en la clase del jugador sino en una superclase común (`PlayerLikeEntity` en Yarn; el nombre con las asignaciones de Mojang del proyecto hay que confirmarlo). Un mixin con `@Mixin(Player.class)` sobre `getMainArm` **no es válido**: el objetivo es la superclase. También existe `LivingEntity.getStackInArm(Arm)`. [1][2]
- El jugador guarda la mano principal en un dato sincronizado (`DATA_PLAYER_MAIN_HAND`, byte) que viene de la opción del cliente; **no se guarda en el NBT del jugador** (MC-165016). Por eso, al reconectar, el cliente la vuelve a enviar. [3][4]
- **Corrección 3.8 (verificada en la documentación Yarn de 1.21.11, [7]):** en 1.21.11 el dato sincronizado es `PlayerLikeEntity.MAIN_ARM_ID`, un `TrackedData<Arm>`, y no el byte `DATA_PLAYER_MAIN_HAND` de la fuente [4] (que describe 1.21.3). Además `PlayerLikeEntity` declara `getMainArm()` y `setMainArm(Arm)`. La recomendación de sobrescribir el getter y no el dato no cambia. Nombres Mojang: sin confirmar (§12.7.3).
- Para la lógica de interacción, lo que cuenta son `MAIN_HAND`/`OFF_HAND`, no izquierda/derecha; el brazo principal solo cambia **lo que se ve** (qué brazo se dibuja, de qué lado va la ranura secundaria). [5]
- Hay un antecedente público que separa la «mano principal» del servidor y la del cliente en 1.21.11 (Fake Main Hand, Apache-2.0, solo cliente): muestra que es técnicamente viable. No se estudió su código ni se depende de él. [6]
- En este repositorio solo `weapon/whip/WhipWorld.java` línea 31 lee `getMainArm()` (lado de las partículas del látigo). Las demás interacciones usan `InteractionHand.MAIN_HAND`/`getMainHandItem()`.

**Impacto por área (hipótesis salvo lo indicado)**
| Área | Efecto de sobrescribir el getter |
|---|---|
| Inventario y ranuras | Ninguno: hotbar, ranura 40 e inventario no dependen del brazo principal. |
| Uso de objetos, bloques, entidades | Ninguno en la lógica (usa `MAIN_HAND`/`OFF_HAND`). El cambio es el brazo que balancea y sostiene el ítem. |
| HUD | La ranura secundaria y el indicador de ataque cambian de lado (se calculan con el brazo principal). Esperado y deseable. |
| Primera persona | La mano y el ítem se dibujan del lado del brazo activo. Interacciona con `DirectorHandMixin` (oculta la mano en cinemáticas): sin conflicto, pero hay que probarlo. |
| Modelo y animaciones en tercera persona | El brazo que ataca y sostiene el ítem sigue al getter. El brazo perdido debe ocultarse aparte (mixin del modelo, §5.1). |
| Skins | El getter no cambia el tipo de modelo (fino/grueso); el muñón/manga sí depende de la skin (§5.1). |
| Red | El valor debe ser **idéntico en servidor y en todos los clientes**. No se puede derivar de la opción local del cliente: debe calcularse del **estado corporal replicado** (máscara de partes perdidas). Se sobrescribe el **getter**, no el dato sincronizado: así `updateOptions` del cliente no lo pisa y el retorno por Return by Death lo revierte sin trabajo extra. |
| Otros mods (modpack) | Los que lean el getter acompañan el cambio; los que lean `Options.mainHand` o dibujen brazos por su cuenta lo ignorarán (posible desacuerdo visual). Punchy Moves: caja negra, solo por vías permitidas (§8, §12.2). |
| Código propio | `WhipWorld` usa el getter: con la opción A el látigo saldría del brazo activo (deseable, verificar). |

**Recomendación de alcance (sin cambiar la decisión de fondo).** Sobrescribir el getter **solo cuando el brazo principal original está perdido** (con un solo brazo perdido y el otro sano; con ambos perdidos el jugador muere) y solo para personajes con estado corporal; en el resto de los casos el método devuelve el valor vanilla sin costo adicional (comprobación de una máscara de bits cacheada). No tocar `Options`, el dato sincronizado ni el paquete de opciones del cliente.

**Ajuste derivado a §5.1/§5.3 (a confirmar).** Si el brazo perdido es el principal, la mano principal **sigue siendo la misma ranura** (hotbar) y se dibuja en el brazo que queda; lo que deja de poder usarse es la **mano secundaria** (ranura 40). Entonces el ítem que se mueve al inventario (o a la bolsa, §5.3) es el de la ranura 40, no el de la mano principal. Si el perdido es el brazo secundario, tampoco hay override y también se bloquea la ranura 40. Con la opción A, un solo brazo implica **una sola mano utilizable** en todos los casos.

**Pendiente antes de implementar (confirmaciones en los fuentes reales):** nombre y ubicación exactos del método en las asignaciones del proyecto; lista completa de lectores del getter en cliente y servidor; qué hace `ItemInHandRenderer` con la mano secundaria cuando el brazo del lado opuesto está oculto; comportamiento con escudo, arco, tridente y comida en `OFF_HAND` bloqueada; pruebas con skins finas/gruesas, diestros y zurdos.

### 12.2 Compatibilidad con Punchy Moves (pendiente, solo por vías permitidas)
Conseguir documentación pública, API oficial o autorización expresa del autor; confirmar si ofrece una forma documentada de suprimir un brazo, bloquear un estado de locomoción o detectar cinemáticas; medir en juego el orden de escritura de poses (puede ganar él o nosotros) y su cámara de hombro frente al árbitro.

### 12.3 Lista de riesgos de implementación
| # | Riesgo | Mitigación prevista |
|---|---|---|
| R1 | ~~Reinicio del servidor~~ **Resuelto en el diseño (decisión 14, §6.10).** Persistencia del último checkpoint válido en un registro de suspensión; rehidratación al conectar; fases `SUSPENDIDO`/`RESTAURANDO`. | Riesgo restante de implementación: códecs para los snapshots de otros sistemas y para entidades con `extra`, y el formato del diario en disco (R14). |
| R2 | Orden de eventos en el mismo tick (pérdida + muerte): cerrar la compuerta antes de que pueda morir y de que corra cualquier guardado. | Una sola ruta de daño en el servidor; prueba específica. |
| R3 | Conflictos de cámara entre sistemas y con la cámara de Punchy Moves. | Árbitro único (§9.1) antes de las cinemáticas. |
| R4 | Mixins sobre el modelo del jugador: coste por jugador y fotograma; choque con otros animadores. | Lógica mínima (máscara de bits cacheada); pruebas P1–P10. |
| R5 | `getMainArm` (§12.1). | **Investigado (§12.1).** Mixin sobre la superclase, solo con el brazo principal perdido, derivado del estado corporal replicado; confirmar en los fuentes reales. |
| R6 | Retroceso largo tras una pérdida (hasta el último checkpoint válido, posiblemente lejano). | **Analizado en §12.4**: riesgos y mitigaciones; medir en pruebas. |
| R7 | Diario de bloques durante una suspensión prolongada. | **Analizado en §12.5**: el tope es por segmento y los segmentos fijados crecen sin límite global; propuesta de rotación y segmentos fríos en disco. |
| R8 | Otros servicios que lean/escriban `Rewind.PLAYER_STATE`: el cuerpo es un participante más; sus fallos no deben frenar a los demás (ya garantizado por `PlayerStateRegistry`). | — |
| R9 | `applyPlayer` ajusta la salud vainilla (≥ 1, o la máxima si el checkpoint trae ≤ 0): el resumen debe recalcularse desde las partes después. | `applyDerived` (§4). |
| R10 | Daño de otros mods o `/kill` que salte el reparto. | Estado de reserva: tratarlo como daño al torso. |
| R11 | Mods de salud/animación del modpack que dupliquen sistemas. | `breaks` en `fabric.mod.json`. |
| R12 | ~~Interpretación de «sin persistencia independiente»~~ **Confirmada (decisión 15).** | Regla verificable: el snapshot manda; prueba específica (§13). |
| R13 | ~~Bucle de muertes durante la suspensión~~ **Aprobada (decisión 16, §6.4).** | Prueba específica (§13). |
| R14 | **Aprobada con condiciones (decisión 17, §6.10).** La capa 5 queda **fuera de la implementación inicial** (decisión 20). Pendiente: códecs de entidades `extra` y de otros sistemas (para cuando exista la capa 5), y el resultado `DEGRADADA` en el protocolo (§6.12). | Capas y condiciones de §6.10. |
| R15 | `tickJobs` descarta el trabajo de restauración si el jugador se desconecta más de 200 ticks (`GIVE_UP_TICKS`) y no aplica bloques mientras está desconectado (verificado): los bloques ya sacados del diario quedarían sin revertir. | Con el registro `RESTAURANDO` la restauración debe poder reanudarse (§6.10, regla 4) y el trabajo de bloques no debe depender de que el jugador esté en línea. |
| R16 | **Integración con el modo mundo compartido: G1–G7 de §6.11 son requisitos obligatorios** (decisión 21). | Sin ellos el cuerpo no se recuperaría o se perdería el checkpoint válido al cambiar de modo. Toca `ZeroCheckpoint` (futuro, no ahora). |
| R17 | ~~Bolsa del cuerpo en mundo compartido~~ **Resuelta (decisión 19):** bolsa de objetos persistente del jugador; se entrega solo lo que entra; nada se elimina, sobrescribe ni suelta. | Pruebas en §13. **Capacidad y persistencia pendientes de especificación (A4).** |
| R18 | ~~Conteo de jugadores~~ **Resuelta (decisión 23b y 23c):** espectadores y jugadores simulados no cuentan; la transición es atómica. | Riesgo residual R21 (bots de otros mods) y la ventana entre `JOIN` y `refreshMode` queda cubierta por la marca `TRANSICION`. |
| R19 | Bolsa de objetos persistente: sigue la política de rebobinado del inventario (individual: con el checkpoint; compartido: no). Hay que impedir que un objeto retirado de la bolsa se pierda o duplique entre ambos modos. | Clave `"bolsa"` en `PLAYER_STATE` solo en registros `COMPLETO`; movimiento atómico; pruebas de §13. |
| R20 | Sin capa 5, un registro `COMPLETO` rehidratado carece de snapshot de entidades: los objetos de la muerte quedarían en el suelo y se sumarían al inventario restaurado. | RD1, **limitado a esa única ruta** (§6.11.6). |
| R21 | Jugadores simulados de otros mods que no usan `FakePlayer` de Fabric podrían contarse como activos. | Detección adicional pendiente (A5). |

### 12.4 R6 — Rollback largo: riesgos y cómo evitar inconsistencias

**Alcance:** todo lo de esta sección y de §12.5 corresponde al **modo individual**. En mundo compartido no hay rollback del mundo (§6.11). Las filas e y f se corrigieron en la revisión 3.2.

**Cómo funciona hoy (verificado en `ZeroCheckpoint.java`, `BlockJournal.java`, `Rewind.java`).** Al morir: se teletransporta al jugador, se restauran jugador y estado corporal, `takeRevert(seg)` junta **todos** los segmentos desde el del checkpoint hasta el actual (la primera versión de cada posición gana), borra los segmentos más nuevos y deja ese segmento como el actual. Los bloques se aplican en el tick con un presupuesto de 10 ms (`BLOCK_BUDGET_NS`, el reloj se consulta cada 64 operaciones); las entidades se restauran cuando terminan los bloques y pasaron 10 ticks (`ENTITY_DELAY_TICKS`); hasta entonces no se guarda nada (`jobs`). Con una pérdida de extremidad el checkpoint puede ser **mucho más antiguo** que hoy (los 60 s del autoguardado dejan de aplicar), de ahí el riesgo.

| # | Riesgo | Detalle | Mitigación propuesta |
|---|---|---|---|
| a | Duración | Más cambios acumulados → más operaciones y más ticks con el mundo «a medio volver». No hay medición de la velocidad real (`ops/s`). | Medir antes de fijar valores. Mostrar progreso al jugador y mantener la cinemática/ceguera de Return by Death hasta terminar. Ajustar el presupuesto por tick según el tamaño del trabajo (decisión de implementación). |
| b | Chunks lejanos o descargados | **Hipótesis a verificar:** `getBlockState`/`setBlock` sobre una posición en un chunk descargado lo carga de forma síncrona, y un solo chunk puede superar el presupuesto de 10 ms (el reloj se consulta cada 64 operaciones, no por chunk). Una reversión larga puede tocar muchos chunks. | Agrupar las operaciones por chunk y procesar primero las cercanas al jugador; limitar chunks cargados por tick; mantenerlos con un ticket mientras dura el trabajo. |
| c | Radio de las entidades | `Rewind` restaura solo entidades en un radio horizontal de 128 bloques y ±256 en vertical (`RADIUS`, `box()`), con tope de 3.000 mobs y 10.000 ítems. Lo ocurrido fuera (mobs muertos, ítems soltados, mobs creados) **no se revierte**; con un rollback largo el jugador pudo haberse alejado más. | Documentar como límite; no ampliar el radio sin medir. El snapshot parcial ya tiene banderas (`mobsComplete`, `itemsComplete`). |
| d | Hora y clima | `restoreTimeAndWeather` devuelve la hora del día y el clima del checkpoint: un rollback largo produce un salto mayor. | Comunicar en la cinemática de retorno; sin cambios técnicos. |
| e | Jugadores en el mismo mundo | **Corregido en 3.2.** La versión 3.1 describía el `main` local `cbf892a`. En `origin/main` el retorno con 2 o más jugadores **no** revierte el mundo ni descarta los puntos de otros (`refreshMode` borra `history` y el diario al compartir). Lo que queda: el modo individual con un solo jugador conectado. | Ver §6.11. Prueba de entrada y salida de jugadores durante restauraciones. |
| f | Contenedores | Igual que e: en mundo compartido no se revierten; en individual sí (solo hay un jugador conectado). | §6.11. |
| g | Cambios fuera del diario | `BlockJournal.unrecorded(...)` excluye cambios del mundo a propósito (barreras, estructuras del Santuario). Tampoco hay diario de avances, marcadores u otros sistemas fuera de `PLAYER_STATE`. | Es la regla vigente; el cuerpo es un participante más de `PLAYER_STATE`. |
| h | Muerte durante la restauración | `finishPendingBlocks` termina de golpe los bloques pendientes antes de una nueva restauración (verificado). Con un trabajo muy largo ese «de golpe» puede congelar el servidor un momento. | Mantener el comportamiento; aplicar en lotes si la medición lo exige. La fase `RESTAURANDO` queda vigente hasta verificar la última. |
| i | Excepción en el trabajo | Un error en `tickJobs` hace `it.remove()` y avisa «falló» al cliente (verificado); hoy eso deja el trabajo descartado sin reintento. | El registro no se borra (§6.10 regla 2); se reintenta o se conserva la compuerta cerrada. |
| j | Jugador desconectado | Ver R15: el trabajo ni avanza ni sobrevive a 200 ticks sin el jugador. | Aplicar bloques sin depender del jugador; reanudar con el registro persistido. |
| k | `restore()` con excepción | El `catch` registra y sigue; sin `Job` el cliente recibe «falló». | Igual que i: la compuerta queda cerrada porque el registro persiste. |
| l | Restauración parcial del cuerpo | `applyPlayer` reaplica salud en el tick 3; el cuerpo debe recalcular lo derivado **después** (`applyDerived`, R9). | Orden fijo; verificación (ii) de §6.10. |

**Criterio de aceptación para pruebas (§13):** tras un retorno largo, bloques y contenedores del área igualan los del checkpoint, el cuerpo es idéntico al snapshot, los guardados normales reanudan solo después de la verificación y no hay ítems duplicados.

### 12.5 R7 — Diario de bloques en una suspensión prolongada

**Qué dice realmente el código (verificado).** `MAX_ENTRIES` (4.000.000) es el tope **por segmento**, no total: `capture()` compara `seg.count` con el tope. Cada posición se registra una vez por segmento (la primera vez que cambia). Al llenarse, imprime un aviso **una sola vez** y deja de registrar: los cambios posteriores quedan **fuera** del diario y un retorno **no los revierte**, sin ninguna señal al jugador. Cada `Entry` guarda un `BlockState` y, si hay entidad de bloque, su NBT completo (`saveWithFullMetadata`). Las entradas viven en un `HashMap<Long, Entry>` por dimensión: **estimación, no medida:** del orden de cientos de bytes por entrada con NBT, es decir, un segmento lleno podría ocupar cientos de MB.

**Cómo se agrava con la suspensión.**
1. *Un jugador:* sin guardados no se abre un segmento nuevo (`startSegment` solo lo llama `Rewind.capture`, o sea `save()`), así que **un único segmento** crece hasta el tope y luego los cambios se pierden en silencio.
2. *Varios jugadores:* con el `main` local (`cbf892a`) `prune(keep)` conservaba todos los segmentos desde el más viejo referenciado por algún checkpoint, y el total no tenía tope. **Corregido en 3.2:** en `origin/main` el modo compartido vacía el historial y el diario, así que ese crecimiento no ocurre con 2 o más jugadores. Queda el caso de **un jugador conectado con checkpoints de jugadores desconectados** aún en `history` (su segmento antiguo fija la memoria): **resuelto en 3.3 (decisión 23a, §6.11.8):** al desconectarse un jugador sus checkpoints pierden la referencia al diario y el registro de suspensión conserva su persistencia en disco.

**Propuesta (a decidir en implementación; no se implementa).**
1. **Rotación sin checkpoint:** mientras exista un registro de suspensión, abrir periódicamente un segmento nuevo **sin** crear checkpoint (solo el diario). `takeRevert` ya junta todos los segmentos desde el del checkpoint, así que el retorno no cambia; y `prune` no los toca porque están después del referenciado.
2. **Segmentos fríos a disco:** serializar a disco los segmentos que no son el actual y liberarlos de memoria; cargarlos de forma diferida solo en `takeRevert`. Es el mismo formato de §6.10 (paleta de estados, dimensión por clave, NBT de entidades de bloque). Esto limita la memoria al segmento actual y de paso hace que el diario sobreviva al reinicio.
3. **Tope total en disco configurable** (valor a decidir; propiedad de sistema como las actuales, p. ej. `mzcheckpoint.journalMax`), con **aviso al jugador** en un umbral previo (p. ej. 75 %, provisional) y un **estado «diario incompleto»** visible en el registro si se llega al tope. Al llegar al tope **no** se mata al jugador ni se bloquea el juego: se documenta que lo posterior no se revertirá.
4. **Aviso al llegar al tope por segmento** hoy silencioso: aun sin suspensión conviene marcar el segmento como incompleto.

**Qué se evita:** pérdida silenciosa de reversión de bloques, crecimiento de memoria sin límite y un retorno que deja construcciones a medio revertir.

### 12.6 Ambigüedades técnicas que siguen pendientes (a resolver antes o durante la implementación)
| # | Ambigüedad | Propuesta de este documento |
|---|---|---|
| A1 | ~~¿Puede un retorno individual llamarse `COMPLETA` con la capa 5 fuera?~~ **Aprobado (decisión 25):** `COMPLETA` se evalúa sobre las capas obligatorias del alcance; la capa 5 permanece fuera y figura como excluida; se registran capas restauradas, excluidas y omitidas. | Resuelto (§6.10, §6.12). |
| A2 | ~~RD1: suprimir el soltado de objetos~~ **Aprobado con alcance restringido (decisión 24):** solo registro individual rehidratado sin snapshot de entidades, solo ese jugador. | Resuelto (§6.11.6). La verificación del hook `dropAllDeathLoot` en 1.21.11 sigue pendiente (A7). |
| A3 | ~~Compatibilidad entre versiones del cliente y el servidor~~ **Resuelta (decisiones 26 y 28):** identificador y `version` propios, detección con `canSend` y saludo de versión, aviso al jugador, **no se ejecuta la restauración**, el registro se conserva y no se declara éxito; el acceso al servidor no se impide. | §6.12.1. El mecanismo exacto del saludo de versión se define al implementar. |
| A4 | Capacidad de la bolsa de objetos. | **No se inventa ningún límite.** Implicaciones sin especificar: tamaño del *attachment* en los datos del jugador; cada checkpoint individual copia la bolsa (historial de hasta 10 puntos más el registro de suspensión), de modo que memoria y disco crecen con su contenido; el registro persistido la incluye; `copyOnDeath` la copia en cada muerte. **Capacidad y persistencia siguen pendientes de especificación.** **Auditado en 3.8 (§12.7.7): propuesta D7 pendiente de aprobación.** **Actualizado en 3.9 (D7, decisión 37): capacidad derivada de las vías de entrada, aprobada; falta la armadura de piernas y pies (A11) y confirmar P-A4.2/P-A4.3 (§12.8.6).** |
| A5 | Detección de jugadores simulados de mods que no usan `FakePlayer` de Fabric. | Pendiente; mientras tanto contarían como jugadores. **Pendiente; no se asume ninguna solución.** **Auditado en 3.8 (§12.7.1): propuesta D1 pendiente de aprobación.** **Decidido en 3.9 (D1, decisión 33): P-A5.1 + P-A5.2; salvaguardas por revisar (§12.8.1).** |
| A6 | Forma exacta de restaurar una sola clave de `PlayerStateRegistry` (G1): hoy `restore(...)` recorre todos los participantes. | Agregar una variante por clave o filtrar por conjunto de claves; verificar la API al implementar. **Pendiente; no se asume ninguna solución.** **Auditado en 3.8 (§12.7.2): propuesta D2 pendiente de aprobación.** **Decidido en 3.9 (D2, decisión 34): P-A6.2.** |
| A7 | Hipótesis de `getMainArm`, de chunks (§12.1, §12.4 fila b) y del *hook* `dropAllDeathLoot` (RD1) aún no confirmadas contra los fuentes de 1.21.11. | Confirmar con `genSources` antes de implementar. **Pendiente; no se asume ninguna solución.** **Auditado en 3.8 (§12.7.3): propuesta D3 pendiente de aprobación. No cerrable sin los fuentes reales.** **3.9 (D3): sigue ABIERTO; ningún mixin con nombres Yarn; lista de verificación en §12.8.2.** |
| A8 | Valores provisionales (salud por parte, tasas de sangrado, umbral de sangre, textos de avisos). | Se calibran en pruebas de juego posteriores a la implementación. **Pendiente; no se asume ninguna solución.** **Auditado en 3.8 (§12.7.4): propuesta D4 pendiente de aprobación.** **Decidido en parte en 3.9 (D4, decisión 35): archivo de balance y claves aprobados; falta evaluar el español latino; valores provisionales (§12.8.3).** |
| A9 | *(Informativo, nuevo en 3.4)* Duplicación residual al rebobinar inventario sin revertir el mundo cuando no hay diario válido. | Comportamiento actual de `restore()`; no se cambia aquí. Decidir más adelante si se acepta o se corrige. **Auditado en 3.8 (§12.7.5): propuesta D5 pendiente de aprobación. Se detectó además el riesgo de pérdida.** **3.9 (D5): sigue ABIERTO; la aceptación definitiva NO se aprueba; seis opciones evaluadas en §12.8.4.** |
| ~~A10~~ | ~~¿Se restauran hora y clima cuando no hay diario válido, y qué clasificación tiene la capa 3?~~ **Resuelto (decisión 36, D6):** opción A; se restauran con o sin diario válido y la capa 3 es **complementaria**. | Resuelto (§6.10, §12.8.5). Requisito derivado: `restoreTimeAndWeather` debe informar su fallo. |
| A11 | *(Nuevo en 3.9)* Armadura u otros objetos al perder una pierna o un pie: ¿entran a la bolsa o siguen equipados? §5.3 solo define la entrada por la ranura 40 al perder un brazo. | **Pendiente.** No se presupone ninguna vía de entrada (§12.8.6). |

### 12.7 Auditoría de A4–A10 (revisión 3.8): hechos, propuestas y decisiones

**Estado tras la 3.9:** esta sección es la **auditoría de la 3.8** y se conserva tal cual; el resultado de cada decisión está en **§12.8**.

**Alcance y método.** Esta sección audita los pendientes A4 a A10 **sin tomar ninguna decisión y sin marcar nada como resuelto**: cada punto separa hechos verificados, propuestas, decisiones que requieren aprobación y limitaciones. No cambia ninguna decisión aprobada hasta la 3.7. Leyenda de evidencia: **[C]** código de `origin/main` (`d845d15`) leído, no compilado ni ejecutado; **[R]** configuración del repositorio; **[W]** documentación pública citada en «Fuentes»; **[H]** hipótesis **no** verificada; **[P]** propuesta; **[D]** decisión que requiere aprobación.

**Limitación de entorno (afecta a A7 y a todo lo marcado [H]).** Desde este entorno `maven.fabricmc.net` y `piston-meta.mojang.com` responden 403 del proxy; no hay cachés locales de Gradle/Loom ni fuentes de Minecraft. **No se pudo ejecutar `genSources`** ni leer el juego con nombres Mojang. Solo se pudo consultar la documentación Yarn de 1.21.11 publicada en la web, que usa nombres Yarn (distintos de los Mojang que usa este proyecto).

**Resumen de estado**
| Pendiente | ¿Cerrable solo con documentación? | Qué falta |
|---|---|---|
| A4 bolsa | Sí, tras la decisión **D7** | Aprobar el criterio de capacidad (§12.7.7) |
| A5 simulados | No: requiere la decisión **D1** | Elegir el mecanismo de detección (§12.7.1) |
| A6 clave única | Sí, tras la decisión **D2** | Elegir la variante (§12.7.2) |
| A7 hooks y APIs | **No**: requiere leer los fuentes reales | Ejecutar `genSources` fuera de este entorno (**D3**) |
| A8 valores y mensajes | Parcial, tras la decisión **D4** | Marco de calibración y estrategia de idioma (§12.7.4) |
| A9 duplicación residual | Sí, tras la decisión **D5** | Aceptar o mitigar (§12.7.5) |
| A10 hora y clima | Sí, tras la decisión **D6** | Elegir la opción A, B o C (§12.7.6) |

#### 12.7.1 A5 — Jugadores simulados de otros mods
**Hechos verificados**
- **[C]** `refreshMode` cuenta `server.getPlayerList().getPlayers().size()` (más uno si `joining` aún no está en la lista); no excluye espectadores ni simulados. El mismo archivo ya consulta `player.isSpectator()` en otro punto, así que esa consulta no es nueva.
- **[C]** Todo el estado de checkpoints se indexa por UUID (`history`, `safePoints`, `jobs`, `loopPending`, `noSaveUntilTick`).
- **[W]** La documentación de Fabric API describe `FakePlayer` como «`ServerPlayerEntity` que no es un jugador humano», recomienda detectarlo con `player instanceof FakePlayer` y recomienda que un jugador simulado use **el UUID de su jugador humano dueño** (con otro nombre). Es la documentación de Fabric API 0.129.0+1.21.8; **[H]** no se comprobó en 0.141.1+1.21.11, que es la versión del proyecto.
- **[W]** Los bots de mods tipo Carpet existen como jugadores que el servidor trata como reales, y hay mods que agregan su **propia** exclusión de bots (por ejemplo, ignorarlos al saltar la noche): no hay un criterio universal. **No** se verificó la clase concreta de ningún mod externo, y **no** se debe importar ni analizar (decisión 11, regla 9 de esta tarea).
- **Consecuencia derivada de [C] y [W] (razonada, no probada):** un `FakePlayer` con el UUID de su dueño **colisionaría** con el estado del dueño en todos esos mapas (un guardado o una muerte del bot tocaría el historial del dueño).

**Propuestas**
| # | Propuesta | Ventajas | Riesgos | Impacto en Return by Death |
|---|---|---|---|---|
| P-A5.1 | Todo `FakePlayer` (`instanceof`) queda fuera del conteo, de `save()`, de `AFTER_DEATH`/Return by Death y del cuerpo y la bolsa | Consecuencia directa de la decisión 23b; evita la colisión de UUID | `FakePlayer` en 0.141.1+1.21.11 sin comprobar [H] | Ninguno sobre las reglas; solo cambia a quién se considera jugador |
| P-A5.2 | Lista de exclusión **configurable** por el operador (nombres y/o UUID) para bots que no usan `FakePlayer` | Cubre cualquier mod sin dependencias ni suposiciones sobre su interior | Un error humano excluye a una persona real (queda sin Return by Death; respawn vainilla) | Ninguno sobre las reglas |
| P-A5.3 | Método público para que otros mods (sin que nosotros dependamos de ellos) se marquen como simulados | Detección exacta cuando el otro mod coopera | Amplía la superficie de API; depende de que el otro mod lo llame | Ninguno |
| P-A5.4 | Heurística sobre la conexión de red del jugador | Sin configuración | **Descartada:** no verificada en 1.21.11 y frágil | — |
- Un bot no detectado fuerza el modo compartido (lado seguro, §6.11.11): el jugador solo pierde la reversión del mundo. Mitigación propuesta: registrar en el log del servidor la lista de jugadores contados al cambiar de modo.
- **[D] D1:** elegir entre P-A5.1 solo, P-A5.1 + P-A5.2 (**recomendada**) o P-A5.1 + P-A5.2 + P-A5.3. **Estado: abierto.** R21 sigue vigente hasta decidirse.

#### 12.7.2 A6 — Restaurar una sola clave de `PlayerStateRegistry`
**Hechos verificados**
- **[C]** `PlayerStateRegistry.restore(player, snapshot, onError)` recorre los participantes registrados y, para cada `id`, toma `snapshot.get(id)`; si es `null` **lo omite sin avisar**. Con el código actual, pasar un mapa que solo contenga `"body"` restaura **únicamente** el cuerpo, sin modificar la clase.
- **[C]** `Rewind.restorePlayer(WorldSnap, ServerPlayer)` toma el mapa de un `WorldSnap` (`s.player`). `SafePoint` (dimensión, posición, rotación, `gameTime`) no tiene `WorldSnap`: la ruta compartida necesita **su propio** mapa de snapshots (hoy no existe).
- **[C]** `capture` descarta los snapshots `null` y solo registra en el log las excepciones; `restore` registra y sigue, y es `void`. Hoy **no se puede saber desde fuera** si un participante falló o faltaba.
- **[C]** La clase no usa clases de Minecraft («para poder probarla por separado»): se puede probar sin el juego.
- El `BodyState` restaurado se compara directamente con el snapshot (§6.10 regla 2, punto ii), así que la verificación del cuerpo no depende de lo que informe el registro.

**Propuestas**
| # | Propuesta | Ventajas | Riesgos / límites |
|---|---|---|---|
| P-A6.1 | Filtrar el mapa en el punto de llamada (`Map.of("body", s)`) | Cero cambios de API | No informa fallos ni ausencias; no ayuda a la detección de códecs faltantes (R14, condición 4) |
| P-A6.2 | Sobrecarga **aditiva** `restoreOnly(player, snapshot, ids, onError)` que devuelve el conjunto de ids fallidos o ausentes (y una variante de `capture` que informa fallos) | Permite `DEGRADADA` con motivo; probable sin Minecraft; `restore`/`capture` existentes no cambian (`powers` y `guiltywhip` quedan igual) | Superficie de API nueva en una clase compartida |
| P-A6.3 | Registro aparte para el cuerpo | — | **Rechazada:** duplica sistemas (decisión 13) y saca al cuerpo de `PLAYER_STATE` |
- **Impacto en Return by Death:** ninguno en el recorrido de `restore()` individual, que sigue llamando al `restore` completo. Las variantes solo se usan en la ruta `PERSONAL`/compartida (G1).
- **[D] D2:** P-A6.2 (**recomendada**) o P-A6.1. **Estado: abierto.**

#### 12.7.3 A7 — Hooks y APIs reales de Minecraft 1.21.11
| Ítem | Estado | Evidencia y límites |
|---|---|---|
| Ubicación de `getMainArm` | **Verificado [W]** en nombres Yarn | Yarn 1.21.11+build.4: `LivingEntity.getMainArm()` es abstracto; `PlayerLikeEntity` declara `getMainArm()`, `setMainArm(Arm)`, `MAIN_ARM` y `MAIN_ARM_ID` (`TrackedData<Arm>`); `SyncedClientOptions` lleva `mainArm`. Se confirma que un mixin sobre la clase del jugador **no** es válido para este método |
| Dato sincronizado de la mano principal | **Corrección a §12.1** | En 1.21.11 es un `TrackedData<Arm>`, no el byte `DATA_PLAYER_MAIN_HAND` (esa fuente [4] era de 1.21.3). No cambia la recomendación de sobrescribir el getter y no el dato |
| Nombre Mojang de `PlayerLikeEntity` y del método | **[H] sin confirmar** | El proyecto usa nombres Mojang (`net.minecraft.server.level.ServerPlayer`); el mixin debe escribirse con ellos y Yarn no los da |
| Lectores de `getMainArm` en cliente y servidor | **[H]** | Requiere los fuentes |
| Chunks (§12.4, fila b) | **[H]** | No se pudo verificar si leer o escribir bloques en un chunk descargado lo carga de forma síncrona. Requiere leer los fuentes |
| `dropAllDeathLoot` | **Parcial** | **[W]** Yarn declara `protected void drop(ServerWorld, DamageSource)`, dos `dropLoot`, `dropEquipment(ServerWorld, DamageSource, boolean)`, `dropInventory(ServerWorld)` y `dropExperience(ServerWorld, Entity)`. La forma `(mundo, DamageSource)` coincide con la del mixin existente, pero **eso no confirma el nombre Mojang `dropAllDeathLoot`** **[H]**. **[R]** `mzcheckpoint.mixins.json` tiene `"required": true` y `"injectors": {"defaultRequire": 1}`: si el nombre no existe, el mixin **falla al cargar** (no queda inactivo en silencio), así que el error se vería en el primer arranque |
| Si `ServerPlayer` sobrescribe o llama de otra forma al soltado | **[H]** | De ello depende que un `@Inject` en `LivingEntity` se ejecute para jugadores |
| Relojes de mundo | **[W]** | Los relojes de mundo y marcadores de tiempo se introdujeron en 26.1 (changelog de la snapshot 3), no en 1.21.11; solo importa para una futura migración (A10) |

**Propuestas**
- **P-A7.1** Quien tenga red ejecuta `./gradlew genSources` y busca los nombres exactos (la ruta de la caché de Loom y los comandos exactos **no** se verificaron aquí):
  `grep -rn "dropAllDeathLoot" <fuentes>/net/minecraft/world/entity/LivingEntity.java <fuentes>/net/minecraft/server/level/ServerPlayer.java <fuentes>/net/minecraft/world/entity/player/Player.java` y `grep -rn "getMainArm" <fuentes>/net/minecraft/world/entity/`. Los resultados se anotan aquí como **verificado [S]** con archivo y firma.
- **P-A7.2** Un paso de CI que genere los fuentes y publique el listado de firmas (cambia el workflow: fuera del alcance actual).
- **P-A7.3** Si `dropAllDeathLoot` no existe o no se ejecuta para jugadores, se evaluará entonces la alternativa (inyectar en el método real de `ServerPlayer`, o apoyarse en la condición de `keepInventory` si los fuentes confirman que el soltado la consulta). **No se elige ahora** ni se supone cómo funciona.
- **[D] D3:** indicar quién verifica (por ejemplo, tú ejecutas `genSources` y me envías las salidas de `grep`, o se habilitan esos hosts para este entorno). **A7 no puede cerrarse sin esa evidencia.**

#### 12.7.4 A8 — Valores provisionales, sangrado y mensajes
**Hechos verificados**
- **Aritmética de §0.2 y §5.5:** 8 + 12 + 2×6 + 2×8 + 2×4 = **56** (coincide). Tiempo hasta 0 % sin tratar: 100 / 0,2 = 500 s ≈ 8 min 20 s (coincide con «≈ 8 min»); 100 / 1,3 ≈ 77 s (coincide con «≈ 80 s»); 100 / 0,5 = **200 s = 3 min 20 s**, no «≈ 3,5 min». Es un **error de cálculo en el documento**, corregido en la 3.8 en la tabla de §5.5 (no cambia ningún valor, solo el tiempo derivado).
- **[C]** Los archivos de idioma existentes son `en_us.json` y `es_es.json`; ZeroCheckpoint envía algunos mensajes con `Component.literal`.
- **[H]** Comportamiento vainilla conocido, **no verificado aquí**: un cliente cuyo idioma no tiene archivo (por ejemplo `es_mx` o `es_ar`) usa el texto de `en_us`. Si es así, los jugadores latinoamericanos verían los textos nuevos en inglés aunque el contenido de `es_es.json` sea latino.

**Catálogo de mensajes del diseño (textos provisionales, español latino; nada está implementado)**
| Clave propuesta | Texto provisional | Origen |
|---|---|---|
| `body.save_denied` | No puedes guardar un punto de retorno con el cuerpo herido. | §6.3 |
| `mode.transition` | Espera un momento: el servidor está cambiando de modo. | §6.11.10 |
| `restore.degraded` | El retorno se completó solo en parte. | §6.12 |
| `restore.failed` | No se pudo completar el retorno. | §6.12 |
| `protocol.incompatible_result` | Tu versión del mod es incompatible: no se puede mostrar el resultado del retorno. | §6.12.1 |
| `protocol.incompatible_restore` | No se pudo ejecutar el retorno: tu versión del mod es incompatible con la del servidor. | §6.12.1 |

**Propuestas**
- **P-A8.1** Los valores siguen siendo **provisionales** (decisión de §0.2) y se guardan en **un solo archivo de datos** de balance (salud por parte, tasas, ventana, umbral de sangre, refracción) para calibrar sin recompilar. Los valores iniciales son los de §0.2.
- **P-A8.2** Los mensajes se definen como **claves de traducción** (catálogo de arriba) y no como texto fijo.
- **P-A8.3** Estrategia de idioma: decidir qué archivos de idioma reciben las claves nuevas para que los clientes latinoamericanos las vean en español.
- **Riesgos:** un archivo de balance editable permite valores absurdos (mitigación: límites mínimos y máximos validados al cargar). **Impacto en Return by Death:** ninguno.
- **[D] D4:** aprobar P-A8.1 y P-A8.2, y decidir P-A8.3. Los **valores numéricos** siguen sin decidirse a propósito. **Estado: abierto.**

#### 12.7.5 A9 — Duplicación residual (y pérdida) sin rollback del mundo
**Hechos verificados**
- **[C]** `restore()` aplica el inventario del checkpoint (`applyPlayer`) **siempre**; si `BlockJournal.has(seg)` es falso solo lo registra («el diario de ese checkpoint ya no existe: no se revierten bloques»).
- **[C]** `tickJobs` trata `ops == null` como «bloques terminados», así que la restauración de entidades (`Rewind.restoreEntities`) **también corre sin diario**.
- **Hallazgo nuevo (razonado a partir de [C]; no probado en juego):** el riesgo no es solo de **duplicación**. Si un objeto estaba en un contenedor en el checkpoint y el jugador lo sacó después, al morir el inventario vuelve sin el objeto, el contenedor (sin revertir) ya no lo tiene y el objeto soltado en la muerte lo elimina la restauración de entidades si está dentro del radio: el objeto **se pierde**. La 3.4 solo describía la duplicación.

**Propuestas**
| # | Propuesta | Evaluación |
|---|---|---|
| P-A9.1 | **Aceptar y documentar** el comportamiento actual, con una entrada en el log y un aviso informativo al jugador cuando el mundo no se revirtió | Sin cambios en Return by Death; honesto sobre el límite |
| P-A9.2 | No rebobinar el inventario cuando no hay diario válido | **No proponible:** contradice RD2 (aprobada) |
| P-A9.3 | Registrar los contenedores que toca el jugador | Coste y complejidad altos; **descartada** |
| P-A9.4 | Reducir los casos reales: con la rotación y los segmentos fríos de §12.5, el diario existe más tiempo | Complementaria, no resuelve el caso residual |
- **[D] D5:** P-A9.1 (**recomendada**, con P-A9.4 como mejora independiente). **Estado: abierto.**

#### 12.7.6 A10 — Hora y clima
**Hechos verificados**
- **[C]** `restore()` llama a `Rewind.restoreTimeAndWeather(server, cp.world())` **siempre**, justo después de `applyPlayer` y **antes** de comprobar si hay diario: en modo individual la hora y el clima vuelven con o sin diario.
- **[C]** Restaura la hora solo del **Overworld** (`server.overworld()`), si el snapshot la tiene (`dayTime >= 0`), y el clima con una duración fija de 12000 ticks; si el encuentro de la Ballena Blanca ya terminó y el snapshot llovía, **no** restaura la lluvia.
- **[C]** La función es `void` y captura cualquier excepción con un aviso en el log: hoy **no puede informar un fallo**, así que no podría ser una capa «obligatoria» sin cambiar su contrato.
- **Tensión documental detectada:** la fila 2 de §6.11.4b dice «Mundo: no se revierte» para el caso sin diario, pero el código actual **sí** revierte la hora y el clima en ese caso.

**Opciones**
| Opción | Qué hace | Ventajas | Riesgos / impacto en Return by Death |
|---|---|---|---|
| **A** (**recomendada**) | Mantener el comportamiento actual en `COMPLETO`, con o sin diario; clasificar la capa 3 como **complementaria** (su fallo daría `DEGRADADA`; requiere que la función informe fallos) | No cambia el flujo vigente de Return by Death | La hora y el clima vuelven aunque los bloques no; hay que ajustar la redacción «no se revierte» de §6.11.4b |
| B | Restaurar hora y clima solo con diario válido | Alinea con «el mundo solo se revierte si…» (§6.11.11) | **Cambia** el comportamiento actual de `restore()` en el caso sin diario |
| C | Dejar el estado actual: capa condicionada, sin decidir | No toca nada | A10 queda abierta |
- **[D] D6:** elegir A, B o C. En el modo `PERSONAL` y el mundo compartido la hora y el clima **no se tocan** en ninguna opción (aprobado).

#### 12.7.7 A4 — Capacidad, persistencia y recuperación de la bolsa
**Hechos verificados**
- **[C]** El proyecto ya usa *attachments* persistentes con `copyOnDeath` (`PowerService`, `Encyclopedia`).
- **[C]** Cada `Checkpoint` individual copia **todas** las pilas del inventario (`HISTORY_SIZE = 10`), y `PlayerStateRegistry` exige snapshots inmutables.
- **Del propio diseño (§5.3):** la **única** vía de entrada a la bolsa definida es el objeto de la ranura 40 al perder un brazo. Como perder ambos brazos mata (§3.3), por esa vía **entra como máximo una pila por pérdida y por ciclo**. La bolsa se vacía hacia el inventario al recuperar la extremidad, y en modo individual vuelve al estado del checkpoint.
- **Laguna del diseño (no se resuelve aquí):** §5.3 no dice qué ocurre con la armadura u otros objetos al perder una pierna o un pie. Si alguna vez entraran a la bolsa, la capacidad dejaría de estar acotada por las rutas actuales.
- **[H]** Sin verificar: el límite real de tamaño de los datos del jugador y qué hace Fabric API si el códec de un *attachment* falla al leerlo.

**Propuestas**
- **P-A4.1 (criterio, sin número arbitrario):** la bolsa **no tiene un límite fijo**; su capacidad queda **derivada de sus rutas de entrada**. Cada ruta debe declarar cuántas pilas puede aportar (hoy: una por pérdida de brazo) y **toda ruta nueva requiere aprobación**. No se elimina, sobrescribe ni suelta nada (decisión 19).
- **P-A4.2 (persistencia):** códec con versión de esquema; clave `"bolsa"` solo en registros `COMPLETO`. **Si el códec falla al leer, no se descarta el contenido**: se conserva el dato crudo y se avisa (el comportamiento de Fabric API ante ese fallo es **[H]**, por verificar).
- **P-A4.3 (recuperación):** entrega solo de lo que entra, el resto permanece (ya aprobado); mantener un registro en el log de cada entrega parcial.
- **Riesgos:** si una ruta futura agrega objetos sin acotar, memoria y disco crecen (la bolsa se copia en hasta 10 checkpoints más el registro persistido y en cada `copyOnDeath`). **Impacto en Return by Death:** ninguno sobre las reglas aprobadas.
- **[D] D7:** aprobar P-A4.1 a P-A4.3, y decir si la armadura de piernas y pies debe tener una regla propia (laguna). **Estado: abierto.**

#### 12.7.8 Decisiones que requieren tu aprobación
| # | Tema | Opciones | Recomendación |
|---|---|---|---|
| D1 | A5 detección de simulados | P-A5.1 / +P-A5.2 / +P-A5.3 | P-A5.1 + P-A5.2 |
| D2 | A6 restauración de una clave | P-A6.1 / P-A6.2 | P-A6.2 |
| D3 | A7 quién verifica los fuentes | Usuario con `genSources` / habilitar hosts | Cualquiera de las dos; sin evidencia A7 sigue abierto |
| D4 | A8 marco de balance, mensajes e idioma | P-A8.1, P-A8.2, P-A8.3 | Aprobar P-A8.1 y P-A8.2; decidir P-A8.3 |
| D5 | A9 duplicación y pérdida residual | P-A9.1 / mitigar | P-A9.1 |
| D6 | A10 hora y clima | A / B / C | A |
| D7 | A4 bolsa | P-A4.1 a P-A4.3 + laguna de armadura | Aprobar |
*(Texto de la 3.8; sustituido por §12.8: A10 quedó resuelto en la 3.9 y las demás decisiones siguen el estado indicado allí.)*

### 12.8 Resolución de D1–D7 (revisión 3.9)

**Origen.** Esta sección registra lo que **tú indicaste** al revisar la 3.8. La §12.7 se conserva como **auditoría** (3.8) sin cambios; aquí solo se anota el resultado de cada decisión y se desarrollan los puntos que quedaron abiertos. Nada de lo siguiente cambia decisiones aprobadas hasta la 3.7, salvo lo que se indica expresamente para A10 (D6), que era justamente el punto pendiente.

| # | Tema | Resultado | Estado |
|---|---|---|---|
| D1 | A5, bots | Aprobadas **P-A5.1 + P-A5.2**, con cuidado de no excluir jugadores reales por error. **P-A5.3 no se aprueba** | **Decidida** (salvaguardas por revisar, §12.8.1) |
| D2 | A6, clave `"body"` | Aprobada **P-A6.2** (informar fallos en lugar de ocultarlos) | **Decidida** |
| D3 | A7, fuentes 1.21.11 | **No se cierra**: hay que verificar los nombres reales con `genSources` | **Abierta** (§12.8.2) |
| D4 | A8, balance e idiomas | Aprobados el **archivo de datos de balance** y las **claves de traducción**; incluir `es_es` y `en_us`; **evaluar español latino** | **Decidida en parte**; los valores siguen provisionales y el archivo de idioma latino queda por evaluar (§12.8.3) |
| D5 | A9, pérdida y duplicación | **No se aprueba la aceptación definitiva.** Hay que documentar el problema y evaluar una solución compatible con RD2 | **Abierta** (§12.8.4) |
| D6 | A10, hora y clima | Aprobada la **opción A**, documentando claramente que la capa 3 es **complementaria** | **Decidida** (§12.8.5; §6.10 y §6.12.0 actualizados) |
| D7 | A4, bolsa | Aprobada la **capacidad derivada de las vías de entrada**; la armadura de piernas y pies **queda pendiente** | **Decidida en parte**; nuevo pendiente **A11** (§12.8.6) |

#### 12.8.1 D1 — Bots (P-A5.1 + P-A5.2)
- **P-A5.1:** todo `FakePlayer` (`instanceof`) queda fuera del conteo, de `save()`, de `AFTER_DEATH`/Return by Death y del cuerpo y la bolsa. **[H]** La clase en Fabric API 0.141.1+1.21.11 sigue sin comprobarse (se verifica junto con A7).
- **P-A5.2:** lista de exclusión configurable por el operador.
- **Salvaguardas para no excluir a una persona real (propuestas, a confirmar al revisar esta revisión; no decididas):**
  1. La lista admite **UUID exacto** o **nombre exacto**; **sin comodines ni patrones**.
  2. Al iniciar el servidor y en cada cambio de modo se escribe en el log **quién está excluido y quién cuenta**.
  3. Un jugador excluido por la lista que **no es** un `FakePlayer` recibe un **aviso de chat** al conectarse («Estás en la lista de exclusión de simulados: no tendrás Return by Death.»), para que un error se note de inmediato. Texto provisional, español latino.
  4. La lista **nunca** excluye por heurística: solo lo que está escrito en ella.
- **Impacto en Return by Death:** ninguno sobre las reglas; cambia únicamente a quién se considera jugador (decisión 23b). Un bot no detectado sigue contando como jugador (lado seguro, §6.11.11). R21 permanece como riesgo residual.

#### 12.8.2 D3 — Verificación de los fuentes de 1.21.11 (abierta)
- **Regla de proceso aprobada en la práctica por tu revisión:** **no se escribe ningún mixin con nombres Yarn.** El proyecto usa nombres Mojang; un nombre que no coincida hace que el mod **falle al cargar** (`defaultRequire: 1` en `mzcheckpoint.mixins.json`, **[R]**).
- **Bloqueado hasta verificar** (no se implementa nada de esto antes): el mixin sobre `getMainArm` (opción A de la mano principal), el *hook* de `dropAllDeathLoot` de RD1, y cualquier supuesto sobre chunks de §12.4 fila b.
- **Qué hay que confirmar con `genSources` (lista cerrada):** (a) existencia, firma y nivel de acceso de `dropAllDeathLoot` en `LivingEntity` con nombres Mojang; (b) si `ServerPlayer` o `Player` lo sobrescriben o llaman por otra vía; (c) nombre Mojang de la superclase que declara `getMainArm` del jugador y de su setter; (d) lectores de `getMainArm` en cliente y servidor; (e) comportamiento de lectura y escritura de bloques en chunks descargados; (f) que `FakePlayer` exista en la versión de Fabric API del proyecto.
- Los comandos de P-A7.1 (§12.7.3) siguen siendo la vía propuesta. **No se supone ningún resultado.** El estado se mantiene hasta que alguien con acceso de red entregue la salida.

#### 12.8.3 D4 — Balance e idiomas
- **Aprobado:** (1) un archivo de datos de balance con los valores de §0.2 como punto de partida y límites mínimos y máximos validados al cargar; (2) los mensajes como **claves de traducción** (catálogo de §12.7.4); (3) las claves se incluyen en `es_es.json` y `en_us.json`.
- **Por evaluar (no decidido):** un archivo de **español latino** adicional para que los clientes latinoamericanos no caigan en inglés. Falta decidir qué código de idioma usar y qué archivo es la fuente de verdad del texto en español latino. El comportamiento vainilla de caída a `en_us` sigue sin verificarse **[H]**.
- **Regla de redacción vigente:** el texto del mod es español latino neutro (CLAUDE.md); eso aplica al **contenido** sin importar el código del archivo.
- Los **valores numéricos** siguen siendo provisionales por decisión de §0.2.

#### 12.8.4 D5 — Pérdida y duplicación residual (abierta)
**Limitación importante, sin eufemismos.** Cuando un registro o checkpoint individual con exclusividad cierta se restaura **sin diario válido**, el inventario se reemplaza (RD2) pero los contenedores **no** se revierten. Eso produce dos errores opuestos que el jugador no podría entender por sí solo:
- **Duplicación:** un objeto que estaba en el inventario en el checkpoint y que el jugador guardó después en un contenedor vuelve al inventario y sigue en el contenedor.
- **Pérdida:** un objeto que estaba en un contenedor en el checkpoint y que el jugador sacó después desaparece (el inventario vuelve sin él, el contenedor ya no lo tiene y la restauración de entidades elimina el objeto soltado en la muerte si está dentro del radio). Ambos casos están razonados a partir del código leído (§12.7.5); **no se probaron en juego**.

**Cuándo ocurre (del propio diseño):** solo en el caso sin diario válido. Con diario válido (`COMPLETO`) los contenedores se revierten junto con el inventario y no hay pérdida ni duplicación. Las causas documentadas son el retroceso por bucle hacia un checkpoint anterior a una desconexión (§6.11.8) y un diario podado.

**Evaluación de soluciones (ninguna se elige aquí)**
| # | Opción | Qué resuelve | Compatibilidad con RD2 y otras decisiones | Riesgos |
|---|---|---|---|---|
| O1 | Aceptar y documentar | Nada | Compatible | **No aprobada todavía** como definitiva |
| O2 | **Aviso comprensible**, independiente del resultado: un campo informativo que indica «el mundo no se revirtió», y un texto claro al jugador | Que la pérdida o duplicación **no sea una sorpresa**; no las evita | Compatible: **no cambia** `COMPLETA`/`DEGRADADA`/`FALLIDA` ni sus condiciones; requiere un campo nuevo en el protocolo (§6.12) | Hay que cuidar que el cliente no lo lea como degradación. Texto provisional: «El retorno restauró tu inventario, pero no el mundo: los objetos que moviste hacia o desde contenedores pueden no coincidir.» |
| O3 | **Reducir los casos reales:** que el diario exista más tiempo (segmentos fríos y rotación de §12.5; conservar el diario en disco para un checkpoint exclusivo en lugar de solo liberarlo) | Reduce la frecuencia de ambos errores | Compatible con RD2, que queda como último recurso. **Roza la decisión 23a** (liberar referencias de desconectados): conservar el diario **en disco** no contradice «sin perder persistencia», pero habría que confirmarlo | Más disco y complejidad; no elimina el caso |
| O4 | **Conservar lo que se perdería:** antes de reemplazar el inventario, guardar en la bolsa lo que el jugador tenía y no estaba en el checkpoint | Evita la **pérdida** (no la duplicación) | RD2 sigue cumpliéndose (el inventario queda como el del checkpoint); pero **cambia el sentido de Return by Death**: conservaría **toda** ganancia posterior al checkpoint (minería, botín, fabricación), no solo lo sacado de cofres, porque no se puede distinguir. Además depende de poder leer el inventario **antes** de que la muerte lo suelte (orden de eventos **[H]**, sin verificar) | Alto: **requiere tu decisión sobre la semántica de Return by Death** |
| O5 | **Libro de movimientos** entre inventario y contenedores desde el checkpoint (ligero, sin diario de bloques) | Permitiría corregir ambos errores | Compatible en principio; es un sistema nuevo | Alto: engancharse a las ranuras de contenedores (ganchos desconocidos **[H]**); **fuera del alcance inicial** |
| O6 | No retroceder por bucle hacia un checkpoint sin diario válido (quedarse con el más nuevo que sí lo tenga) | Evita llegar al caso por esa vía | **Toca la política de bucle** (R13, decisión 16): requiere revisión explícita | Menos escape del bucle de muertes |
- **Propuesta provisional (no decidida):** O2 como medida mínima y honesta, más O3 como reducción de frecuencia. O4, O5 y O6 se dejan documentadas con su riesgo; **ninguna cambia una decisión aprobada sin tu aprobación**.
- **[D] D5 (reabierta y ampliada):** elegir entre O1 a O6 (se pueden combinar). Mientras tanto A9 sigue **abierta** y no se presenta el comportamiento actual como aceptado.

#### 12.8.5 D6 — Hora y clima: opción A (decidida)
- **Decisión:** se mantiene el comportamiento actual de `restore()` (hora y clima del checkpoint se restauran en modo individual, con o sin diario válido) y la **capa 3 es `COMPLEMENTARIA`**: si se omite por una causa técnica, el resultado es `DEGRADADA`.
- **Qué significa «complementaria» (sin ambigüedad):** no impide verificar ni borrar el registro (no es obligatoria, no produce `FALLIDA`); sí cuenta para `COMPLETA`/`DEGRADADA`; su estado va en `capasRestauradas` o `capasOmitidas`.
- **Exclusión intencional que no es omisión:** si el encuentro de la Ballena Blanca ya terminó y el snapshot llovía, el código actual **no** restaura la lluvia a propósito; eso es una exclusión por regla existente (motivo `EXCLUIDA_POR_REGLA_EXISTENTE`) y **no** degrada. La hora sí se restaura.
- **Requisito derivado para la implementación (no se implementa ahora):** `restoreTimeAndWeather` hoy es `void` y captura las excepciones solo con un aviso en el log **[C]**; para que su fallo cuente como omisión, debe **informarlo** (mismo criterio que A6).
- **Alcance:** en `PERSONAL` y en mundo compartido la hora y el clima **no se tocan** (sin cambios).
- **Qué se actualizó en el documento:** tabla de capas y definiciones de §6.10, §6.11.4 y §6.11.4b, `COMPLETA`/`DEGRADADA` de §6.12.0, la regla transitoria (retirada por haberse decidido A10) y las pruebas.

#### 12.8.6 D7 — Bolsa: capacidad derivada (decidida) y armadura (pendiente)
- **Aprobado:** la bolsa **no tiene un límite fijo**; su capacidad queda **derivada de sus vías de entrada**. Cada vía declara cuántas pilas puede aportar (hoy: **una por pérdida de brazo**) y **toda vía nueva requiere aprobación**. No se elimina, sobrescribe ni suelta nada (decisión 19).
- **Pendiente de tu confirmación:** P-A4.2 (códec con versión de esquema, clave `"bolsa"` solo en `COMPLETO` y conservación del dato crudo si el códec falla) y P-A4.3 (registro de entregas parciales). Tu mensaje no los menciona, así que **no se dan por aprobados**.
- **A11 (nuevo, abierto):** qué ocurre con la armadura u otros objetos al perder una pierna o un pie. Mientras no se decida, **no existe ninguna vía de entrada** a la bolsa por piernas ni pies y no se presupone ninguna.

**Estado tras la 3.9:** decididas D1, D2, D6 y parte de D4 y D7. Abiertas: **A7/D3**, **A9/D5**, **A11**, el archivo de español latino, P-A4.2/P-A4.3 y los valores numéricos (provisionales por diseño).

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

**Pruebas añadidas por la revisión 3.1 (R1, R12, R6, R7, `getMainArm`):**
- *R1:* con una extremidad perdida, guardar y cerrar el servidor, reiniciar y morir → vuelve al mismo checkpoint, mismo cuerpo, sin extremidades perdidas; el registro se borra solo tras la verificación; nada se guarda antes. Caída durante `RESTAURANDO` → se reanuda sin duplicar ítems. Registro corrupto/ausente → caso límite documentado, con aviso.
- *R12:* lesión posterior al checkpoint desaparece al regresar; ningún dato corporal viejo se relee tras restaurar; el *attachment* no cambia el resultado.
- *R6:* retorno largo en mundo con construcciones, cofres y varios jugadores; medir operaciones por segundo y ticks de trabajo; chunks lejanos; desconexión durante el trabajo; muerte durante la restauración.
- *R7:* suspensión prolongada con cambios masivos: la memoria se mantiene acotada, el aviso aparece, y el tope total no pierde reversiones en silencio.
- *`getMainArm`:* brazo principal perdido (diestro y zurdo, skin fina y gruesa): la ranura 40 queda bloqueada, el HUD cambia de lado, el ítem principal se dibuja en el brazo que queda y todos los clientes coinciden; el látigo sale del brazo correcto; al retornar, el brazo original vuelve a ser el principal.

**Pruebas añadidas por la revisión 3.2 (R13, R14 y multijugador):**
- *R13:* con registro vigente: sin retroceso por bucle; ningún guardado por ninguna ruta; segunda muerte durante la restauración → se termina y se vuelve a restaurar sin duplicar; tras verificar, el bucle vuelve a retroceder.
- *R14:* restauración con capa faltante → `DEGRADADA`, aviso al jugador y al registro, el registro solo se borra si las capas obligatorias terminaron; falta de códec detectada; ningún objeto duplicado. (Las pruebas de entidades bajo S1–S6 pertenecen a la capa 5 y **no** forman parte de la implementación inicial.)
- *Multijugador:* dos jugadores; uno pierde un brazo y muere → recupera el brazo; el otro no ve bloques, cofres, entidades, hora ni su inventario/posición alterados; el diario permanece inactivo; entra un segundo jugador durante una suspensión (conversión `COMPLETO`→`PERSONAL`) y sale (vuelta a individual); muerte durante la conversión; reinicio con registro `PERSONAL`; bucle sin punto anterior (`trapped`) con registro; `CheckpointLock` activo y liberado con una compuerta corporal cerrada.

**Pruebas añadidas por la revisión 3.3:**
- *R17:* bolsa con más objetos que huecos → entra solo lo que cabe, el resto queda; nada en el suelo; sobrevive a guardar/cargar, a reinicio y a la muerte; retirar después funciona; individual: la bolsa vuelve con el checkpoint y sin duplicados; compartido: la bolsa no se toca.
- *G1–G7:* una prueba por requisito (ver la lista de §6.11.2).
- *`RestoreDonePayload`:* los tres resultados llegan al cliente; con `DEGRADADA`/`FALLIDA` la cinemática no se da por completa, se muestra el aviso y se libera el control; resultado ilegible → `FALLIDA`.
- *Menores:* un jugador se desconecta (checkpoints sin diario, registro intacto); otro jugador entra con un registro ajeno `COMPLETO` (pasa a `PERSONAL`); espectador o simulado conectado (no cuenta); cambio de modo de juego a espectador; transición con autoguardado, `JOIN` y `/checkpoint` simultáneos (ninguno guarda); fallo de escritura durante la transición (se trata como `PERSONAL`).

**Pruebas añadidas por la revisión 3.4:**
- *RD1:* reinicio con registro `COMPLETO` y muerte → el jugador no suelta objetos y su inventario restaurado coincide con el checkpoint sin duplicados; una muerte normal (sin registro rehidratado) **sigue soltando** como siempre; los mobs y otros jugadores sueltan normalmente; el jugador sale del conjunto al verificar.
- *RD2:* individual con diario liberado → el jugador se restaura completo y el mundo no se revierte; sin exclusividad → solo posición y cuerpo; compartido → sin cambios en inventario ni XP.
- *RD3:* escritura de conversión fallida → se trata como `PERSONAL` y no hay reversión del mundo.
- *A1:* el resultado lista capas restauradas, excluidas (con motivo) y omitidas; la capa 5 aparece siempre como excluida.
- *A3:* cliente sin el payload nuevo (aviso por chat, servidor intacto); `restore_done` heredado, `version` desconocida y `resultado` fuera de rango → aviso de incompatibilidad, nunca «restaurado»; ninguna respuesta del cliente borra un registro.

**Pruebas añadidas por la revisión 3.5 (coherencia):**
- *Prueba negativa de RD1:* muerte normal, mobs, otros jugadores, registro `PERSONAL` y registro sin reinicio **siguen soltando objetos** como siempre; ninguna otra ruta agrega UUID al conjunto de RD1.
- *Incertidumbre:* para cada fila de §6.11.11, la restauración nunca revierte el mundo ni rebobina inventario fuera del alcance permitido.
- *Definiciones:* cada caso de §6.12.0 produce exactamente un resultado; `COMPLETA` sin omitidos, `DEGRADADA` con omitidos y verificación superada, `FALLIDA` con el registro conservado.
- *Cliente incompatible:* acceso permitido; muerte sin restauración, sin cinemática y sin tocar historial ni registro; aviso por chat; con cliente compatible después, la restauración se ejecuta y el registro se borra solo tras la verificación del servidor.
- *Regla 8:* ningún paquete del cliente, desconexión ni respuesta ilegible borra un registro.

**Pruebas añadidas por la revisión 3.6:**
- *A10:* *(sustituida por la 3.9, decisión 36)* con hora y clima restaurados o no, el resultado ya **sí** puede cambiar: ver las pruebas de la 3.9.
- *`FALLIDA` iniciada vs. no iniciada:* cliente incompatible → no se escribe `RESTAURANDO`, no hay trabajo, el registro queda intacto en su fase; excepción a mitad de trabajo o caída del servidor → registro en `RESTAURANDO` y reanudación.
- *G7:* muerte **sin** registro con bucle y un solo punto → sin teletransporte, cuerpo restaurado, **sin** clasificarse como `COMPLETA`/`DEGRADADA`/`FALLIDA`, y el cliente no lo trata como retorno completo; con registro vigente → `trapped` no ocurre y el teletransporte se ejecuta y se verifica.
- *Regla 8:* con `FALLIDA` el registro nunca se borra; se reanuda solo si estaba en `RESTAURANDO`; si no se inició, queda en su fase y no se escribe `RESTAURANDO`.

**Pruebas añadidas por la revisión 3.8 (solo si se aprueban las propuestas correspondientes):**
- *A5:* un `FakePlayer` y un jugador de la lista de exclusión no cuentan para el modo, no guardan, no activan Return by Death y no colisionan por UUID con su dueño; un bot no detectado deja el mundo en modo compartido y queda registrado en el log.
- *A6:* restaurar solo `"body"` no toca `powers` ni `guiltywhip`; una clave ausente o fallida se informa (prueba unitaria, sin Minecraft).
- *A7:* tras `genSources`, cada nombre y firma de §12.7.3 coincide con los fuentes; el servidor arranca con los mixins cargados; el soltado de objetos se cancela solo en la ruta de RD1.
- *A8:* el archivo de balance rechaza valores fuera de rango; cada clave del catálogo existe en los idiomas elegidos.
- *A9:* sin diario válido, el aviso informativo aparece y queda en el log.
- *A10:* según la opción elegida, con y sin diario válido, la hora y el clima se comportan como se definió y su fallo se informa.
- *A4:* una pila al perder un brazo; bolsa sobrevive a guardar, a reinicio y a la muerte; contenido ilegible se conserva y se avisa.

**Pruebas añadidas por la revisión 3.9:**
- *A10 (opción A):* individual exclusivo con diario válido y sin él → hora y clima vuelven del checkpoint; si su restauración falla por una causa técnica, el resultado es `DEGRADADA` con la capa 3 en `capasOmitidas` y el registro se borra; la lluvia omitida por el encuentro de la Ballena terminado **no** degrada; en `PERSONAL` y en mundo compartido la hora y el clima no se tocan.
- *A5:* una persona real incluida por error en la lista de exclusión recibe el aviso al conectarse y queda registrada en el log; la lista no acepta comodines.
- *A6:* restaurar solo `"body"` informa las claves fallidas o ausentes y no toca `powers` ni `guiltywhip`.
- *D5 (si se elige O2):* sin diario válido, el campo informativo «mundo no restaurado» aparece, no cambia el resultado y el cliente no lo lee como degradación.

Nada de esto se ha ejecutado.

---

## Fuentes
- RLCraft Wiki, lista de mods (First Aid, ichttt y TechnikforLife, 1.6.20): https://rlcraft.wiki.gg/wiki/Mod
- First Aid New (port, GPL-3.0): https://modrinth.com/project/first-aid-new y https://www.curseforge.com/minecraft/mc-mods/first-aid-new
- Baidan546's Locational Health (ARR, Fabric 1.21.11): https://modrinth.com/project/FsWDc9mc
- Punchy! Moves (página pública): https://www.curseforge.com/projects/1748527 · licencia ARR del mod.
- [1] Yarn 1.21.11, usos de `Arm` (`LivingEntity.getMainArm()` abstracto, `PlayerLikeEntity.getMainArm/setMainArm`, `LivingEntity.getStackInArm`): https://maven.fabricmc.net/docs/yarn-1.21.11+build.4/net/minecraft/util/class-use/Arm.html
- [2] Yarn 1.21.5, mismo índice (comparación): https://maven.fabricmc.net/docs/yarn-1.21.5+build.1/net/minecraft/util/class-use/Arm.html
- [3] Mojang bug MC-165016 (la mano principal no se guarda en el NBT del jugador): https://bugs-legacy.mojang.com/browse/MC-165016
- [4] mappings.dev 1.21.3, `Player.DATA_PLAYER_MAIN_HAND`: https://mappings.dev/1.21.3/net/minecraft/world/entity/player/Player.html
- [5] Documentación de eventos de Bukkit (la interacción depende de mano principal/secundaria, no de izquierda/derecha): https://william-shi233.gitbook.io/event-listeners/player-wan-jia-shi-jian/playerchangedmainhandevent
- [6] Fake Main Hand (Apache-2.0, 1.21.11, solo cliente), solo como antecedente de viabilidad: https://modrinth.com/mod/fakemainhand
- [7] Yarn 1.21.11+build.4, usos de `Arm` (`PlayerLikeEntity.getMainArm/setMainArm`, `MAIN_ARM_ID: TrackedData<Arm>`, `SyncedClientOptions.mainArm`): https://maven.fabricmc.net/docs/yarn-1.21.11+build.4/net/minecraft/util/class-use/Arm.html
- [8] Yarn 1.21.11+build.4, `LivingEntity` (`drop`, `dropLoot`, `dropEquipment`, `dropInventory`, `dropExperience`, `getMainArm` abstracto): https://maven.fabricmc.net/docs/yarn-1.21.11+build.4/net/minecraft/entity/LivingEntity.html
- [9] Fabric API 0.129.0+1.21.8, `FakePlayer` (detección con `instanceof`, UUID del dueño): https://maven.fabricmc.net/docs/fabric-api-0.129.0+1.21.8/net/fabricmc/fabric/api/entity/FakePlayer.html
- [10] Minecraft 26.1 snapshot 3 (relojes de mundo y marcadores de tiempo, no 1.21.11): https://www.minecraft.net/article/minecraft-26-1-snapshot-3
- [11] Mod que excluye jugadores simulados de Carpet al saltar la noche (indicio de que no hay criterio universal): https://modrinth.com/project/4jQNTPGw
- `origin/main` (leído, no compilado; ampliado en 3.3 con `RestoreDonePayload.java`, `client/RestoreDoneClient.java`, `client/cinematic/ReviveCinematic.java`, `cinematic/RbdService.java`): `ZeroCheckpoint.java` (modo `shared`, `SafePoint`, `refreshMode`, `returnShared`, `keepBelongings`, `keepInventory`), `CheckpointLock.java`, `PlayerStateRegistry.java`, `docs/arco1/ARQUITECTURA_MULTIJUGADOR.md`.
- Código del proyecto revisado: `ZeroCheckpoint.java`, `CheckpointPolicy.java`, `Rewind.java`, `PlayerStateRegistry.java`, `BlockJournal.java`, `RbdService.java`, `PowerService.java`, `CameraCinematicMixin.java`, `MOTOR_CINEMATICO.md`.
