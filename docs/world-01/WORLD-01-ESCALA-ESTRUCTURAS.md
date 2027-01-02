# WORLD-01: atlas preparado para estructuras más grandes (2-ene-2027, sin compilar ni probar)

## Cómo funciona
- `atlas/lugunica_v1.txt` fija el **centro** de cada sitio; el tamaño se lee de `regions/regions.tsv`.
- Las entradas (`GATE`) son fracciones de la huella; los caminos las nombran (`@sitio.entrada`).
- El radio llano de Priestella y el fin de su camino salen de `PriestellaPlan.LAKE_RADIUS`.
- Si dos construcciones se superponen, el atlas lanza un error con sus nombres (no genera el mundo).
- Revisado con un script (no en el juego): escalas 1, 1,5 y 2 sin superposiciones ni caminos que crucen huellas.

## Para quien cambie la escala
1. Actualizar `regions.tsv` con los tamaños nuevos; revisar las fracciones `GATE` si cambia la forma.
2. Hacerlo **antes** de que existan mundos de atlas: agrandar después mueve el origen y no es compatible.
3. `CUEVA`, `VALDORIA` y los nodos intermedios de los caminos son coordenadas fijas.

## Nuevo además
Cuevas del atlas (`CAVE`), región de ciénaga, camino a la mansión.

## Pendiente
- **Decisión del usuario:** `docs/world/escala/` (rama main) registra como aprobado que Capital y Mathers sean contiguas;
  el pedido de WORLD-01 pone la llanura de Lifaus entre ambas. El atlas sigue WORLD-01 (23 min corriendo).
- Al unir con `main`: las mabestias nuevas usan biomas vainilla; en mundos de atlas hay que pasarlas por
  `LugunicaBiomes.withOwn` en el punto común de registro de apariciones.
- Acceso propio al End (hoy quedan las fortalezas vainilla), postas/viaje rápido, expansiones para guardados existentes.
