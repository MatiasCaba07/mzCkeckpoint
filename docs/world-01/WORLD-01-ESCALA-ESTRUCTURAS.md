# WORLD-01: medidas reales de estructuras y compatibilidad con el atlas (2-ene-2027)

Sin compilar, sin CI, sin Minecraft, sin tocar estructuras ni generador. Medido leyendo los NBT reales de
`src/main/resources/data/mzcheckpoint/structure/**` (idénticos en `main` y `feature/world-01`) y cruzado con
`atlas/lugunica_v1.txt` y `regions/regions.tsv` de `feature/world-01` (cabeza `1d538d6`). Nada de esto fue probado en el juego.

## Integración en WORLD-01: `lugunica_v2` (2-ene-2027, sin compilar ni probar)

El preset "Lugunica (mundo propio)" usa ahora `lugunica_v2`. `lugunica_v1.txt` no cambió.

### Diferencias v1 → v2
| Punto | v1 | v2 | Motivo |
|---|---|---|---|
| Huella de Augria | 1550×1400 | 1550×1351, mismo origen (31232, −704) | 49 bloques finales sin contenido |
| `lago_puerto` (centro z) | 4100 (a 104 del Puerto) | 4200 (≈204) | holgura ≥ 200 |
| `lago_noreste` (centro z) | −13300 (a 172 de la Ciudad élfica) | −13340 (≈212) | holgura ≥ 200 |
| Lifaus | sitio al azar a ~5 km, con un segundo árbol generado | eje del Gran Árbol real (−1736, −411) | un solo Árbol de Flugel, en la transición |
| Camino al Árbol | no había | `camino_arbol` (345 m) | acceso |

### Correcciones a las secciones 5 a 8
- **Augria: no usar 1.238.** La ciudad de Augria llega a z = 1351 dentro del grupo; con 1.238 quedaba fuera. El valor correcto es 1.351.
  Se recorta en el atlas (`SITE … 0 49`), no en `regions.tsv`, para no alterar otros presets ni mundos.
- **Torre:** `ORIGIN_Y` = 35 (no 28). Bloque más alto en Y = 319, el límite: entra sin margen y no puede crecer en altura.
- **Suelos:** coinciden con el atlas salvo desfases heredados del mapa original entre piezas de un grupo
  (caminos de Augria +1, templo de Petelgeuse +2, base de la Torre +7). No se tocan.
- **Bosque nevado:** `NETHER x z` es la esquina noroeste; ocupa x 2000..2860, z 2000..2873, Y desde 128.
- **Lifaus:** la región del atlas es el territorio; el sistema del encuentro se centra en el Árbol y en atlas v2 no
  genera su árbol, pradera ni arena procedurales.

### Comprobaciones (script sobre los datos; nada ejecutado en el juego)
- Sin solapes entre cajas medidas, Priestella, Valdoria (radio 400), cueva, postas y Umbral.
- Capital–Árbol 1.019, Árbol–Mathers 1.021, Capital–Mathers 2.221, Mathers–Santuario 1.686, Mathers–cueva 676.
- Ningún lago a menos de 200 de una construcción; ningún camino cruza una huella fuera de su tramo de entrada.

### Mundos existentes
Cada mundo guarda el nombre de su atlas: los de v1 siguen igual y no se mueve ni regenera nada. Un árbol de Lifaus ya
validado o caído conserva su sitio. El alto recortado no cambia el origen de Augria.

### Abierto (WORLD-01 **no** está terminado)
1. **Mirula** no tiene sitio ni medidas.
2. En v2 el Árbol **no se derriba físicamente** en el encuentro (solo cambia el estado) y no hay arena: falta un
   derribo para la estructura, como `MapTreeFall` en mundos del mapa.
3. Sin medida propia: Irlam, Palacio, jardines de la Mansión, Torre sin escudo.
4. Accesos sin verificar en el juego (que las entradas tengan paso).

