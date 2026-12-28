# Jefe Petelgeuse

**Sin compilar ni probar en el juego.**

## Uso
- Nueva dependencia obligatoria: GeckoLib 5.4.4 (Fabric 1.21.11), en `mods/`.
- Aparece solo en la arena de la cueva. El combate empieza en supervivencia a menos de 24 bloques y con línea de visión.
- Pruebas: `/zeropetel invocar`, `/zeropetel fase 2|3|4`, `/zeropetel reiniciar`. Saltar cinemática: saltar o agacharse 3 veces.

## Manos Invisibles
Entidades propias (`HandEntity`), 7, controladas por el servidor y nunca guardadas. Órdenes en `Attacks`/`Move`: preparación, golpe, recuperación.
Golpearlas durante la preparación o la recuperación las interrumpe 3,5 s (máximo 2 a la vez; 13 s de inmunidad).

## Return by Death
Al empezar se crea un checkpoint y se bloquean los nuevos. Al restaurar, o si no queda nadie 10 s, el combate vuelve al inicio.
A 1 de vida queda derribado, sin recompensas: el final narrativo está por definir.

## Modelos
`tools/petelgeuse/blockbench/*.bbmodel`. `gen.py` genera todo y **sobrescribe** lo editado a mano.
La skin humana usa el formato estándar 64x64: reemplazar `textures/entity/petelgeuse.png`.

## Pendiente
Sonidos y voces originales (hoy: sonidos vanilla), expresiones faciales, partes separadas para la escalada, final narrativo.
