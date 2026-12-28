# Jefe Petelgeuse

**Sin compilar ni probar en el juego.**

## Uso
- Nueva dependencia obligatoria: GeckoLib 5.4.4 (Fabric 1.21.11), en `mods/`.
- Aparece solo en la arena de la cueva. El combate empieza en supervivencia a menos de 24 bloques y con línea de visión.
- Pruebas: `/zeropetel invocar`, `/zeropetel fase 2|3|4`, `/zeropetel reiniciar`. Saltar cinemática: saltar o agacharse 3 veces.

## Manos Invisibles
Entidades propias (`HandEntity`), 7, controladas por el servidor y nunca guardadas. Órdenes en `Attacks`/`Move`: preparación, golpe, recuperación.
Golpearlas durante la preparación o la recuperación las interrumpe 3,5 s (máximo 2 a la vez; 13 s de inmunidad).

Diseño tomado de la imagen de referencia: palma plana, 4 dedos rectos de 3 falanges, pulgar corto a 45°, brazo cuadrado de 8 tramos sobre un arco, morado casi negro con borde violeta (cubo invertido + `entitySolid`).
Dos modelos (`invisible_hand` e `invisible_hand_izq`, espejado). La matemática de `HandRenderer` está repetida en `tools/petelgeuse/preview.py` (`composicion`): cambiar las dos juntas.

## Forma arácnida
Seis patas y dos brazos delanteros con el mismo diseño que las Manos Invisibles (palma, dedos articulados, borde violeta). Mide unos 10 bloques de ancho y 6 de alto; caja de golpe 4,5×4,2.
Las 7 manos voladoras siguen atacando aparte.

## Return by Death
Al empezar se crea un checkpoint y se bloquean los nuevos. Al restaurar, o si no queda nadie 10 s, el combate vuelve al inicio.
A 1 de vida queda derribado y hay un final de 7,5 s: no muere ni entrega recompensas. El desenlace definitivo sigue sin decidirse.

## Modelos y sonidos
`tools/petelgeuse/blockbench/*.bbmodel`. `gen.py` genera modelos, texturas y animaciones y **sobrescribe** lo editado a mano.
La skin humana usa el formato estándar 64x64 (`textures/entity/petelgeuse.png`); la boca, cejas y pupilas son huesos aparte.
`sounds.py` sintetiza los 9 sonidos de `sounds/petelgeuse/`. Las voces son sintéticas, no actuadas: reemplazables cambiando los `.ogg`.

## Por probar en el juego
- Que compile (APIs sin verificar: GeckoLib, `InterpolationHandler`, `entitySolid`, métodos del renderer).
- Manos: borde violeta, orientación de la palma y del pulgar, arco del brazo, golpes contra lo que se ve.
- Choques con paredes y techo de la cueva, trepada, cuatro fases, tres cinemáticas.
- Multijugador, Return by Death a mitad del combate y después del final.
