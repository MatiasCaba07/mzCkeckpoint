# Continuación y coordinación con WORLD-01

## DECISIONES APROBADAS (usuario, 1-ene-2027 18:31) — separadas de las propuestas
1. **Capital Real y territorio de Mathers: regiones geográficamente contiguas**, según la distribución del mapa base. Se descarta la distancia obligatoria de 6 km.
2. Contiguas no significa núcleos pegados: hay transición natural (campos, caminos, bosques, pequeños asentamientos, terreno natural) entre las construcciones principales.
3. La mansión Roswaal conserva su espacio territorial propio.
4. No se modifican estructuras existentes para lograrlo.
5. Se prepara una propuesta de reglas de distancia entre grupos, **sin distancia universal**, que distinga regiones contiguas, asentamientos cercanos, ciudades distantes y territorios separados por accidentes geográficos (`REGLAS_DISTANCIA_WORLD01.md`).
6. No se modifica el generador, coordenadas ni estructuras. No hay commit ni push hasta que el usuario lo autorice.

### APROBADO el 1-ene-2027 23:10
7. **Desfase del clúster: opción B (+32 bloques)** en los dos ejes (verificado: 0 celdas de 16 × 16 compartidas ni vecinas).
8. **El Santuario permanece dentro del territorio Mathers** (mapa base), **apartado**: escondido entre bosques, accesos discretos; no pegado a la mansión ni a Irlam.
9. Siguen vigentes la contigüidad, la ausencia de 6 km artificiales, la identidad de los núcleos, el espacio y jardines de la mansión, estructuras intactas, decisiones geográficas ya aprobadas y las reservas de expansión.
10. Se autoriza **diseñar y planificar** la integración en el planificador; **no** publicar ni sincronizar (sin commit ni push).

**Sigue siendo PROPUESTA (requiere revisión):** las cifras que concretan esas decisiones (banda del Santuario 1.000–1.600 de la mansión, disco de 2.600, cinturón de bosque, caminos a ≥ 600, exclusión de la mansión, bandas de ciudades distantes, anchos de corredores, separaciones por clase) y todas las dimensiones marcadas [D] en los demás documentos.
**Nota de alcance:** «integrar en el planificador» se entregó como especificación (`INTEGRACION_PLANIFICADOR_WORLD01.md`); no se escribió código en `worldgen/` porque el usuario pidió antes no modificar el generador y `RegionPlanner` es de la cuenta de WORLD-01. Si el usuario quiere el código, debe pedirlo expresamente.

## Cambios de esta actualización (18:31)
- (23:10) Nuevo `INTEGRACION_PLANIFICADOR_WORLD01.md`: especificación del grupo compuesto `reino_central` con desfase B (huella 1.493 × 1.338) y del Santuario como hijo del territorio Mathers; lista de cambios para WORLD-01, riesgos y pruebas descritas. Actualizados `REGLAS_DISTANCIA_WORLD01.md`, `MATRIZ_UBICACIONES.md`, `ESCALA_REGIONES.md`, `ESCALA_GLOBAL.md` e `INFORME_WORLD01.md`. Superficie reservada ≈ 80 km².
- Nuevo `REGLAS_DISTANCIA_WORLD01.md` (reglas por clase de relación, clúster Capital–Mathers, bandas de ciudades distantes, separaciones, corredores, rutas comerciales, reservas, orden anti-solapamiento, forma de datos sugerida).
- Reemplazado el «Dominio de Mathers 2.500²» y los 6 km por el clúster contiguo «Reino central» (envolvente 1.471 × 1.310; con entorno de 400 ≈ 4,8 km²). Superficie total reservada ≈ 80 km² tras incluir el Santuario en el territorio Mathers (antes 69 y luego 64).
- Distancias entre ciudades distantes pasan de valores puntuales a **bandas**.
- Medición nueva (solo lectura): el bloque no vacío de la Capital más cercano a la mansión está a ≈ 247 bloques (celda «densa» a ≈ 323, heurística); centro de la mansión a centro de la Capital ≈ 705. La posición de la mansión sale de `MANSION_MATHERS.md` con la interpretación «GX/GZ = esquina del grupo» (sin re-medir).
- `INFORME_WORLD01.md` actualizado.

Estado: 1-ene-2027. Trabajo de diseño en papel; no se compiló, no se corrió Gradle ni pruebas ni CI, no se abrió Minecraft, no se generó ZIP ni JAR, y no hay commit ni push de estos archivos. No se modificó ningún archivo fuera de `docs/world/escala/`. No se tocaron `worldgen/`, coordenadas, caminos ni archivos de GEO-01/WORLD-01 (en el repo solo existen como filas de `COORDINACION/TAREAS.md`; no hay documentos de GEO-01 ni de WORLD-01 publicados todavía).