---
## 0. Conceptos (se mantienen separados)
- **Volumen físico**: espacio con bloques no-aire dentro de las piezas NBT. Es lo único medido aquí con certeza alta.
- **Área funcional**: jardines, patios, caminos, accesos y zonas exteriores que la estructura necesita. Solo se da un valor donde hay dato en los archivos; el resto es **propuesta**.
- **Reserva territorial**: espacio libre para ampliar. Es decisión de diseño, no medida (ver `docs/world/escala/`).

## 1. Método (igual para todas)
1. Por cada estructura se leen todas las piezas de `regions.tsv` (`nombre ox oy oz sx sy sz`) con `nbtlib`.
2. **Caja no-aire**: mínimo/máximo de bloques distintos de aire, en el marco de la estructura (0,0,0 = esquina mínima NW-abajo, +x este, +z sur, sin rotación).
3. **Caja construida**: igual, pero excluyendo un conjunto declarado de bloques naturales (terreno, vegetación, hojas, menas, agua).
4. **Celdas de 16×16**: cuántas celdas tienen al menos 1 bloque no-aire y cuántas son «densas» (≥100 bloques construidos).
5. Se compara con el tamaño declarado en `regions.tsv` (0 piezas con tamaño distinto al archivo).
Limitación: «construido» depende de la lista de bloques naturales que elegí; la caja no-aire no depende de ella.

## 2. Tabla general (volumen físico, estructuras con NBT)
Medida = caja no-aire X×Y×Z. «Declarada» = `regions.tsv`. Certeza: **A** = medido en archivos; **B** = medido pero el rol/ubicación no está verificado.

| Estructura (id) | Declarada | Medida no-aire | Caja construida (X×Y×Z) | Celdas 16² con bloques / densas | Certeza |
|---|---|---|---|---|---|
| Capital Real (`royal_capital`) | 1206×231×1151 | 1206×231×1151 | 1206×228×1151 | 3.773 / 2.605 (0,97 km² de 1,39) | A |
| Aldea/territorio Mathers, incluye Mansión (`mathers`) | 499×119×778 | 499×119×778 | 499×117×778 | 1.300 / 900 (0,33 km² de 0,39) | A |
| Templo de Petelgeuse (`petelgeuse_temple`) | 144×95×126 | 144×95×126 | 144×90×126 | 72 / 50 | A |
| Árbol de Flugel (`great_tree`) | 181×142×239 | 181×142×239 | 181×134×198 | 180 / 48 | A |
| Santuario, aldea y tumba (`sanctuary_village_tomb`) | 409×62×271 | 409×62×271 | 409×62×271 | 442 / 409 | A |
| Bosque nevado del Santuario (`sanctuary_snow_forest`, nether_roof) | 860×48×873 | 860×48×873 | 860×48×873 | 2.970 / 2.860 | A |
| Augria – caminos (`augria_roads`) | 1550×67×1400 | **1541×67×1207** | 1538×38×1205 | 441 / 166 | A |
| Augria – Torre de las Pléyades y escudo de hielo (`augria_tower_ice`) | 301×285×211 | 301×285×211 | 301×285×211 | 266 / 115 | A (ver nota T) |
| Augria – capital de las Dunas (`augria_capital`) | 187×45×206 | 187×45×206 | 187×45×206 | 156 / 125 | A |
| Augria – sala pradera (`augria_room_meadow`) | 207×51×203 | **194×51×194** | 173×51×167 | 149 / 57 | A |
| Augria – sala túnel (`augria_room_tunnel`) | 239×32×45 | **228×30×36** | 228×30×34 | 45 / 45 | A |
| Puerto Bloodsand (`port_bloodsand`) | 236×76×246 | 236×76×246 | 227×76×246 | 240 / 147 | A |
| Ciudad del lago élfica (`elven_lake_city`) | 276×117×326 | 276×117×326 | 276×117×326 | 378 / 275 | A |

Notas: **T** la torre mide 285 en Y; con el origen vertical de `RegionLayout` (suelo del sitio − `ground` de la estructura = 61−33 = 28) el techo queda en Y≈313, a 6 bloques del límite 319. Es el caso más justo; verificarlo contra `ORIGIN_Y` de `RegionPlanner` (no lo leí). Los demás techos quedan en Y ≤ 266 con esa misma cuenta.

