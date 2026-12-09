# INFORME_CINEMATICAS.md — Cinemáticas de la Ballena Blanca (fases 1–5)
Estado: **código escrito y revisado estáticamente; NO compilado (sin red para Gradle) y NINGUNA cinemática fue vista en Minecraft.** Todo lo visual/sonoro está pendiente de prueba en juego (ver PENDIENTES_DE_PRUEBA_EN_MINECRAFT.md, ítems 21–32).

## 1. Auditoría previa (qué existía)
| # | Escena | Antes | Archivos de control |
|---|---|---|---|
| 1 | Aparición | **Parcial**: niebla progresiva, cámara en 1ª persona hacia el punto, silueta que pasa, intercambio sin salto stand-in→real. Faltaban: 3ª persona, sombra, ensamblado, título, sonidos propios | LeviathanIntro, IntroCamPayload, WhaleIntroClient |
| 2 | Clones | **Parcial**: entrada por stand-ins desde direcciones distintas, cámara por turnos, sombras de humo. Faltaban: retirada/fade del original, silencio, desvanecer clones, pistas, sonidos propios | LeviathanClones |
| 3 | Revelación 30% | **Transición simple** (clones desaparecían de golpe, un plano) | WhaleFinale.tickEye |
| 4 | Ojo (A/B/asistido) | Lógica completa; cámara de un solo plano | WhaleFinale |
| 5 | Herida | Textura + partículas; sin escena | LeviathanRenderer, WhaleFinale |
| 6 | Entrada al interior | Un plano genérico, TP directo | WhaleFinale.tickEntry |
| 7 | Interior / válvulas / núcleo | Sin presentación, sin reacción por válvula | WhaleFinale |
| 8 | Interior→árbol | Un plano | WhaleFinale.tickExit |
| 9–10 | Cuña / QTE | Mensajes y sonido de chime | WhaleFinale |
| 11 | Caída | Lógica (MapTreeFall) sin cámara ni sonidos | MapTreeFall, WhaleFinale.tickFall |
Sonidos propios de la ballena: **ninguno** (sólo sonidos de vanilla).

## 2. Qué se agregó (sin reescribir fases 1–2, modelo, hitbox, niebla, ataques ni clones)
- **Sistema de escenas**: `SceneScript` (puro: planos con movimiento suave de cámara y de punto de mira, fundido a negro, temblor, título), `SceneBuilder` (las 14 escenas, puro), `SceneCamPayload` (S→C), `WhaleScenes` (servidor: guion por jugador, bloqueo temporal, comandos), `SceneClient` (cliente: cámara, barras, viñeta, fundido, título). Gancho en `CameraCinematicMixin` (cámara separada del jugador → se ve el modelo real) y `GameRendererMemoryMixin` (HUD).
- **Cámara**: cada plano interpola cámara y mira con suavizado; los paneos usan interpolación esférica en tramos de ≤20° con cámara fija; planos `rel` siguen la posición viva de la ballena; el plano final `toPlayer` mezcla suavemente a la vista real del jugador (sin salto); planos cercanos se acercan al objetivo si hay bloques en medio (rayo cliente).
- **Ensamblado en tiempo real**: `LeviathanEntity.REVEAL` (float sincronizado, 1 por defecto) + `LeviathanModel.assemble`: las partes del modelo existente aparecen en orden (torso → cabeza/mandíbula/cuerno → cola → aletas) deslizándose desde arriba. Se anima sobre el *stand-in* de la intro; la ballena real se crea recién al terminar (ya completa): **sin duplicado ni salto**. Los clones se desarman con el mismo mecanismo al retirarse (40 ticks) en vez de desaparecer.
- **18 sonidos originales** sintetizados (numpy + libvorbis; `tools/generar_sonidos_ballena.py`, semillas fijas; ~400 KB): aviso lejano que **corta en seco**, rugido lejano/cercano/de dolor/interior, movimiento de niebla, golpe en el ojo, ambiente interior, rotura de válvula, pulso del núcleo, apagado del núcleo, cuña, resonancia, crujido y quiebre del árbol, impacto final, tragada, retumbar del cielo. Sin grabaciones de terceros. Registro: `WhaleSounds`; `sounds.json`.
- **Cableado**: LeviathanIntro (escena 1), LeviathanClones (2: retirada con cámara, silencio hasta t=80, pistas durante el combate: destello + retumbar, sonidos espaciales; sin barras/daño/premios, como antes), WhaleFinale (3–11).
- Barra de jefe: "BALLENA … BLANCA" (antes "GIGANTE").

