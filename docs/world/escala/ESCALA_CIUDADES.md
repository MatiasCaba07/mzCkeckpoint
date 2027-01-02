# Escala de ciudades, aldeas y asentamientos

Certezas: ver `ESCALA_GLOBAL.md` §0. Todo [D] es propuesta a aprobar. No se toca ninguna estructura existente.

## 1. Capital Real
**Estructura existente [M]:** `royal_capital`, 1.206 × 231 × 1.151 (alto incluye torres y terreno), 443 piezas (`ESTRUCTURAS_REZERO.md`). Huella 1,39 km², ≈ 5.400 chunks.
**Medición de la revisión [M]:** leyendo los bloques no vacíos de las 443 piezas (celdas de 16 × 16), la capital ocupa 3.830 celdas = **0,98 km²** (71 % de la caja de 1,39 km²); el resto de la caja es aire. La caja envolvente de bloques no vacíos va de x −400 a 831 y de z −832 a 335 (coordenadas del mapa original).
**Clase:** E. **No se reduce.** Recorrerla de lado a lado: 4,7 min caminando (3,6 min corriendo); en diagonal (1.667): 6,5 min caminando.

**Distritos propuestos [D].** El canon (memoria, [C], verificar) habla de palacio, distrito noble, comercial, residencial y barrios bajos. Reparto de superficie como meta; **debe validarse contra una vista cenital de la estructura** (tarea propia de mapeo, sin modificar el NBT):

| Sector | % | Superficie | Lado equivalente | Contenido |
|---|---|---|---|---|
| Palacio Real y Distrito Noble | 25 % | 0,35 km² | ≈ 590 | Palacio, jardines, mansiones, plaza de armas, archivo |
| Distrito Comercial | 24 % | 0,33 km² | ≈ 575 | Mercados, gremios, posadas, almacenes, plaza principal |
| Distrito Residencial | 25 % | 0,35 km² | ≈ 590 | Viviendas de 2–4 plantas, patios, talleres |
| Barrios Bajos | 12 % | 0,17 km² | ≈ 410 | Calles estrechas, ruinas de casas, tugurios, mercado negro |
| Murallas, puertas, plazas, parques | 14 % | 0,19 km² | — | Murallas, 3–4 puertas, plazas, canales |

**Edificios [E]:** a 2.600–3.100 edificios/km² (densidad de Priestella: 6.250 edificios en 2,0 km²) sobre la superficie realmente ocupada (0,98 km²) salen 2.550–3.000; descontando palacio y parques, **2.100–2.700 edificios** (corrige la cifra anterior de 3.000–3.800, que usaba la caja completa).
**Calles:** principal 12–16 de ancho; secundaria 6–8; callejón 3–4 (ver `ESCALA_ARQUITECTURA.md`).
**Espacio de exploración:** interiores explorables en ≈ 15 % de los edificios (320–410); palacio completo por plantas.

## 2. Priestella (decidida por el usuario [U])
- Radio interior 800 (Ø 1.600), muralla 800–816, lago y muelles hasta 1.500. Cinco zonas concéntricas: centro 0–162, anillos hasta 800 con canales de 12 de ancho; cuatro distritos en sentido horario desde la puerta este; cuatro torres de control.
- ≈ 6.250 edificios intramuros [E, del diseño]. Cruce puerta a puerta: 1.600 bloques = 6,2 min caminando, 4,8 min corriendo.
- **Se usa tal cual. Este trabajo no la modifica** (condicionada al prototipo según su propio documento). Se usa como patrón de densidad para el resto.