### Posición dentro de los grupos (de `regions.tsv`, marco del grupo)
- `mathers_group` 643×778: `mathers` en (144,0,0); `petelgeuse_temple` en (0,13,395) → el templo queda pegado al borde oeste de Mathers (tramo z 395..521 del grupo).
- `augria` 1550×1400: `augria_roads` (0,21,0), `augria_tower_ice` (940,0,320), `augria_capital` (1000,20,1145). Lo realmente ocupado de los caminos es z 31..1237: los últimos ~163 de los 1400 declarados están **vacíos**; la capital de Augria (z 1145..1351) cae parte dentro de esa franja.
- Orientación: no hay rotación en la colocación (solo el espejo interior de Priestella), por lo que **ninguna medida cambia con la rotación** en las estructuras con NBT.

## 3. Volumen físico de lo procedural (de constantes del código, no de NBT)
Certeza **B**: leído de código de `feature/world-01`, sin ejecutar.

| Elemento | Medidas | Fuente |
|---|---|---|
| Priestella | ciudad radio 800 (murallas 800–816, muelles 816–832), lago hasta 1.500; pasarelas de medio ancho 6 hasta 1.500; zonas: centro 0–162, canales a 162/322/490/650 (12 de ancho), anillos 174–322, 334–490, 502–650, 662–800; muralla Y 88, lago Y 62, pisos 49/53/57/61/65 | `PriestellaPlan` |
| Valdoria | radio 400 (aldea 72, mezcla 24); se coloca entre 600 y 4.000 de Mathers, fija en el atlas en (1792, 70, 1600) | `ValdoriaModel`, `ValdoriaSite` |
| Cueva de la Bruja | caja 124×252 (x −16..108, z −16..236), ancha 188 (x −40..148), casco 3, sala de arena en (66, 196) radio 33, prof. −52; margen a Mathers 96; fija en (−3950, 80, 1000) | `CaveModel`, `CaveSite` |
| Llanura de Lifaus | cuadrado 400×400 (HALF 200) + falda 32; pradera radio 110; arena radio **100** (interior 37, altura máx. 8); despeje = HALF+24 | `LifausSite/Terrain/Meadow/Arena` |

(Corrección a documentos anteriores: el radio de la arena es 100, no 130; el «área ocupada» de la Capital es 0,97 km² con bloques, no la caja entera.)

## 4. Mansión Roswaal, Irlam/Arlam y Santuario
- **Mansión**: no es una estructura aparte; está dentro de `mathers`. Caja medida por bloques: marco del grupo x 309..561, z 120..213 (252×93, centro (435,167)). Absoluto en el atlas: x −3163..−2911, z −264..−171. Su altura/jardines exactos **no se midieron por separado** (Certeza B).
- **Aldea Irlam/Arlam**: el manifiesto la ubica en `mathers`; su caja propia **no se midió** (falta un criterio para separarla de las demás construcciones de la pieza). Pendiente.
- **Santuario**: el archivo `sanctuary_village_tomb` mide 409×271 (la aldea sola ≈169×168 según la auditoría del mapa); el bosque nevado es otra dimensión (nether_roof, 860×873).
- **Palacio/Capital**: una sola pieza de 443 sub-piezas; no se separó el palacio. Pendiente.

## 5. Compatibilidad con la distribución publicada (atlas `lugunica_v1`)
Esquina = `snap(centro − ancho/2)` a múltiplos de 16 (fórmula de `Atlas.java`). Huellas resultantes (x0, z0, x1, z1):