## 3. Escenas (duración en ticks; 20 = 1 s)
| Escena | Duración | Contenido |
|---|---|---|
| 1 Aparición | 310 (+30 de aviso previo) | reacción en 3ª persona con niebla subiendo → mirada al cielo (sombra de humo bajo el stand-in) → búsqueda de la fuente → plano general con la ballena ensamblándose y pasando → **título BALLENA BLANCA** → regreso suave; aviso que corta, silencio, rugido lejano; fin: la ballena real toma el control y comienza el combate |
| 2 Clones | 110 retirada + (existente) cámara por turnos | original se retira (plano general), silencio breve, rugidos espaciales, dos siluetas desde direcciones distintas, niebla abre; pistas: destello+retumbar con silueta del original, sombras, sonidos espaciales |
| 3 Revelación 30% | 300 | clon que se desarma en la niebla → cielo → original arriba → cabeza → ojo; la ventana de 30 s empieza al terminar (EYE_OPEN=300, timeout 900) |
| 4 Golpe al ojo | 100 | tres variantes de encuadre (ranged/melee/asistido), mismo resultado de estado |
| 5 Herida | 150 | ojo herido, retorcerse, cuerpo completo, movimiento de niebla; textura/partículas persisten |
| 6 Entrada | 120 | ballena se acerca, abre fauces, cámara entra, negro; sonido de tragada |
| 7 Interior | 12+3×(54+14)+40+40 aprox. | fundido desde negro, recorrido de las 3 válvulas, núcleo oculto; **por válvula**: plano corto 28+36 (rompe: partículas, sonido propio, vibración); **tercera**: 110 (núcleo expuesto, rugido interior); contracciones: **sin cámara**, sólo sonido y partículas |
| 8 Apagado→árbol | 110 + 180 | núcleo se apaga (fundido a negro), último rugido; afuera: plano general árbol+ballena, base, regreso |
| 9 Cuña | ~110 | acercamiento, brillo/sonido, árbol vibra, mirada a la ballena reaccionando; primer aviso del QTE espera 90 ticks |
| 10 QTE | 36 por ronda (sin bloqueo) + 90 de retroceso | reacción breve por ronda, intensidad creciente (sonido/temblor); fallar repite la ronda sin penalización; silencio y retroceso al árbol entero |
| 11 Caída | 590 | base/raíces → ascenso por el tronco → plano general → impacto en la ballena → muerte → tocón → regreso; la muerte espera FALL_MIN=420 ticks para coincidir con el plano |

## 4. Reglas generales
- Servidor manda fases, vida, daño y progreso; el cliente sólo cámara/animación/sonidos/visuales.
- **Multijugador**: cada jugador recibe SU guion (posición propia), una única ballena real, sin duplicados. Desconectado no bloquea nada (modificadores transitorios + temporizador + comprobación por tick). Jugador que entra tarde no ve la cámara en curso pero sí el estado de la fase (niebla, herida, entidad).
- **Bloqueo**: sólo velocidad/salto mediante modificadores transitorios, con temporizador (duración del guion+5), liberado al morir, desconectar y apagar. Sin cambio de inventario, posición (salvo los teletransportes que ya existían), XP; Return by Death no se toca.
- **Omitir**: `/zeroescenas saltar` (por jugador), `/zeroescenas global on|off` (admin), `/zeroescenas estado`; guardado en `<mundo>/mzcheckpoint/scenes.txt`. Omitir quita cámara, fundidos, título y bloqueo; el tiempo del servidor, las fases y la vida son idénticos.
- `/zeroescenas probar <escena>` (admin): reproduce una escena con geometría sintética delante tuyo, para revisar planos sin pasar la pelea (intro, retirada, reveal, ojo, herida, tragar, interior, valvula, nucleo, apagado, arbol, cuna, qte, retroceso, caida). Los planos relativos a la ballena usan la ballena más cercana, o el ojo del jugador si no hay.
- Chunks: sin cambios (siguen forzados sólo durante construcción/caída y liberados al final/apagado). No se destruyen bloques fuera del árbol; Santuario intacto.

## 5. Límites y decisiones (honestidad)
- "Ojo" = zona de cabeza del hitbox; no hay cubo de ojo en el modelo (no se reconstruyó el modelo).
- La caída es por capas (MapTreeFall), no una rotación; el guion se sincroniza por tiempo, no por evento: si la caída dura mucho más/menos que ~420–590 ticks, el plano y el evento pueden desfasarse (ajustar FALL_MIN y duraciones tras probar).
- La cámara de las escenas se aparta del jugador pero la **animación del jugador** es la normal (no hay actuación escrita).
- Escena 2 conserva la cámara por turnos preexistente (IntroCamPayload modo 1) para la llegada de los clones, porque sigue a las ballenas en vivo.
- Fundido de la tragada: si el interior tarda más de 120 ticks en construirse, el cliente vuelve a la vista normal antes del teletransporte (posible salto visual).
- Sonidos sintetizados: el carácter (grave, creíble) debe juzgarse al oído; si no gustan, regenerar con otros parámetros en el script (los .ogg se reescriben).
- APIs de 1.21.11 sin verificar nuevas: ModelPart.visible / .y, GuiGraphics.pose().pushMatrix/translate/scale (Matrix3x2fStack), Registry.register de sonidos, PayloadTypeRegistry.playS2C, MinecraftServer.getTickCount, ParticleTypes.FLASH (listadas en COMPILAR_EN_PC.md).

## 6. Pruebas ejecutadas (lógica, sin Minecraft)
- **SceneSim: 455 211 comprobaciones, 0 fallos** (60 colocaciones aleatorias × 14 escenas): duración válida y acotada, cada escena devuelve la vista o termina en negro (excepto el retroceso del QTE, que enlaza con la caída), ningún plano < 10 ticks salvo tramos lineales de paneo, cámara nunca encima del objetivo (≥2 bloques), velocidad de cámara ≤3.16 bloques/tick en planos absolutos, giro visual real (círculo máximo) ≤7.0°/tick, regreso a la vista del jugador ≤6.7°/tick (3000 casos aleatorios), continuidad entre planos `cont`, límites de guion, duraciones coherentes con las constantes del servidor, cada jugador con su cámara. La prueba encontró y obligó a corregir 7 problemas reales de diseño (giros por el cenit, planos que barrían la cámara, hand-back que derivaba al origen, etc.).
- FinaleSim 178 ✔, MapSim 35 ✔ (regresión). verificar_proyecto.py **561 ✔** (incluye: 18 eventos de sonido ↔ sounds.json ↔ OGG, ningún sonido huérfano, entrypoints nuevos). typecheck: sólo los 8 falsos positivos conocidos.
- Gradle: `Unable to tunnel through proxy. Proxy returns "HTTP/1.1 403 Forbidden (agent proxy: no rule or network setting allows this host)"` al bajar `gradle-9.9.3-bin.zip`. **No compilado.**