## 3. Aldea Irlam (en el repo: «Arlam») [M existencia / D tamaño]
**Corrección de la revisión (1-ene):** el manifiesto dice que la estructura `mathers` (499 × 778) ya conserva «Mansión Roswaal, jardines, aldea de Arlam, cabañas de Amrod, pasadizo secreto, caminos y bosque». Irlam **ya existe dentro de la estructura**; su tamaño real **no se midió** (pendiente: lectura de bloques de `mathers`). La propuesta de abajo queda solo como **referencia de clase B para una aldea nueva** y NO se aplica a Irlam. La distancia a la mansión tiene que ser menor que ≈ 900 (cabe dentro de la estructura); se retira el objetivo de 1.200.
- Referencia de clase B, 260 × 260 (0,068 km²), 40–55 edificios (casas de 8×10 a 12×14, taberna, herrería, molino, iglesia pequeña, establo, almacenes de grano), una plaza de 30×30 y un camino principal de 7 de ancho.
- Tamaño de población objetivo: unas 150–250 personas (≈ 4 por casa) [E]. Canon sobre la población: sin verificar [C].
- Distancia a la mansión: la real de la estructura `mathers`, sin medir. Canon: «la aldea más cercana a la mansión» [C].
- Pendiente: medir la aldea real dentro de `mathers`.

## 4. Santuario (aldea y tumba) [M]
- `sanctuary_village_tomb`: 409 × 271 × 62 (0,11 km²), 54 piezas, incluye aldea, mausoleo, caminos y bosque. La **aldea** sola mide ≈ 169 × 168 (X −275..−107, Z −1242..−1075; `AUDITORIA_MAPA_REZERO.md`; su nombre «Arlam» figura allí como *deducido* y choca con el manifiesto, que pone Arlam dentro de `mathers`: **nombre sin resolver**). Centro aprox. −292, −1159 (`MAPA_REZERO`) o −306, −1159 (barrera, radio 224); las dos cifras coexisten en los documentos; barrera de mapa de radio ≈ 210–224 (`SANTUARIO_MAPA.md`, `MAPA_REZERO.md`).
- Clase B alta. Se conserva. Su entorno se define en `ESCALA_REGIONES.md` §5.

## 5. Valdoria (original del proyecto [U]) [M]
- Pueblo 144 × 144 (`VALDORIA.md`), 10 casas, posada de 3 plantas, biblioteca, herrería, guardia con torre; sin muralla. Bosque de radio 400 (0,50 km²). Clase B.
- Encaja con Irlam: ambas son aldeas de 0,02–0,07 km²; Valdoria es la más densa (0,021 km² con ≈ 22 edificios).

## 6. Ciudades exportadas del mapa [M] con su clase real
| Estructura | Medida | Superficie | Clase real | Observación |
|---|---|---|---|---|
| `augria_capital` («Capital de las Dunas de Augria», «Ciudad y terreno») | 187 × 206 | ≤ 0,039 km² (incluye terreno) | B/C | **Pequeña para llamarse capital;** la caja incluye terreno, la ciudad es aún menor. |
| `port_bloodsand` | 236 × 246 | 0,058 km² | B/C | Puerto menor. |
| `elven_lake_city` | 276 × 326 | 0,090 km² | C baja | Ciudad élfica menor. |

**Propuesta [D] (sin alterar las estructuras):** en mundos nuevos, rodear cada una con un *anillo de asentamiento* generado aparte (arrabales, campos, muelles, campamentos) hasta la clase D (Augria ≈ 900 × 900) o C (las otras dos ≈ 450 × 450), de modo que el núcleo exportado quede intacto y la ciudad tenga escala de ciudad. El anillo es un trabajo nuevo; requiere aprobación y coordinación con WORLD-01 porque reserva territorio.

## 7. Mirula
El repo no contiene datos de Mirula (ni estructura, ni documento, ni código). **No se diseña sin que GEO-01 confirme qué es y dónde queda.** Se deja una plantilla de clase D (800–1.200 de lado) como reserva, marcada [D] especulativa.

## 8. Criterios para ciudades futuras [D]
1. Elegir clase (A–E) antes de dibujar nada; la clase fija huella, edificios y tiempo de cruce.
2. Todo asentamiento necesita: una plaza (≥ 20×20 en clase B, ≥ 60×60 en D/E), un eje principal de calle y un punto reconocible de lejos (torre, árbol, campanario) para orientación.
3. Densidad de edificios: B 1.000–1.600/km²; C 1.800–2.600; D/E 2.600–3.400 [E].
4. Relación espacio público/edificado ≥ 25 % en D/E.
5. No construir el 100 % del interior: 10–20 % explorable, el resto fachada con volumen real.
6. Nunca menos de 2 accesos en clase C o mayor (un jugador no debe quedar atrapado por un evento de historia).
