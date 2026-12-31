# Jefe Petelgeuse

**La primera etapa compila en CI (`9c4b3a9`, 29-dic-2026). Lo posterior (`47fd81a` en adelante: pulido, barra propia y creativo) está sin compilar. Nada probado en el juego.**

## Uso
- Nueva dependencia obligatoria: GeckoLib 5.4.4 (Fabric 1.21.11), en `mods/`.
- Aparece solo en la arena de la cueva. El combate empieza en supervivencia o creativo (no espectador) a menos de 24 bloques y con línea de visión. En creativo el jefe ataca, pero el jugador no recibe daño.
- Pruebas: `/zeropetel invocar`, `/zeropetel fase 2|3`, `/zeropetel huida` (persecución final, durante la pelea), `/zeropetel reiniciar`. Saltar cinemática: saltar o agacharse 3 veces.

## Fases (500 de vida)
| Fase | Vida | Qué pasa | Apertura (más daño) |
|---|---|---|---|
| I. El Arzobispo de la Pereza | 100–60 % | Camina y ataca con 7 manos. Golpes en las paredes y penumbra. | Cada 3 ataques se queda mirando y aparece una mano detrás. |
| II. La Posesión de la Pereza | 60–25 % | Ataques desde todos lados, columnas de escombros, piedras que caen y 3 Dedos (seguidores del Culto). | Cada 4 ataques queda suspendido, las manos ocupan la sala y después cae agotado. |
| III. La Araña de la Locura | 25–0 % | Sin manos sueltas: golpea con sus patas (estocada, golpe frontal, barrido, pisotón con onda, combo, embestida, salto, derrumbe). | Cada 3 ataques se cuelga del techo y queda expuesto al caer. También si la embestida choca. |

- Los avisos son partículas en el suelo; el barrido y la onda se esquivan saltando.
- Fase I: las velas y la luz de la arena parpadean; las manos arrancan roca y la arrojan (también en la II).
- Posesión: tres tramos de pared se derrumban y abren huecos nuevos.
- Fase III: también trepa a las paredes y salta desde ahí; manos que salen de las paredes (no de su espalda) y escombros cierran el paso antes de embestir.
- La cueva vuelve a su estado original al reiniciarse el combate (huida, muerte, Return by Death, `/zeropetel reiniciar`). Si se gana, el derrumbe queda. No se tocan cofres ni otros bloques con datos, roca irrompible ni bordes de agua o lava.
- Cinemáticas: entrada, posesión, transformación y huida final. Los jugadores no se dibujan mientras duran (solo en el cliente).
- Música: tres bucles sintéticos, uno por fase.

## Segunda etapa: pulido (29-12-2026, sin compilar)
- **Barra propia** (`PetelBarClient`, `PetelBarPayload`, `tools/art/gen_petel_bar.py`): reemplaza la vanilla. Vida real, marcas en 60 % y 25 %, icono y puntos de fase, despliegue al empezar, cierre de dedos al cambiar de fase, destello y rastro al recibir daño, nombre que tiembla en la III, se parte al ser derrotado. Se oculta con F1; las barras vanilla bajan mientras está.
- **Personalidad** (`Banter`): frases y gestos según lo que hace el jugador (olor de la Bruja alto, esconderse, alejarse, beber o comer, escudo, poca vida, quedarse quieto, golpe fuerte, mano interrumpida, mano que acierta, agotamiento, caída). Mínimo 6,5 s entre frases (salvo caída y agotamiento).
- **Manos**: gestos coordinados (ola, escudo delante de él, todas hacia el jugador, abiertas) y una "observadora" que va rotando.
- **Cabeza y patas** (`PetelRenderer`): la cabeza sigue la mirada; las patas se pliegan ante paredes y se ajustan a desniveles. Es solo visual.
- **Od Lagna**: una mano que acierta altera el alma (4 de residuo de Factor); la derrota queda anotada como anomalía, no como partida.
- **Enciclopedia**: ficha `history/petelgeuse` al empezar el combate. No menciona secretos.
- Arreglado: los gestos cíclicos (`talk`, `laugh_mad`) disparados quedaban en bucle.

### Pendiente
- Voces actuadas y música compuesta (hoy sintéticas).
- El cuerpo humano no usa cinemática inversa en las piernas.
- El ajuste de patas usa rayos desde el cliente: no evita todos los cruces (patas delanteras en golpes, pilares finos).
- La barra no se desplaza si coincide con la de la Ballena Blanca (no comparten zona).

### Por verificar en el juego
Compilación (APIs sin verificar: `addRenderData`, `adjustModelBonesForRender`, `HudElementRegistry.replaceElement`, `blit`, `LoopType`), signo de giro de cabeza y patas, posición de la barra con distintas escalas de GUI, frecuencia de las frases, dos o más jugadores.