| Sitio | Huella | Tamaño |
|---|---|---|
| royal_capital | (−608, −576, 598, 575) | 1206×1151 |
| great_tree | (−1808, −512, −1627, −273) | 181×239 |
| mathers_group | (−3472, −384, −2829, 394) | 643×778 |
| sanctuary | (−5232, −1664, −4823, −1393) | 409×271 |
| augria | (31232, −704, 32782, 696) | 1550×1400 |
| port_bloodsand | (29504, 3200, 29740, 3446) | 236×246 |
| elven_lake_city | (20096, −12608, 20372, −12282) | 276×326 |

**Separación borde a borde (m):** Capital–Árbol 1.019; Árbol–Mathers 1.021; **Capital–Mathers 2.221** (el Árbol queda en el medio, alineado en z); Mathers–Santuario 1.351 (x) × 1.009 (z) → 1.686 en diagonal; Capital–Santuario 4.293; Augria–Port Bloodsand 1.492 (x) × 2.504 (z) → 2.915.

**Conclusiones (sobre medidas, no sobre el juego):**
1. **Sin solapes.** Ningún par de huellas se toca (el `checkOverlaps()` del atlas tampoco debería fallar; no se ejecutó).
2. **Capital–Mathers contiguos con transición**: la llanura de Lifaus (región centro (−1750,0), 1100×1700) y el Árbol (1.019 / 1.021 de cada lado) llenan el intervalo de 2.221; no están pegados. Coincide con lo decidido.
3. **Santuario dentro de Mathers y apartado**: centro (−5028,−1529) está dentro de la elipse del bosque de Mathers (valor 0,46 < 1) y dentro del bosque del Santuario. Distancia de huella a la caja de la Mansión ≈ 2.007 (centro a centro 2.384). Mis propuestas anteriores (1.000–1.600) eran más cortas; el atlas las supera y sigue siendo «apartado»; no requiere cambio.
4. **Mansión en su territorio**: a 2.2 km de la Capital; la puerta `mansion` (u 0,68 v 0) cae en (−3035, −384), borde norte del grupo, a ≈ 120 de la caja de la Mansión. Las 5 puertas revisadas (Capital oeste (−308,−34) y este (342,−26); Mathers aldea (−2922,314) y mansión; Santuario sur (−5113,−1396)) caen en celdas de 16 con bloques; no comprobé que haya paso libre (Certeza baja).
5. **Atlas vs. mis documentos de escala**: `docs/world/escala/` proponía un racimo `reino_central` pegado (Capital a 6 bloques, desfase B +32). El atlas publicado **no usa ese racimo**: coloca Capital y Mathers por centros separados. Para WORLD-01 manda el atlas; el racimo solo aplica a mundos sin atlas. El desfase B no requiere acción en el atlas (el `snap` ya alinea a 16).
6. **Incompatibilidades / huecos de medidas** (nada se movió):
   - `augria` declara 1550×1400 pero lo construido ocupa ≈1541×1207 (abs z −673..533): 163 de z sin caminos; riesgo: el tamaño de `regions.tsv` sobreestima en z. Propuesta: en `lugunica_v2` ajustar el alto a 1.238 o mantenerlo como reserva.
   - Salas `augria_room_meadow` (207×51×203 vs 194×51×194) y `augria_room_tunnel` (239×32×45 vs 228×30×36) declaran más de lo que tienen; no afecta solapes.
   - Lago del Puerto (29620, 4100, 900×550): 104 de separación con `port_bloodsand` (z máx. 3446 vs lago desde ≈3550). Justo; revisar al ajustar.
   - Capital: `GATE` por fracción de la caja; el bloque denso empieza en x 32 (declarado desde 0): no cambia las fracciones, pero el extremo oeste tiene 32 de terreno vacío.
   - `VALDORIA` (1792,1600, radio 400) y `CUEVA` (−3950,1000, caja 124×252 + 96) no tocan ninguna huella (Valdoria a ≥1.392 de x; cueva a ≈600 de z de Mathers). `PRIESTELLA` (−36000,0): lago 1.500 cabe en la región 3200.
   - El Santuario de Nether (`snow_forest`, 860×873 en `NETHER 2000 2000`): no verifiqué cómo se ancla (centro/esquina); queda pendiente.