## 1. Decisiones propuestas [D]
1. 1 bloque = 1 metro; velocidades de referencia 4,3 / 5,6 / 9 bloques/s.
2. Cinco clases de lugar (A–E) con huella, edificios y tiempo de cruce.
3. Regiones = núcleo + entorno (×2 a ×6); bordes de transición de 200–400.
4. Distancias objetivo entre lugares (tabla de `ESCALA_REGIONES.md` §3).
5. Clúster contiguo «Reino central» (APROBADO; cifras propuestas en `REGLAS_DISTANCIA_WORLD01.md`); Bosque del Santuario Ø 2.000; Llanura de Lifaus 3.000 × 3.000; Desierto de Augria 6.000 × 6.000; zona de acceso a la Torre 700 × 700.
6. Anillos de asentamiento alrededor de Augria, Puerto Arenasangre y Ciudad Élfica para que tengan escala de ciudad sin tocar sus estructuras.
7. Reparto de distritos de la Capital (25/24/25/12/14 %).
8. Módulos arquitectónicos (piso de 4, puerta 2×3, calles 3–16, plazas por clase).
9. Densidades de puntos de interés y ritmo de viaje.

## 2. Dimensiones estimadas
Ver `MATRIZ_UBICACIONES.md`. Total reservado ≈ 69 km².

## 3. Decisiones que requieren aprobación del usuario
- Aprobar o ajustar cada cifra [D] de §1 (las de Mathers, Irlam, Lifaus, Augria y Santuario son las más sensibles).
- Si Augria, Puerto Arenasangre y Ciudad Élfica reciben anillos de asentamiento (trabajo nuevo, reserva de territorio).
- Viaje rápido y transporte propio (no existen en el código).
- Dimensión del bosque nevado y de las salas remotas de la Torre (pendientes anteriores).
- Qué significa «Mirula» y dónde va (ver §5).

## 4. Dependencias de la geografía global (WORLD-01 / GEO-01)
| Necesito de la otra cuenta | Para qué |
|---|---|
| Registro GEO-01 con canon y nivel de certeza | confirmar Irlam, Mirula, distancias relativas, distritos de la Capital, altura del Palacio |
| Posición relativa de regiones y costa | cerrar la tabla de distancias con rutas reales |
| Reglas del planificador: radio máximo y separación | comprobar que caben 69 km² reservados |
| Altura y forma del terreno de cada región | comprobar que el territorio de escala tiene pendientes jugables |
| Red de caminos y longitud real | ajustar tiempos de recorrido |

## 5. Posibles conflictos
- **Distancias relativas:** el planificador no tiene reglas entre grupos (ver §D). La nota anterior sobre el anillo de 10.000 quedó corregida por la revisión.
- **Territorio vs huella:** el planificador actual reserva huellas de estructura (p. ej. 1,39 km² de la Capital) y no el entorno (3,2 km²). Los entornos de este trabajo necesitan reserva.
- **Capital ↔ Mathers en el mapa base:** las cajas se solapan pero las construcciones solo se tocan en un borde (ver §B).
- **Bosque nevado:** en `nether_roof`; cualquier decisión de escala depende de su dimensión final.
- **Priestella:** documentada como condicionada al prototipo; si su radio cambia, cambian sus tiempos y su superficie de lago.
- **Mirula:** el repo no contiene ningún dato; si GEO-01 lo confirma con otro tamaño, se reemplaza la plantilla.

## 6. Qué debe recibir la otra cuenta
1. `MATRIZ_UBICACIONES.md` (tamaños y superficies por lugar).
2. Tabla de distancias objetivo (`ESCALA_REGIONES.md` §3) como metas, no coordenadas.
3. Lista de reservas de territorio por región (`ESCALA_REGIONES.md` §2).
4. Las preguntas de §4 para GEO-01.
Nada de esto exige reescribir su implementación: son entradas de diseño que su planificador puede ignorar, aceptar o ajustar.

## 7. Trabajo siguiente (cuando haya autorización)
1. Vista cenital de la Capital Real, Mathers y Augria (solo lectura de NBT, sin tocar nada) para confirmar distritos, si Mathers incluye Irlam y el ancho real de sus calles.
2. Tabla de reservas de territorio en formato JSON **propuesto** (no cargado por el mod).
3. Plantilla de ciudad clase D para Mirula o ciudades futuras.
4. Revisar con GEO-01 los campos [C] y subirlos a [M]/[U].

## 8. Git
Archivos nuevos sin commit: `docs/world/escala/*.md` (7). Para publicarlos hace falta autorización explícita.

