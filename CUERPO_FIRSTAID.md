# Sistema del cuerpo basado en First Aid (reemplazo del daño localizado anterior)

**Estado: escrito y revisado a mano. NO se compiló, NO se ejecutó ninguna prueba, NO se abrió Minecraft.** Nada de lo de abajo está verificado en el juego.
Respaldo previo: rama local `backup/pre-first-aid` y `/home/claude/backups/mzcheckpoint-pre-firstaid-2026-12-29.tgz`. Sin commits ni pushes de este trabajo.

## Licencias y créditos
- **First Aid** (GPL-3.0-or-later): se estudió su lógica (vida por parte, reparto del daño, desborde, efectos, vendas/curitas) y se reimplementó en código propio contra 1.21.11 (el JAR es de MC 26.4 / Java 25, no se instala ni se usa como dependencia). El usuario aceptó que, al adaptar su código, **ZeroCheckpoint pase a distribuirse bajo GPL-3.0-or-later**: falta añadir el archivo `LICENSE` y actualizar `fabric.mod.json` antes de distribuir. La textura de la curita se copió de First Aid.
- **Punchy Moves** (licencia ARR, prohíbe estudiar/portar sin permiso escrito): el usuario indica que tiene permiso escrito (no se adjuntó). Solo se leyeron metadatos y la lista de clases; **no se descompiló ni se copió nada**.

## Qué se reutilizó de First Aid y cómo se adaptó
| First Aid | Aquí |
|---|---|
| 8 partes; vida máx. cabeza 4, torso 6, brazos/piernas/pies 4 | `BodyBalance` (`health.*`), mismas cifras |
| Reparto Standard / Random / Equal con desborde (cabeza, brazo, pierna → torso; pie → pierna; torso → resto) y factores de transferencia | `DamageDistribution` + `BodyPart.overflow*` (con `Random` inyectado: misma semilla = mismo resultado) |
| Distribuciones por tipo (caída → pies, explosión → equitativo, rayo → cabeza+brazos, ahogo/hambre → aleatorio sin matar, magia → aleatorio) | `DamageDistribution.Kind` + `BodyService.kindOf` |
| Debuffs constantes (lentitud piernas/pies, fatiga brazos, debilidad torso) y por golpe (ceguera/oscuridad/fatiga/lentitud en cabeza/torso) | `Debuffs`, aplicados en `BodyService` |
| Vendaje (4 curas, 18 s) y curita (2 curas, 22 s), recetas y curita | `BodyItems`, `BodyState.startAid/tick`, recetas/lang/texturas |
| Barra vanilla = proporción del cuerpo sano | `BodyService.syncVanillaHealth` |
| HUD con muñeco de colores | `client/body/BodyHudClient` + `BodyHudPayload` |

No se portó: analgésicos, morfina, inyectores, desfibrilador, derribo/rescate, tiempo de aplicación de 3 s.
**Propio (First Aid no lo tiene):** destrucción de miembros: una parte a 0 de vida que sigue recibiendo daño cortante/proyectil/explosivo acumula exceso; al llegar al 50 % de su vida máxima se destruye (`destroy.fraction`). Perder una pierna pierde el pie; ambos brazos o ambas piernas = muerte; cabeza o torso a 0 = muerte.

## Eliminado del sistema anterior
`DamageLocalizer`; sangre, sangrado, ventana crítica, torniquete, kit de sutura, kit de emergencia y bolsa de sangre (lógica, ítems, modelos, texturas, recetas, textos); `data/mzcheckpoint/body/balance.properties` (copia de referencia vieja y sin uso); claves de idioma asociadas; partículas de sangre. Se conservó todo lo compartido (registro de suspensión, bolsa, restauración, miembros separados, máscara/sync, bloqueos de mano, política de armadura).
Los archivos `config/mzcheckpoint-cuerpo.properties` ya existentes tienen claves viejas: se informan como desconocidas en el registro y se ignoran. El estado guardado versión 1 se migra al leer (se pierde sangre y demás).

## HUD
Muñeco de 8 rectángulos abajo a la derecha por defecto (verde sana, amarillo lesionada, rojo crítica, rojo oscuro inutilizada, gris perdida, borde azul si hay cura en curso). Se oculta con F1 y con cualquier pantalla abierta; escala con la interfaz; se limpia al desconectar. Configurable: `/cuerpohud visible <si|no>`, `/cuerpohud posicion <abajo_derecha|abajo_izquierda|arriba_derecha|arriba_izquierda>`, `/cuerpohud escala <0.5-3>`; se guarda en `config/mzcheckpoint-cuerpohud.properties`. Solo dibuja rectángulos (sin texturas).

## Animaciones: comparación y decisión
- First Aid no tiene animaciones de miembros (solo HUD y efectos).
- Punchy Moves es un motor completo de animación del jugador en tercera persona (`PlayerAnimationEngine`), cliente, con cámara, expresiones, un "pack de movimientos" externo y aviso de animaciones en conflicto: reemplaza las poses del jugador, que es justo lo que controlan `BodyModelMixin` (miembros ocultos, muñón, cojera, muerte) y las reacciones propias.
- **Decisión: se mantiene el motor propio de poses/cinemáticas** (un solo controlador). Punchy Moves no se integró como código ni como dependencia: sería ARR, depende de otros JAR/packs y duplicaría controladores. Que coexista como mod aparte no está verificado.