## 6. Distancias mínimas recomendadas (propuestas, no medidas)
- Huella a huella entre sitios principales: ≥ 1.000 (el atlas ya da ≥ 1.019).
- Mansión a Capital: ≥ 2.000 (atlas: 2.2 km desde la huella).
- Santuario a Mansión: ≥ 1.500 (atlas: 2.0 km).
- Cueva a Mathers: 96 (`CaveSite`) — subir si el grupo crece.
- Lago/río a huellas: ≥ 200 (el Puerto queda en 104).
- Margen por escala: si las estructuras se escalan ×1,5/×2 el tamaño se mide desde `regions.tsv`; a ×2 Capital–Mathers bajarían de 2.221 a ≈ 1.300 con el mismo centro (cálculo de huella, sin ejecutar).

## 7. Cambios de atlas/datos que necesita WORLD-01
1. Ajustar alto de `augria` (o aceptar la franja vacía); mover el Puerto 100+ m hacia el norte/oeste o acortar `lago_puerto` si se quiere holgura.
2. Si se cambian tamaños en `regions.tsv`, recalcular las fracciones `GATE` (p. ej. Capital) y pasar el atlas a `lugunica_v2.txt` (v1 es inmutable una vez publicado).
3. Confirmar ubicación y límites de Lifaus en el atlas (no hay línea `SITE` para el cuadrado 400×400; solo la región).
4. Confirmar anclaje del Nether (`NETHER snow_forest 2000 2000`).
5. Leer `RegionPlanner.ORIGIN_Y` para validar el techo de la Torre (313).

## 8. Pendiente de medir y certezas
- Sin medida propia: Irlam/Arlam, Palacio, Mansión (jardines/patios/altura), Torre de las Pléyades sin su escudo, jardines y reservas reales de cada estructura.
- Procedural (Priestella, Valdoria, Cueva, Lifaus): valores de código, no comprobados al ejecutar.
- Certezas: cajas no-aire y declaradas = **A**; posiciones absolutas derivadas del atlas = **B** (cálculo, no comprobado en el juego); distancias recomendadas = **propuesta**.

---
## Anexo: contenido previo de este documento (cuenta WORLD-01, conservado sin cambios)


### Disposición (decisión del usuario)
Territorios Capital–Mathers contiguos, con Lifaus y el Árbol de Flugel como transición; sin separación de 6 km.
Núcleos a ~2,2 km de borde a borde (~1,3 km con estructuras al doble). Santuario dentro del territorio Mathers, apartado.

### Escala de estructuras
- El atlas fija el **centro** de cada sitio; el tamaño sale de `regions/regions.tsv`. Las entradas (`GATE`) son fracciones.
- El radio de Priestella sale de `PriestellaPlan.LAKE_RADIUS`. Si dos construcciones se superponen, error con sus nombres.
- Revisado por script (no en el juego): escalas 1, 1,5 y 2.

**A la cuenta de modelos y construcciones:** cuando las dimensiones sean definitivas, actualizá `regions.tsv` (y las
fracciones `GATE` si cambia la forma) **antes** de crear mundos definitivos; después mover tamaños no es compatible.
`VALDORIA`, `CUEVA`, `POSTA`, `UMBRAL` y los nodos intermedios son coordenadas fijas: revisalas.

### Sistemas
- `POSTA` + `/posta`: viaje en carruaje entre postas descubiertas (no en combate). Sin costo ni animación.
- `UMBRAL`: cámara con los doce marcos del End; las fortalezas vainilla ya no se generan en mundos de atlas.
- `AtlasSpawnersMixin`: sin patrullas, phantoms, mercader errante ni asedios.
- Expansiones: `atlas/lugunica_v1.expansions` (vacío). Cada archivo declara `BOUNDS`; un mundo lo adopta solo si no generó
  esa zona. Dentro de los límites rige el atlas compuesto: dejar 300 de margen para no crear escalones en el borde.

### Pendiente
Dimensiones definitivas de las estructuras; Nether y End siguen vainilla; formas de postas y Umbral son provisionales.