---
# REVISIÓN DE CONSISTENCIA (1-ene-2027, a pedido del usuario)
Solo lectura: no se modificaron estructuras, coordenadas ni generación. Lo único escrito son estos documentos. Sin compilar, sin pruebas, sin commit ni push.
Método: (1) manifiesto `ESTRUCTURAS_MANIFEST.json` y bloques de las piezas `.nbt` leídos con `nbtlib` fuera del repo (script en el scratchpad de la sesión, no entregado); (2) constantes del código (`ValdoriaModel`, `RegionPlanner`); (3) documentos del repo.

## A. Dimensiones medidas: comprobación
| Lugar | Dimensión citada | Resultado |
|---|---|---|
| 12 de 13 estructuras exportadas | tamaño del manifiesto | **Coinciden** con el cuadro delimitador de sus piezas (x, y, z) |
| `augria_roads` | 1.550 × 1.400 | **Difiere:** las piezas cubren 1.550 × 1.248 (faltan piezas vacías). Se usa 1.550 × 1.400 como caja declarada |
| Capital Real | 1.206 × 1.151 | Caja correcta; **ocupa 0,98 km² (71 %)**, no 1,39. Edificios recalculados: 2.100–2.700 |
| Mathers | 499 × 778 | Caja correcta; ocupa 0,33 km² (86 %) |
| Mansión Roswaal 253 × 94 × 94 | de `MANSION_MATHERS.md` | **No re-medida** en esta revisión; se toma del documento |
| Árbol de Flugel | caja 131 × 121 | **Corregido a 132 × 121** (X 80..211 inclusive); alto Y69..207 |
| Santuario | 409 × 271 | Caja correcta; incluye aldea, mausoleo, caminos y bosque. La aldea sola ≈ 169 × 168 (de `AUDITORIA_MAPA_REZERO.md`, no re-medida) |
| Valdoria | pueblo 144, bosque 400 | Coincide con `ValdoriaModel` (VILLAGE=72, RADIUS=400) |
| Cueva de Petelgeuse | arena ≈ 66 × 66 × 28 | De `CUEVA_PETELGEUSE.md` (valores con «~»), no re-medida |
| Torre de las Pléyades | 301 × 211 × 285 | Es la caja de `augria_tower_ice` («Atalaya de Pléyades y escudo de hielo», con cuevas, rampa, escudo de hielo y terreno); **la torre sola es menor y no se midió** |
| `augria_capital` | 187 × 206 | La caja incluye terreno («Ciudad y terreno»); la ciudad es aún menor |
| Irlam | — | **Ya existe** dentro de `mathers` («aldea de Arlam»); tamaño real sin medir. Se retiró la propuesta de 260 × 260 y el objetivo de 1.200 de la mansión |
| Mirula | — | Sin datos |
El repo no contiene documentos de GEO-01 ni de WORLD-01: no se pudo contrastar nada con ellos.

## B. Capital ↔ Mathers
- Cajas: Capital x −385..821, z −820..331; Mathers x −496..3, z −975..−197. Se solapan en 388 × 623.
- **Bloques no vacíos:** solo 35 celdas de 16 × 16 compartidas (x −400..−81, z −448..−193). Son ≈ 9.000 bloques² de contacto de borde (sin comprobar qué bloques son: probablemente terreno y caminos). El manifiesto dice «Colinda con Mathers». **No hay superposición de construcciones.**
- En el mapa base los lugares colindan: Santuario–Mathers (z −976/−975), templo de Petelgeuse–Mathers (x −496), Capital–Mathers. En `regions.json`, Capital y Mathers son **grupos separados** (el grupo `mathers_group` contiene templo + Mathers, 643 × 778) y el Santuario otro.
- **RESUELTO (aprobado 1-ene 18:31):** contiguas, fiel al mapa base; se descartan los 6 km. Las cifras del clúster están en `REGLAS_DISTANCIA_WORLD01.md` §3 (pendientes de revisión).

## C. Qué depende de WORLD-01
| Propuesta | Depende de WORLD-01 |
|---|---|
| Distancias objetivo entre lugares | Sí: reglas de distancia relativa entre grupos (hoy no existen) |
| Territorios/entornos (Dominio 6,25 km², Lifaus 9, Bosque del Santuario 3,1, Augria 36, acceso de Torre 0,49) | Sí: reservar territorio, no solo huella |
| Anillos de asentamiento (Augria, Puerto, Élfica) | Parcial: reservan territorio; el contenido es de este trabajo |
| Priestella y su lago Ø 3.000 | Sí: no está en `regions.json`; su colocación va por otro camino (sin leer en esta revisión) |
| Clases A–E, módulos arquitectónicos, densidad de puntos de interés, tiempos | No |
| Distritos de la Capital | No: solo lectura de la estructura |
| Bosque nevado y salas remotas de la Torre | Sí: dimensión sin decidir |

