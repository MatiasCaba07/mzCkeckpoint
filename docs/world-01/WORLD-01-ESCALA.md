# Escala

> **2-ene-2027:** las posiciones y tiempos del oeste cambiaron; manda `WORLD-01-ESCALA-ESTRUCTURAS.md` y el atlas.

1 bloque = 1 m.

| Marco | Superficie en chunks si se generara todo |
|---|---|
| 100 × 100 km | ≈ 39 millones |
| 200 × 200 km | ≈ 156 millones |

No se genera todo: el marco es de planificación y no hay un borde en el código.

## Recorridos en v1 (según el trazado, sin probar)
| Camino | Largo | A pie | Corriendo |
|---|---|---|---|
| Capital → Mathers | 7,8 km | 30 min | 23 min |
| Capital → Valdoria | 2,0 km | 8 min | 6 min |
| Mathers → Santuario | 2,4 km | 9 min | 7 min |
| Mathers → Priestella | 27,9 km | 108 min | 83 min |
| Capital → Augria | 30,7 km | 118 min | 91 min |

**Propuesta:** mantener 100 × 100 km como marco y 200 × 200 km como reserva. El contenido de v1 ocupa unos 75 km de oeste a este. Priestella y Augria quedan a más de una hora corriendo: hay que probar si con monturas y carruaje de dragón se siente bien, o acortar **antes** de publicar el atlas. No son distancias canónicas.

## Expansión
- Fuera de lo definido el terreno sigue (ruido base, bosque y llanura).
- Tres reservas llanas (`RESERVE`) para sumar sitios sin deformar terreno.
- Un mundo queda fijado a su atlas. Llevar zonas nuevas a una partida existente **no está implementado**: haría falta un `lugunica_v2` que coincida en todo lo ya generado, o estampar en las reservas.
