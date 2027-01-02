# WORLD-01: estructuras más grandes, disposición y sistemas (2-ene-2027, sin compilar ni probar)

## Disposición (decisión del usuario)
Territorios Capital–Mathers contiguos, con Lifaus y el Árbol de Flugel como transición; sin separación de 6 km.
Núcleos a ~2,2 km de borde a borde (~1,3 km con estructuras al doble). Santuario dentro del territorio Mathers, apartado.

## Escala de estructuras
- El atlas fija el **centro** de cada sitio; el tamaño sale de `regions/regions.tsv`. Las entradas (`GATE`) son fracciones.
- El radio de Priestella sale de `PriestellaPlan.LAKE_RADIUS`. Si dos construcciones se superponen, error con sus nombres.
- Revisado por script (no en el juego): escalas 1, 1,5 y 2.

**A la cuenta de modelos y construcciones:** cuando las dimensiones sean definitivas, actualizá `regions.tsv` (y las
fracciones `GATE` si cambia la forma) **antes** de crear mundos definitivos; después mover tamaños no es compatible.
`VALDORIA`, `CUEVA`, `POSTA`, `UMBRAL` y los nodos intermedios son coordenadas fijas: revisalas.

## Sistemas
- `POSTA` + `/posta`: viaje en carruaje entre postas descubiertas (no en combate). Sin costo ni animación.
- `UMBRAL`: cámara con los doce marcos del End; las fortalezas vainilla ya no se generan en mundos de atlas.
- `AtlasSpawnersMixin`: sin patrullas, phantoms, mercader errante ni asedios.
- Expansiones: `atlas/lugunica_v1.expansions` (vacío). Cada archivo declara `BOUNDS`; un mundo lo adopta solo si no generó
  esa zona. Dentro de los límites rige el atlas compuesto: dejar 300 de margen para no crear escalones en el borde.

## Pendiente
Dimensiones definitivas de las estructuras; Nether y End siguen vainilla; formas de postas y Umbral son provisionales.
