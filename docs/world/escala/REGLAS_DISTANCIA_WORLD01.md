# Propuesta de reglas de distancia entre grupos, para WORLD-01

Estado: 1-ene-2027. **Solo propuesta en papel.** No se modificó el generador, `RegionPlanner`, coordenadas, caminos ni estructuras. Sin compilar ni probar. Sin publicar (espera autorización del usuario).

## 0. Qué está aprobado y qué no
| Marca | Significado |
|---|---|
| **APROBADO** | Lo dijo el usuario el 1-ene-2027 18:31 |
| **PROPUESTO** | Lo propone este trabajo; requiere revisión del usuario y de WORLD-01 |

**APROBADO por el usuario:**
1. Capital Real y territorio de Mathers son **regiones geográficamente contiguas**, siguiendo la distribución del mapa base. Se descarta la distancia obligatoria de 6 km.
2. Contiguas ≠ núcleos urbanos pegados: debe haber transición geográfica coherente (campos, caminos, bosques, pequeños asentamientos, terreno natural) entre las construcciones principales.
3. La mansión Roswaal conserva su espacio territorial propio.
4. No se modifican las estructuras existentes para lograrlo.
5. Hay que preparar reglas de distancia entre grupos que contemplen: distancia entre núcleos urbanos, entre límites territoriales, separación entre estructuras, áreas naturales de transición, corredores de caminos, rutas comerciales, espacio reservado para futuras regiones, restricciones anti-solapamiento y excepciones para contiguas por diseño.
6. **No hay una distancia universal**: las reglas distinguen regiones contiguas, asentamientos cercanos, ciudades distantes y territorios separados por accidentes geográficos.
7. **(1-ene 23:10) Desfase del clúster: opción B (+32 bloques)**, para evitar solapamientos y conservar la continuidad geográfica.
8. **(1-ene 23:10) El Santuario permanece dentro del territorio Mathers** (planteamiento del mapa base), pero **apartado**: escondido entre bosques, con accesos discretos, no pegado a la mansión ni a Irlam.
9. Siguen vigentes: contigüidad, sin 6 km artificiales, identidad y separación natural de los núcleos, mansión con su espacio y jardines, estructuras intactas, decisiones geográficas ya aprobadas, reservas de expansión.

**Todo lo demás de este documento (cifras, bandas, anchos, órdenes de colocación) es PROPUESTO.**

## 1. Vocabulario [PROPUESTO]
- **Núcleo (N):** la construcción principal (estructura exportada o ciudad). Su caja de bloques no vacíos.
- **Huella (F):** la caja que hoy reserva el planificador (`footprint` de `regions.json`).
- **Territorio (T):** núcleo + entorno jugable (ver `ESCALA_REGIONES.md`).
- **Transición (Tr):** franja de terreno natural entre dos N o T, sin construcciones de clase B o mayor.
- **Corredor (C):** franja reservada para caminos entre dos lugares.
- **Ruta comercial (RC):** cadena de corredores con paradas intermedias.
- **Reserva (Rv):** territorio o parcela que se deja sin asignar a propósito.

## 2. Cuatro clases de relación [PROPUESTO]
| Clase | Cuándo aplica | N ↔ N | T ↔ T | Huella ↔ huella | Transición | Corredor | Excepción a la separación de 256 |
|---|---|---|---|---|---|---|---|
| **R1 Contigua por diseño** | el mapa base las coloca juntas y el usuario lo aprobó (Capital ↔ Mathers) | banda medida en el mapa base (ver §3), nunca menor | comparten una franja de transición; no se solapan en construcciones | pueden tocarse en el borde del terreno; las construcciones no | ≥ 150 y hasta 400 | obligatorio, ≥ 2 caminos | **Sí** para el contacto de terreno; **no** para núcleos |
| **R2 Asentamientos cercanos** | aldea ↔ aldea, aldea ↔ ciudad en el mismo dominio | 600–2.500 | separados | ≥ 300 | ≥ 150 | obligatorio, ≥ 1 camino | No |
| **R3 Ciudades distantes** | ciudad ↔ ciudad | banda por par (ver §4) | separados con Tr ≥ 400 | ≥ 1.000 | ≥ 400 | ≥ 1 ruta comercial; 2 si E ↔ E | No |
| **R4 Separadas por accidente geográfico** | mar, lago grande, desierto, cordillera, río mayor | no se fija por distancia: se fija por el accidente | el accidente es la Tr | según el accidente | el propio accidente (300–1.500) | paso obligatorio (puerto, puente, paso, vado) | No |

