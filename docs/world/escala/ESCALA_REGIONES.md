# Escala de regiones y territorios

Certezas: ver `ESCALA_GLOBAL.md` §0. La posición real de cada región la decide WORLD-01; aquí solo tamaños, límites internos y distancias objetivo.

## 1. Modelo de región [D]
Una región es un **territorio** (lo que reserva en el mundo) con un **núcleo** (estructura o ciudad exportada o diseñada) y un **entorno** (terreno jugable alrededor, sin construcciones mayores). Reglas:
- El entorno mide entre 2 y 6 veces el lado del núcleo, según la importancia narrativa.
- El entorno nunca incluye otra región; los bordes se mezclan en terreno neutro de 200–400 bloques (transición de bioma) cuyo diseño corresponde a WORLD-01.
- Las huellas de núcleos respetan la separación mínima del planificador actual (256 bloques entre huellas) y se reservan con margen de seguridad de 96 (el mismo margen que ya usa el sistema de colocación de exploración).

## 2. Regiones principales
| Región | Núcleo | Entorno propuesto [D] | Territorio total | Certeza |
|---|---|---|---|---|
| Capital Real | 1.206 × 1.151 [M] | parte del **clúster contiguo «Reino central»** (ver §2 bis) | ver clúster | M+APROBADO |
| Dominio de Mathers | 499 × 778 (mansión 253 × 94) [M] | parte del **clúster «Reino central»**; la mansión conserva su espacio propio (APROBADO) | ver clúster | M+APROBADO |
| Aldea Irlam («Arlam») | dentro de `mathers`, sin medir [M] | sin entorno propio: pertenece al Dominio de Mathers | — | M |
| Santuario | 409 × 271 [M], barrera radio ≈ 224 [M] | **dentro del territorio Mathers (APROBADO)**, apartado; Bosque del Santuario Ø 2.000 (PROPUESTO) | incluido en el territorio Mathers (≈ 21 km² con su disco de 2.600) | M+APROBADO+D |
| Llanura de Lifaus | Árbol 181 × 239 [M] y arena 130 de radio (código `LifausService`) [M] | llanura 3.000 × 3.000 | 9 km² | M+D |
| Priestella | Ø 1.632 con muralla [U] | lago y muelles a Ø 3.000; bosque exterior 400 más | 7,1 km² (9,6 con exterior) | U |
| Desierto de Augria | caminos 1.550 × 1.400 [M] (las piezas exportadas cubren solo 1.550 × 1.248) | 6.000 × 6.000 | 36 km² | M+D |
| Torre de las Pléyades | 301 × 211 × 285 [M] | zona de acceso 700 × 700 | 0,49 km² | M+D |
| Valdoria | pueblo 144, bosque radio 400 [M] | — (ya definido) | 0,50 km² | M |
| Templo de Petelgeuse | 144 × 126 × 95 [M]; cueva arena ≈ 66 × 66 [M] | claro exterior 400 × 400 | 0,16 km² | M+D |

## 2 bis. Clúster contiguo «Reino central» (Capital + Mathers + templo de Petelgeuse)
- **APROBADO (1-ene 18:31):** Capital y Mathers son contiguas siguiendo el mapa base; núcleos no pegados; transición natural; la mansión conserva su espacio propio; sin modificar estructuras.
- **PROPUESTO:** se tratan como un bloque rígido. **Desfase B APROBADO (1-ene 23:10)**: huella declarada 1.493 × 1.338 (2,0 km²); con entorno de 400 ≈ 2.293 × 2.138 = **4,9 km²**. Esto **reemplaza** los territorios separados de 3,2 km² (Capital) y 6,25 km² (Dominio de Mathers). El Santuario queda **dentro del territorio Mathers** (aprobado), apartado y escondido (banda propuesta 1.000–1.600 de la mansión). Mediciones y opciones de desfase: `REGLAS_DISTANCIA_WORLD01.md` §3.

## 3. Distancias entre lugares
**Actualizado el 1-ene-2027 18:31:** la contigüidad Capital ↔ Mathers está **APROBADA** por el usuario y la distancia de 6 km queda descartada. Las reglas completas por clase de relación están en `REGLAS_DISTANCIA_WORLD01.md`. Lo que sigue son metas, no coordenadas; salvo la fila marcada APROBADO, todo es PROPUESTO.
En línea recta; son metas, no rutas. El jugador camina por caminos que escribe WORLD-01 (en general 1,1–1,4 veces la recta; no modificar esa cifra aquí).

| Tramo | Distancia objetivo | Caminando | Corriendo | A caballo |
|---|---|---|---|---|
| **APROBADO (contiguas):** mansión ↔ bloque más cercano de la Capital (mapa base) | ≈ 247 (A), ≈ 280 (B) | 57–65 s | 44–50 s | 27–31 s |
| Centro de la mansión ↔ centro de la Capital (mapa base) | ≈ 705 | 2,7 min | 2,1 min | 1,3 min |
| Mansión ↔ Aldea Irlam | real, dentro de `mathers` (< ≈ 900), sin medir | — | — | — |
| Mansión ↔ Santuario (APROBADO dentro del territorio Mathers, apartado; banda PROPUESTA) | 1.000–1.600 | 3,9–6,2 min | 3,0–4,8 min | 1,9–3,0 min |
| Santuario ↔ Árbol de Flugel (Llanura de Lifaus) (PROPUESTO) | 2.500 | 9,7 min | 7,4 min | 4,6 min |
| Mansión ↔ Cueva de Petelgeuse | 1.500 | 5,8 min | 4,5 min | 2,8 min |
| Capital Real ↔ Priestella (banda R3) | 8.000–14.000 | 31–54 min | 24–42 min | 15–26 min |
| Capital Real ↔ Ciudad de Augria (banda R3) | 7.000–12.000 | 27–47 min | 21–36 min | 13–22 min |
| Ciudad de Augria ↔ Torre de las Pléyades (banda) | 2.500–4.500 | 10–17 min | 7,4–13 min | 4,6–8,3 min |
| Augria ↔ Puerto Arenasangre (banda) | 3.000–5.000 | 12–19 min | 8,9–15 min | 5,6–9,3 min |
| Capital Real ↔ Ciudad Élfica del Lago (banda R3) | 5.000–10.000 | 19–39 min | 15–30 min | 9,3–19 min |