## Tercera revisión estática (29-12-2026, sin compilar)

Corregido:
- Patas: cinemática inversa de dos huesos (antes una estimación); apoyan en desniveles y juntan la rodilla junto a paredes. Se desactiva colgado, en el aire o fuera del combate.
- Manos: el gesto coordinado y el frenesí se pisaban cada tick; al terminar un gesto vuelven a reposo; solo se asoman a participantes (no a espectadores).
- Diálogos: "bebiendo" ya no salta al tensar un arco; las frases del guion dejan silencio (sin subtítulos encimados); al quedar expuesto se corta el gesto; frase de mano cortada en fase III.
- Arena: una vela apagada por el parpadeo y destruida por un derrumbe podía reaparecer apagada en el hueco.
- Barra: un combate nuevo durante la animación de derrota no reiniciaba la barra.

Completado después (misma fecha, sin compilar):
- Patas: compensan la subida, bajada e inclinación del cuerpo; la pata que un ataque levanta conserva su animación.
- Brazos delanteros: suben ante escalones o si el cuerpo baja, y se recogen ante una pared.
- El suavizado usa el tiempo de juego, no los FPS.

Límites: es un cálculo aproximado por planos (no considera el giro del pecho ni los brazos abiertos hacia los lados); revisado solo en la vista previa propia, no en el juego.

## Piel por fase (29-12-2026, sin compilar)

Base: `tools/petelgeuse/skin_petelgeuse.png` (skin 64×64 con capa exterior, aportada por el usuario). Fase I tal cual; fase II con ojos encendidos, venas, ribetes violetas y manos tomadas (`petelgeuse_p2.png`); fase III, cabeza y torso desquiciados sobre la araña. El pelo es un corte en honguito en 3D (cubos sobre el hueso `head`) con boina. La araña tiene cabeza propia (cuencas vacías, grito con dientes sueltos, mandíbula que baja, melena verde). Se regenera con `tools/petelgeuse/gen.py`.

## Manos Invisibles
Entidades propias (`HandEntity`), 7, controladas por el servidor y nunca guardadas; solo en las fases I y II. Órdenes en `Attacks`/`Move`: preparación, golpe, recuperación.
Golpearlas durante la preparación o la recuperación las interrumpe 3,5 s (máximo 2 a la vez; 13 s de inmunidad).

Diseño tomado de la imagen de referencia: palma plana, 4 dedos rectos de 3 falanges, pulgar corto a 45°, brazo cuadrado de 8 tramos sobre un arco, morado casi negro con borde violeta (cubo invertido + `entitySolid`).
Dos modelos (`invisible_hand` e `invisible_hand_izq`, espejado). La matemática de `HandRenderer` está repetida en `tools/petelgeuse/preview.py` (`composicion`): cambiar las dos juntas.

## Forma arácnida
Seis patas y dos brazos delanteros con el mismo diseño que las Manos Invisibles. Mide unos 10 bloques de ancho y 6 de alto; caja de golpe 4,5×4,2.
`PetelRenderer` la dibuja con `entitySolid` (descarte de caras traseras); sin eso el borde violeta tapa las patas.

## Return by Death
Al empezar se crea un checkpoint y se bloquean los nuevos. Al restaurar, o si no queda nadie 10 s, el combate vuelve al inicio.
Al agotar la vida de la fase III empieza la huida de la cueva (rocas con QTE) y en la salida se le lanza su Evangelio en llamas; queda derribado en la arena: no muere ni entrega recompensas. El desenlace definitivo sigue sin decidirse.

## Modelos y sonidos
`tools/petelgeuse/blockbench/*.bbmodel`. `gen.py` genera modelos, texturas y animaciones y **sobrescribe** lo editado a mano.
La skin humana usa el formato estándar 64x64 (`textures/entity/petelgeuse.png`); la boca, cejas y pupilas son huesos aparte.
`sounds.py` sintetiza los sonidos y la música de `sounds/petelgeuse/`. Las voces son sintéticas, no actuadas: reemplazables cambiando los `.ogg`.

## Por probar en el juego
- Comportamiento en ejecución de GeckoLib, `InterpolationHandler`, `entitySolid`, el renderer y el mixin `PetelHidePlayersMixin` (compilaban en `9c4b3a9`).
- Que el servidor arranque con GeckoLib instalado.
- Manos: borde violeta, orientación de la palma y del pulgar, arco del brazo, golpes contra lo que se ve.
- Choques con paredes y techo de la cueva, trepada, tres fases, cuatro cinemáticas, jugadores ocultos en ellas, música y escombros.
- Multijugador, Return by Death a mitad del combate y después del final.
