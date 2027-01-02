# Integración de las decisiones aprobadas en el planificador de regiones (WORLD-01)

Estado: 1-ene-2027 23:10. **Especificación de diseño, sin implementar.** No se editó ningún archivo de `worldgen/`, `regions.json`, coordenadas, estructuras ni el generador: el usuario pidió no modificarlos en el mensaje anterior y `RegionPlanner` es trabajo de la cuenta de WORLD-01 (riesgo de conflicto). Lo que se entrega es lo que esa cuenta necesita para implementarlo sin rehacer nada. Si el usuario quiere que esta cuenta escriba el código, debe indicarlo expresamente. Sin compilar, sin pruebas, sin commit ni push.

## 1. Decisiones aprobadas que se integran
| # | Decisión (usuario, 1-ene-2027) | Estado |
|---|---|---|
| 1 | Capital y Mathers contiguas; sin separación artificial de 6 km | APROBADO |
| 2 | **Desfase del clúster: opción B (+32 bloques)** | APROBADO (23:10) |
| 3 | **Santuario dentro del territorio Mathers**, pero apartado: escondido entre bosques, con accesos discretos; no pegado a la mansión ni a Irlam | APROBADO (23:10) |
| 4 | Núcleos urbanos con identidad y separación natural | APROBADO |
| 5 | Mansión Roswaal con espacio y jardines propios | APROBADO |
| 6 | No modificar ni regenerar estructuras; no cambiar decisiones geográficas ya aprobadas; mantener reservas de expansión | APROBADO |
Las cifras que concretan 3 (distancias, radios, anchos) siguen siendo **PROPUESTAS** hasta que el usuario las revise.

## 2. Lectura del planificador actual (solo lectura)
Hechos del código (`RegionPlanner`, `RegionData`, `RegionRules`, `regions.json`):
- `plan(seed, groups, probe)` ordena los grupos por área descendente y llama a `placeStaged` para cada uno; cada grupo es un rectángulo `w × d` con estructuras en desfases `(rx, ry, rz)`.
- `search` genera candidatos con `candidate(...)`, comprueba anillo (`inRing`), separación entre huellas (`separated`, `gapBetween`, mínimo `SEPARATION` = 256) y encaje de cada estructura (`fit`: bioma según `RegionRules` y terreno tranquilo).
- Hoy son **8 grupos independientes**: `royal_capital` 1.206 × 1.151; `mathers_group` 643 × 778 (mathers en (144,0,0) y templo de Petelgeuse en (0,13,395)); `sanctuary` 409 × 271; `great_tree`; `augria`; `port_bloodsand`; `elven_lake_city`; `snow_forest` (nether_roof).
- Reglas de bioma ya existentes: Capital (templado, 0,70); Mathers (llanura, bosque, río, pradera…); Santuario (bosque, taiga, jungla, abedul…).
- No hay reglas entre grupos salvo la separación mínima. No hay nada de «contiguo», «hijo» ni «banda de distancia».

## 3. Diseño de integración

### 3.1 Clúster «Reino central» con desfase B [decisión 2 aprobada; implementación PROPUESTA]
Grupo sintético compuesto, **sin tocar `regions.json` ni las estructuras**:
```
reino_central  (dimensión overworld)
  mathers            rx=144  ry=0   rz=0      (igual que en mathers_group)
  petelgeuse_temple  rx=0    ry=13  rz=395    (igual que en mathers_group)
  royal_capital      rx=287  ry=0   rz=187    (base 255/155 del mapa base + 32/32)
  w = 1.493   d = 1.338     (2,0 km²; con entorno de 400: 2.293 × 2.138 = 4,9 km²)
```
Comprobaciones que ya hice (solo lectura, celdas de 16 × 16 de bloques no vacíos):
- Desfase A (0,0): **35** celdas compartidas entre Capital y Mathers.
- Desfase B (+32,+32): **0** celdas compartidas y **0** celdas vecinas (separación real de terreno ≥ 16 bloques). El contacto queda eliminado.
- Con +32 solo en un eje quedan 18 o 14 celdas compartidas: **hace falta el desplazamiento en los dos ejes**.
- Mansión (caja del mapa base x −331..−79, z −855..−762) a bloque no vacío más cercano de la Capital: ≈ 279 con B (≈ 247 con A).

Cómo encaja en el código existente, con cambios mínimos:
1. **Carga:** al construir la lista de grupos, si el mundo es nuevo, reemplazar los grupos `mathers_group` y `royal_capital` por `reino_central` (mismas estructuras, otro desfase). Un mundo ya creado conserva sus grupos guardados.
2. **Orden:** ponerlo antes de los demás (hoy el orden es por área: `augria` 2,17 km² queda primero y `reino_central` 2,0 km² segundo; no hay conflicto, pero conviene que sea explícito).
3. **Encaje:** `fit` ya evalúa cada estructura con su `(ox + rx, oz + rz)`: el bioma de cada una se comprueba contra su propia regla. Ninguna regla cambia.
4. **Persistencia:** el estado guarda `Placement(group, x, z, y por construcción)`; las claves `y` son ids de estructura (no cambian). Solo cambia el nombre de grupo (`reino_central`). **Riesgo:** cualquier código que busque `mathers_group` o `royal_capital` por nombre de grupo debe aceptar ambos (lista a revisar por WORLD-01: `RegionFeature`, `RegionFilter`, `RegionKeepOut`, `RegionLayout`, `RezeroCommand`, `ProtoPlan`).