Un mismo par de lugares tiene **una** clase. No hay valor único: cada clase tiene su propia banda.

## 3. Capital ↔ Mathers (R1, APROBADA la contigüidad; cifras PROPUESTAS)
### 3.1 Datos medidos en el mapa base (solo para orientar el diseño, no son coordenadas del mundo nuevo)
| Dato | Valor | Certeza |
|---|---|---|
| Orígenes de las estructuras | `mathers` (−496, −975); `mathers_group` (con el templo) (−640, −975); `royal_capital` (−385, −820) | [M] manifiesto |
| Desfase capital respecto del grupo de Mathers (x, z) | (+255, +155); respecto de la estructura `mathers`: (+111, +155) | [M] cuenta |
| Mansión Roswaal (caja) | x −331..−79, z −855..−762 (calculada con «GX = −640, GZ = −975» de `MANSION_MATHERS.md`; interpretación: GX/GZ es la esquina del grupo) | [E] |
| Bloque no vacío de la Capital más cercano a la mansión | ≈ 247 bloques | [M] (celdas de 16 × 16) |
| Celda «densa» de la Capital más cercana a la mansión (> 3.000 bloques por celda, heurística de construcción) | ≈ 323 bloques | [E] heurística |
| Centro de la mansión ↔ centro de la Capital | ≈ 705 bloques | [M] |
| Contacto de terreno entre ambas | 35 celdas de 16 × 16 (x −400..−81, z −448..−193) | [M] |

### 3.2 Reglas propuestas
1. **Clúster rígido «Reino central»** [PROPUESTO]: `mathers_group` y `royal_capital` se colocan como un solo bloque con un desfase fijo. WORLD-01 decide dónde cae el bloque; el desfase entre ellos no cambia. Eso respeta la distribución del mapa base (la Capital queda al sureste de la mansión).
2. **Desfase: opción B APROBADA (1-ene 23:10).** Las otras dos se conservan solo como registro:
   - **A. Fiel:** desfase exacto del mapa base (+255, +155). Las 35 celdas de contacto se pisan: hay que fijar qué estructura gana en el solape.
   - **B. Fiel + 32 — APROBADA:** (+287, +187). Verificado con celdas de 16 × 16: **0 celdas compartidas y 0 vecinas** (con A había 35; con +32 en un solo eje siguen 18 o 14). Terreno separado ≥ 16 bloques; la mansión queda a ≈ 279 del bloque no vacío más cercano de la Capital.
   - **C. Fiel + 200 × 120:** (+455, +275). Mansión a ≈ 450; da más transición, pero se aparta más del mapa base.