## D. Anillo de 10.000 y Capital–Priestella (corrección)
Lo que dice el código (`RegionPlanner`, lectura): la huella de cada región debe quedar **entre 1.500 y 10.000 bloques del origen (0,0)**, con separación mínima de 256 entre huellas; si no hay sitio, amplía por etapas a 15.000, 25.000 y 40.000, y el reintento manual llega a 120.000. Por tanto:
1. Dos regiones dentro del anillo pueden estar a hasta **20.000 bloques entre sí**: Capital ↔ Priestella (11.000) **es posible**. Mi nota anterior («no cabe») era incorrecta y está corregida.
2. El problema real: **no hay regla de distancia entre grupos**. Cada uno se coloca por separado y al azar dentro de su anillo (semilla + terreno). La distancia entre Capital y Priestella sería impredecible (desde 256 hasta ≈ 20.000).
3. Priestella no figura en `regions.json`.
4. **Propuesta para WORLD-01 (no implementada):** o (a) *anclas*: cada grupo declara un ancla y una banda de distancia [mín, máx] respecto de otro grupo ya colocado (p. ej. Capital ↔ Mathers); o (b) mantener el azar y aceptar que las distancias de `ESCALA_REGIONES.md` §3 son ilustrativas. Requiere decisión del usuario y de la otra cuenta; el CLAUDE.md ya lista como pendiente el «layout relativo a Mathers».

## E. ¿Permiten futuras ampliaciones?
- Superficie reservada total ≈ 69 km². El anillo inicial 1.500–10.000 tiene ≈ 307 km² (22 % de uso); con las etapas de 15.000 y 25.000 hay ≈ 700 y ≈ 1.950 km². Margen amplio.
- El mod no define borde de mundo (no hay `WorldBorder` en el código); solo aplican los límites de Minecraft.
- **Recomendación [D]:** reservar un **25 % de margen de ampliación** en cada territorio (p. ej. Capital 1.800 × 1.750 ya lo incluye respecto de 1.206 × 1.151) y no colocar regiones nuevas a menos de 500 bloques de los territorios ya reservados; dejar Mirula y «otras mazmorras» como reservas sin coordenadas.
- Límite real: la separación mínima de 256 entre huellas es menor que el entorno propuesto; si se usa el planificador tal cual, **los entornos se podrían solapar**. Depende de §C.

## F. Separación clara: existente / propuesto / pendiente de aprobación
**Existentes (medidos o decididos):**
Capital Real 1.206 × 1.151 × 231 (0,98 km² ocupados) · Mathers 499 × 778 × 119 (0,33 km² ocupados) con mansión 253 × 94 × 94, aldea de Arlam y cabañas de Amrod · Santuario 409 × 271 × 62 (aldea ≈ 169 × 168) · bosque nevado 860 × 873 × 48 · templo de Petelgeuse 144 × 126 × 95 · Árbol 181 × 142 × 239 (caja 132 × 121 × 139) · torre de Pléyades (caja) 301 × 211 × 285 · `augria_capital` 187 × 206 × 45 · Puerto 236 × 246 × 76 · Ciudad Élfica 276 × 326 × 117 · caminos de Augria 1.550 × 1.400 (piezas 1.248) · salas remotas 207 × 203 × 51 y 239 × 45 × 32 · Valdoria 144 y bosque 400 · Priestella Ø 1.600 (decisión del usuario, condicionada al prototipo) · 6 complejos del Culto (sin compilar/probar).
**Propuestas (este trabajo, ninguna aprobada todavía como cifra):** 1 bloque = 1 m; clases A–E; clúster «Reino central» (contigüidad aprobada, cifras propuestas); Bosque del Santuario Ø 2.000; Lifaus 3.000²; Augria 6.000²; zona de acceso de la Torre 700²; reparto de distritos de la Capital; anillos de asentamiento; módulos arquitectónicos; densidades y tiempos; distancias objetivo.
**Pendientes de aprobación o de dato:** todo lo anterior de «propuestas»; cifras del clúster y elección de desfase A/B/C; si el Santuario es contiguo o cercano; reglas de distancia relativa en el planificador (§D, ahora desarrolladas en `REGLAS_DISTANCIA_WORLD01.md`); viaje rápido y transporte; dimensión del bosque nevado y de las salas de Pléyades; significado y lugar de Mirula; medir la aldea de Arlam y el ancho real de las calles de la Capital; resolver el nombre «Arlam» (manifiesto: dentro de `mathers`; auditoría: «deducido» para la aldea del Santuario).

## G. Informe para WORLD-01
Ver `INFORME_WORLD01.md` (una página).