**Criterio:** los trayectos obligatorios de la campaña deben poder hacerse en **5–20 min caminando**; los de mayor distancia (Priestella, Augria) se asumen con viaje rápido, caballo o transporte propio (pendiente de decisión). Una ruta principal de más de 45 min caminando sin puntos de interés se considera aburrida y exige o viaje rápido o puntos intermedios (ver `ESCALA_JUGABILIDAD.md`).

Conexión con el mapa base ya existente (resultado de la revisión, leyendo bloques): en el mapa original los lugares **colindan**. Capital ↔ Mathers son ≈ 580 bloques entre centros; las cajas de las estructuras se solapan en 388 × 623, pero **los bloques no vacíos solo se tocan en 35 celdas de 16 × 16** (x −400..−81, z −448..−193; ≈ 9.000 bloques² de borde). Es un contacto de bordes, no una superposición de construcciones. Santuario colinda con Mathers al sur (z −976/−975) y el templo de Petelgeuse con Mathers al oeste (x −496).
**Resuelto:** el usuario aprobó la contigüidad (ver arriba). Las distancias de las demás filas valen solo para mundos nuevos y no tocan el mundo base.

## 4. Límites con el planificador actual (solo lectura)
El planificador existente coloca regiones en un anillo de 1.500 a 10.000 bloques del origen con separación mínima de 256 y búsqueda ampliable hasta 120.000 (documentado en `docs/priestella/diseno.md`). Compatibilidad:
- **Corrección de la revisión:** el anillo de 10.000 no impide Capital ↔ Priestella a 11 km (dos regiones dentro del anillo pueden estar a hasta 20.000 una de otra, y el planificador amplía solo a 15.000, 25.000 y 40.000). El problema real es otro: **el planificador coloca cada grupo por separado y no tiene ninguna regla de distancia relativa entre grupos** (solo separación mínima 256), así que las distancias objetivo de §3 no se pueden garantizar con el planificador actual. Además Priestella no figura en `regions.json`. Detalle en `CONTINUACION_ESCALA.md` §D. **Decisión de coordinación con WORLD-01.**
- Los territorios de §2 superan con creces la huella de las estructuras (p. ej. Augria 36 km² frente a 2,17 km²): el planificador debe reservar el territorio, no solo la huella. **Pendiente de WORLD-01.**

## 5. Santuario y su bosque
**APROBADO (1-ene 23:10):** el Santuario permanece dentro del territorio Mathers, apartado, escondido entre bosques y con accesos discretos; no pegado a la mansión ni a Irlam. Las cifras siguientes son **PROPUESTAS**.
- Núcleo: aldea + tumba 409 × 271 dentro de la barrera (radio ≈ 224).
- **Bosque del Santuario** (el que rodea y oculta la barrera): anillo entre radio 224 y 1.000; 2,9 km² de bosque con senderos. Tiempo de cruce de lado a lado 7,8 min caminando.
- **Bosque nevado** (estructura `sanctuary_snow_forest` 860 × 873 [M], 0,75 km², hoy en «nether_roof»): es un lugar distinto del bosque del Santuario. **Su dimensión sigue sin decidir** (pendiente previo de `CLAUDE.md`); no se asigna aquí.

## 6. Mazmorras, cuevas, ruinas y complejos [D]
Escala por clase, alineada con el pedido de expansión del Culto:
| Clase | Lado | Superficie | Salas | Tiempo de recorrido completo | Ejemplos existentes |
|---|---|---|---|---|---|
| Avanzada | 25–45 | 0,0006–0,002 km² | 6–9 | 8–15 min | `culto_atalaya_ceniza` 36×28, `culto_peaje_camino` 45×33 |
| Secundaria | 50–90 | 0,003–0,008 km² | 10–14 | 20–40 min | `culto_convento_silencio` 64×57, `culto_cantera_hundida` 75×79 |
| Principal | 100–180 | 0,012–0,032 km² | 14–25 | 45–90 min | `culto_fortaleza_velos` 122×95, `culto_catacumbas_ojo` 145×128 |
| Cueva/arena de jefe | 60–130 | — | 1 sala grande + 4–6 anexas | 10–20 min | Petelgeuse arena ≈ 66×66 [M] |

Tiempos [E]: estimados con 25–35 s por sala entre exploración y pistas; no medidos en el juego.

## 7. Criterios para regiones futuras [D]
1. Clase y entorno (×2 a ×6 del núcleo) definidos antes de pedir territorio.
2. Bordes: 200–400 de transición propia; nada de cortes rectos contra otra región.
3. Un mínimo de 2 accesos por tierra (no depender de un solo paso).
4. Cada región debe tener al menos 3 *puntos de interés* a 300–1.000 bloques del núcleo (ruinas, cuevas, campamentos, miradores).
5. Las regiones de campaña no se solapan con zonas protegidas (Santuario, Valdoria, Priestella, cueva); el sistema de exclusión del Culto y el de colocación ya lo comprueban.
