# Jefe Petelgeuse

**Sin compilar ni probar en el juego.**

## Uso
- Nueva dependencia obligatoria: GeckoLib 5.4.4 (Fabric 1.21.11), en `mods/`.
- Aparece solo en la arena de la cueva. El combate empieza en supervivencia a menos de 24 bloques y con línea de visión.
- Pruebas: `/zeropetel invocar`, `/zeropetel fase 2|3`, `/zeropetel reiniciar`. Saltar cinemática: saltar o agacharse 3 veces.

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
- Cinemáticas: entrada, posesión, transformación y final. Los jugadores no se dibujan mientras duran (solo en el cliente).
- Música: tres bucles sintéticos, uno por fase.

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
A 1 de vida queda derribado y hay un final de 11 s: no muere ni entrega recompensas. El desenlace definitivo sigue sin decidirse.

## Modelos y sonidos
`tools/petelgeuse/blockbench/*.bbmodel`. `gen.py` genera modelos, texturas y animaciones y **sobrescribe** lo editado a mano.
La skin humana usa el formato estándar 64x64 (`textures/entity/petelgeuse.png`); la boca, cejas y pupilas son huesos aparte.
`sounds.py` sintetiza los sonidos y la música de `sounds/petelgeuse/`. Las voces son sintéticas, no actuadas: reemplazables cambiando los `.ogg`.

## Por probar en el juego
- Que compile (APIs sin verificar: GeckoLib, `InterpolationHandler`, `entitySolid`, métodos del renderer, mixin `PetelHidePlayersMixin`).
- Manos: borde violeta, orientación de la palma y del pulgar, arco del brazo, golpes contra lo que se ve.
- Choques con paredes y techo de la cueva, trepada, tres fases, cuatro cinemáticas, jugadores ocultos en ellas, música y escombros.
- Multijugador, Return by Death a mitad del combate y después del final.