3. **Transición natural:** la franja entre mansión y Capital es terreno de campos, bosque y caminos; sin construcciones mayores que clase A (caseríos, puestos, granjas, posadas de camino). Ancho mínimo = distancia real entre núcleos; no se rellena con construcciones.
4. **Espacio propio de la mansión [APROBADO en principio; cifras PROPUESTAS]:** zona de exclusión = caja de la mansión + 120 al norte, este y oeste + 260 al sur (jardines; la entrada mira al sur). En coordenadas del mapa base: x −451..41, z −975..−502. Ninguna construcción ni camino principal de la Capital entra ahí; los senderos rurales sí.
5. **Territorio unificado:** huella declarada del clúster con B = 1.493 × 1.338 (2,0 km²); con 400 de entorno 2.293 × 2.138 ≈ 4,9 km², en lugar de sumar dos territorios separados. El «Dominio de Mathers 2.500 × 2.500» anterior queda reemplazado. Al incluir el Santuario dentro del territorio Mathers (decisión 8), el territorio Mathers debe reservar además el disco de radio 2.600 descrito en `INTEGRACION_PLANIFICADOR_WORLD01.md` §3.2.
6. **Corredores:** ≥ 2 caminos entre la Capital y Mathers (uno principal de carruaje de 7–9 de ancho y uno secundario), más la conexión con Irlam/Arlam, que ya está dentro de `mathers`.
7. **Precedencia de bloques en zonas de contacto** (solo opción A): no vacío sobre aire; si ambos no vacíos, gana Mathers (su borde es de terreno y caminos y pierde menos). Nunca se modifica el NBT de las estructuras.

## 4. Bandas entre ciudades distantes (R3) [PROPUESTO]
| Par | Banda núcleo ↔ núcleo | Mín. territorio ↔ territorio | Corredores |
|---|---|---|---|
| Reino central (Capital) ↔ Priestella | 8.000–14.000 | 1.000 | 1 ruta comercial principal + 1 secundaria |
| Reino central ↔ Ciudad de Augria | 7.000–12.000 | 1.000 | 1 + 1 (por el borde del desierto) |
| Reino central ↔ Ciudad Élfica del Lago | 5.000–10.000 | 800 | 1 |
| Ciudad de Augria ↔ Puerto Arenasangre | 3.000–5.000 | 400 | 1 (caravana y costa) |
| Ciudad de Augria ↔ Torre de las Pléyades | 2.500–4.500 | 300 | 1 (ruta por dunas) |
Estas bandas reemplazan los valores puntuales de la tabla anterior (`ESCALA_REGIONES.md` §3) para los pares de ciudades; los tiempos se calculan con 4,3 / 5,6 / 9 bloques/s. Cualquier valor dentro de la banda es válido.

## 5. Asentamientos cercanos y dominio (R2) [PROPUESTO]
- Mansión ↔ Arlam: la real (< ≈ 900, dentro de `mathers`), sin medir.
- **Santuario (APROBADO dentro del territorio Mathers; cifras PROPUESTAS):** se trata como R2 «hijo» del clúster: centro a 1.000–1.600 de la mansión, ≥ 1.000 de Irlam/Arlam (Arlam sin medir: se usa la mansión como proxy hasta medirla), ≥ 1.500 de la Capital, en el semiplano opuesto a la Capital, con cinturón de bosque (≥ 80 % en radio 800), ningún camino principal a menos de 600 y 1–2 senderos de 3–4 de ancho. En el mapa base estaba a ≈ 220 de la mansión; aquí se aleja a propósito. Detalle y pruebas en `INTEGRACION_PLANIFICADOR_WORLD01.md` §3.2.
- Santuario ↔ Llanura de Lifaus/Árbol: 1.500–3.000 (R2).
- Templo de Petelgeuse ↔ Mathers: ya forman el grupo `mathers_group` (contiguo, x −496).
- Cueva de Petelgeuse: se mantiene su regla de código actual (el lugar válido más cercano a Mathers).

## 6. Territorios separados por accidentes (R4) [PROPUESTO]
| Lugar | Accidente | Banda del accidente | Paso obligatorio | Tiempo de cruce objetivo |
|---|---|---|---|---|
| Priestella | lago (Ø 3.000) y muelles | 1.500 desde el centro | puente Tigracy ≈ 650 + barca | según diseño de Priestella |
| Puerto Arenasangre | costa / agua | costa adyacente | puerto | — |
| Ciudad Élfica del Lago | lago | el propio lago de la pieza | camino de ribera | — |
| Augria | desierto (36 km²) | borde difuso de 300–800 con cambio gradual de bioma | rutas de caravana | 15–25 min por el desierto |