## Estabilidad visual (causas halladas por lectura de código; sin probar)
1. **Miembros con skin de Steve:** `LimbRenderer` buscaba la skin por reflexión con nombres Mojang (`getSkin`, `body`, `texturePath`). En un lanzador normal el juego usa nombres intermediary y la reflexión falla siempre → skin por defecto. Ahora se usa `AbstractClientPlayer#getSkin()`, `PlayerSkin#body().texturePath()` y `model()` directamente, recordando la última skin por dueño y limpiando al desconectar.
2. **Miembros sueltos que parpadean:** (a) el cliente no simulaba la caída y solo veía saltos entre paquetes: ahora la misma física corre en el cliente (corregida por el servidor); (b) la caja de 0,5 bloques es menor que la pieza dibujada, así que el recorte del frustum la hacía parpadear en el borde: `shouldRender` devuelve siempre true en `LimbRenderer`.
3. **Jugador sin ambos pies/arrastrándose que parpadea:** el cliente recalcula la pose cada tick (`Player#updatePlayerPose`) y la volvía a poner de pie entre paquetes del servidor. Nuevo `PlayerPoseClientMixin` fuerza la pose de arrastre según la máscara de partes perdidas (misma regla que `MovementRules.crawl`).
4. Nota de diseño: perder **ambas piernas** (no solo los pies) es muerte por regla; el caso de "sin piernas" que sigue con vida es perder ambos pies (se arrastra).

## Pantalla negra al abrir Minecraft
No se pudo diagnosticar: sin `logs/latest.log` ni informe de fallo no hay causa verificable. Se comprobó por lectura que los JSON de recursos son válidos y que no quedan referencias a ítems eliminados; no se encontró un defecto en el código de arranque del cliente. Hace falta el `latest.log` (y `crash-reports/` si existe) de esa ejecución.

## Pendiente (todo requiere compilar/probar)
Compilación en CI (API de 1.21.11 usadas sin verificar: `HudElementRegistry`, `GuiGraphics#fill`, `PlayerSkin#body().texturePath()/model()`, `EntityRenderer#shouldRender`, `MobEffectInstance` de 6 argumentos); ejecutar `tools/run_pure_tests.py` (los `*Sim` del cuerpo se reescribieron a la API nueva, sin ejecutar); probar en juego daño, curas, HUD, miembros sueltos, arrastre, Return by Death con el estado nuevo, multijugador; archivo `LICENSE` GPL.
Limitación conocida: el daño vanilla se aplica primero; un golpe mayor que la vida vanilla actual mata aunque las partes no estén a 0.

## Medicina, dolor y adicción (etapas 1-2)
Vendas, curitas, analgésicos, morfina, inyectores de morfina y de adrenalina con tiempo de uso, efectos, textos y sonidos; dolor agudo/crónico, adicción con abstinencia y adrenalina (`MedState`, `BodyMedicine`, `BodyEffects`, `MedSim`). Los efectos visuales de First Aid (shaders) se reemplazaron por degradados rojos en `BodyHudClient`.

## Derribo, rescate, ejecución y desfibrilador (etapa 3)
- Cabeza o torso a 0 ya no mata directo: según `knockdown.mode` (0 nunca, 1 probabilidad `exp(-0,35 × exceso / vida máxima)`, 2 siempre) el cuerpo queda **derribado** (inconsciente) con 1 punto de vida. Los miembros destruidos (ambos brazos o ambas piernas) siguen siendo fatales.
- Derribado: oscuridad, arrastre lento, sin saltar/usar objetos/atacar, el daño a cabeza y torso se multiplica ×0,1 y la regeneración vanilla no cura. Dura 3000 ticks (150 s); al vencer, `/rendirse` o ejecución, muere de verdad y Return by Death sigue igual que siempre.
- Rescate (`BodyRescue`): otro jugador, agachado a menos de 3 bloques, con venda/curita/inyector de adrenalina (8 s) o **desfibrilador** (3 s, 3 usos, +absorción 20 s y más vida). Efectos de despertar 15 s (×0,4 con desfibrilador o adrenalina). Ejecución: agachado, golpeando con espada o hacha, 5 s.
- Estado en `BodyState` (`isDowned`, `rescue`, `finish`, contador guardado como campo opcional `|k:`), prueba `KnockdownSim` (23 comprobaciones).
- Sin verificar en juego. No portado: autodesfibrilación (First Aid la permite en situaciones que no se pudieron confirmar) ni el totem de la inmortalidad dentro del derribo. Valores en `balance.properties` (`knockdown.*`, `rescue.*`).

## Pantalla del cuerpo (etapa 4)
Tecla H (configurable): `BodyScreen` muestra la vida de cada parte; con venda o curita en la mano principal, un clic en una parte la trata (`BodyTreatPayload`, el servidor valida y gasta el ítem). Incluye ajustes del indicador (visible, posición, tamaño). Sin verificar en juego. Los textos de los ítems ya llevan su descripción (lore).

## Comandos de administración del cuerpo
`/cuerpo admin dano <parte> <n>` (daño directo), `/cuerpo admin cortar <parte> [jugador]` (daña el miembro hasta cortarlo; cabeza y torso no), `/cuerpo admin reset [jugador]` (cuerpo nuevo y sano, sin derribo ni dolor), `/cuerpo admin tratar <vendaje|curita>`. Partes: las claves de `BodyPart` (p. ej. `arm_l`, `leg_r`, `foot_l`). Sin verificar en juego.