### 3.2 Santuario dentro del territorio Mathers, apartado [decisión 3 aprobada; cifras PROPUESTAS]
El grupo `sanctuary` (409 × 271) pasa de «independiente» a **«hijo del clúster»**: se coloca después del clúster y dentro del territorio Mathers. Reglas de candidato (todas nuevas; ninguna cambia las existentes):

| Regla | Valor propuesto | Por qué |
|---|---|---|
| Pertenencia | el centro del Santuario queda dentro del **territorio Mathers** (T_M) | decisión 3 |
| T_M | disco de radio **2.600** centrado en la mansión, menos el núcleo de la Capital y su transición de 150 | cabe la banda del Santuario más su cinturón de bosque |
| Distancia a la mansión | **1.000–1.600** (centro del Santuario a centro de la mansión) | apartado, no pegado (en el mapa base estaba a ≈ 220) |
| Distancia a Irlam/Arlam | ≥ 1.000 | decisión 3; **la posición de Arlam en la estructura `mathers` no está medida**: mientras tanto se usa la mansión como proxy y se exige medir Arlam |
| Distancia al núcleo de la Capital | ≥ 1.500 | evitar que la Capital quede cerca |
| Sector | semiplano opuesto a la Capital respecto de la mansión (en el mapa base: norte/noroeste) | escondido |
| Cinturón de bosque | ≥ 80 % de las muestras de bioma (paso 64) en radio 800 son de la lista de la regla del Santuario | «escondido entre bosques» |
| Caminos principales | ningún camino principal a menos de 600 del centro (la barrera mide 224 de radio) | accesos discretos |
| Accesos | 1–2 senderos de 3–4 de ancho, sin camino de carruaje | decisión 3 |
| Exclusión | no entra en la zona propia de la mansión ni en la franja de 150 alrededor de Capital y Arlam | decisión 5 |
Si no hay candidato válido, el Santuario queda «sin colocar» con el motivo (comportamiento actual del planificador: nunca se fuerza); el reintento manual sigue igual.

Consecuencia sobre reservas: el territorio que hay que reservar para Mathers + Santuario es mayor que el «clúster + 400». Estimación [E]: T_M ≈ 21 km² (π · 2,6²) menos la parte de la Capital; junto con la Capital ≈ 24 km². La superficie reservada total pasa a ≈ 80 km² (ver `MATRIZ_UBICACIONES.md`), un 26 % del anillo 1.500–10.000.

### 3.3 Espacio propio de la mansión [decisión 5 aprobada; cifras PROPUESTAS]
Exclusión = caja de la mansión + 120 (N/E/O) + 260 al sur (jardines). En el marco del grupo (origen del grupo = esquina noroeste de `mathers_group`): mansión x 309..561, z 120..213 (de `MANSION_MATHERS.md`); exclusión x 189..681, z 0..473. Ningún camino principal ni construcción de la Capital entra; sí senderos rurales.

### 3.4 Reglas por clase de relación
Se mantienen tal cual en `REGLAS_DISTANCIA_WORLD01.md` (R1–R4, bandas, separaciones, corredores, reservas). Aquí solo cambia R1: el par Capital–Mathers usa el desfase B fijo y el Santuario se trata como R2 con banda 1.000–1.600 dentro de T_M.

## 4. Cambios concretos que haría la cuenta de WORLD-01 (lista de trabajo, no hecha)
1. `RegionData`: permitir un grupo compuesto con estructuras de varios grupos y un campo opcional `relations` (clase, banda, padre) sin romper el JSON actual (campos opcionales).
2. `RegionPlanner.search`: aceptar un predicado adicional por grupo (`child-of`, banda de distancia, sector, cinturón de bosque) evaluado después de `separated`.
3. `RegionPlanner.plan`: colocar primero los clústeres, después los hijos.
4. `regions.json` o archivo nuevo de relaciones: declarar `reino_central` y la relación del Santuario; **sin editar las estructuras**.
5. Persistencia y migración: mundos existentes no se reubican (decisión 5 de `COORDINACION/DECISIONES.md`); añadir un indicador de versión del layout.
6. Revisar los usos por nombre de grupo listados en §3.1.4.
7. Pruebas puras nuevas (descritas, no escritas): determinismo con semilla, clúster sin celdas compartidas, Santuario dentro de T_M y en banda, sin candidato ⇒ «sin colocar».

## 5. Riesgos y conflictos
- Cambiar los nombres de grupo puede romper código y guardados existentes: requiere migración cuidadosa.
- T_M grande (≈ 21 km²) puede no tener bosque suficiente en algunas semillas: el Santuario quedaría sin colocar; la alternativa es ampliar el radio o relajar el cinturón (decisión del usuario).
- El Santuario del mapa base está a ≈ 220 de la mansión; la nueva banda lo aleja (aprobado en espíritu, cifras a revisar).
- Medir Arlam es condición previa para aplicar «≥ 1.000 de Irlam».
- Desfase B verificado solo a escala de celdas de 16 × 16; no se comparó bloque a bloque.
- Nada de esto se compiló ni se probó.

## 6. Qué NO cambia
Estructuras, coordenadas del mapa base, terreno, generación de chunks, caminos ya trazados, `REZERO MAP`, el preset prototipo del Templo de Petelgeuse, mundos ya creados.