## 7. Separación mínima entre estructuras por clase [PROPUESTO]
| Par | Huella ↔ huella mínima |
|---|---|
| Clase E ↔ E (fuera de R1) | 1.000 |
| E ↔ cualquier B/C/D | 400 |
| B ↔ B, aldeas | 300 |
| Complejo mayor (Culto principal) ↔ núcleo | 300 |
| Complejo de cualquier clase ↔ otro complejo | 150 |
| Cualquier construcción ↔ zona protegida (Santuario, Valdoria, Priestella, cueva) | 96 (margen del sistema de colocación) |
El valor global actual de 256 se mantiene como **piso**, no como regla universal.

## 8. Corredores y rutas comerciales [PROPUESTO]
- **Corredor:** 24 de ancho reservado (camino 6–9 + márgenes de 7–8); no se cruza con construcciones. Lo traza WORLD-01; aquí solo se reserva.
- **Ruta comercial:** entre ciudades E/D/C; paradas de clase A (posada, puesto, establo) cada 1.000–1.500 bloques; longitud real 1,1–1,4 × la recta.
- **Conectividad:** toda ciudad clase C o mayor tiene ≥ 2 salidas por tierra (una puede ser agua en R4).

## 9. Reserva de futuras regiones [PROPUESTO]
1. Cada territorio reserva +25 % de margen de ampliación.
2. Ninguna región nueva a menos de 500 de un territorio ya reservado, salvo R1.
3. Dejar sin asignar ≥ 30 % del anillo activo; cuando se pase del 70 % de uso, el planificador sube de etapa (15.000, 25.000…).
4. Parcelas de reserva **sin coordenadas** para Mirula y mazmorras futuras.

## 10. Anti-solapamiento: orden y comprobaciones [PROPUESTO]
Orden de colocación:
1. Clústeres rígidos R1 (Reino central).
2. Anclas grandes (Priestella, Augria).
3. Asentamientos cercanos (R2) con respecto a su dominio.
4. Ciudades distantes (R3), dentro de su banda.
5. Complejos y mazmorras (los ya existentes usan su sistema de colocación propio).
Comprobaciones por candidato: (a) huella y territorio dentro del anillo activo; (b) sin solape de construcciones con ninguna otra región; (c) separación mínima de §7; (d) si el par tiene banda, la distancia cae dentro; (e) Tr de la clase; (f) corredor posible. **Si no cabe, la región queda «sin colocar» y se reporta el motivo**, como ya hace el planificador; nunca se fuerza.

## 11. Forma de datos sugerida (no se carga; no se crea ningún archivo de datos)
```
{"clusters":[{"id":"reino_central","rigid":true,
   "members":[{"group":"mathers_group","offset":[0,0]},{"group":"royal_capital","offset":[287,187]}],
   "reserve":[{"name":"mansion","box":[-451,-975,41,-502],"frame":"mapa_base"}]}],
 "relations":[{"a":"reino_central","b":"priestella","class":"distant","band":[8000,14000]}],
 "separation":{"floor":256,"E_E":1000,"E_other":400,"village_village":300},
 "reserve_margin":0.25}
```
(offset [287,187] = opción B, aprobada; los números de reserva están en el marco del mapa base y deben trasladarse al marco del clúster.)

## 12. Verificaciones que WORLD-01 debería hacer antes de integrar
1. Que su planificador pueda tratar un clúster rígido como una sola huella (1.493 × 1.338 con B, declarada).
2. Que Priestella pueda entrar en las reglas R3/R4.
3. Que el orden de colocación de piezas no borre terreno en zonas de contacto (opción A).
4. Que el estado guardado (`rezero_regions.properties`) pueda almacenar el clúster sin cambiar mundos ya creados: **los mundos existentes no se reubican** (decisión 5 de `COORDINACION/DECISIONES.md`).
