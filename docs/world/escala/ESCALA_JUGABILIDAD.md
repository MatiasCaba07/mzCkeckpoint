# Escala jugable

Certezas: ver `ESCALA_GLOBAL.md` §0. Tiempos con 4,3 bloques/s caminando y 5,6 corriendo; todos son estimaciones sobre el papel (ningún recorrido se midió en el juego).

## 1. Qué es «espacio jugable»
La parte del territorio que el jugador puede recorrer y en la que pasa algo: calles con destino, interiores, caminos, senderos, cuevas. No es la huella completa; el resto es paisaje.

## 2. Tiempos de cruce por lugar
| Lugar | Recorrido | Distancia | Caminando | Corriendo |
|---|---|---|---|---|
| Capital Real | lado a lado | 1.206 | 4,7 min | 3,6 min |
| Capital Real | diagonal | 1.667 | 6,5 min | 5,0 min |
| Priestella | puerta a puerta | 1.600 | 6,2 min | 4,8 min |
| Priestella | puerta a centro | 800 | 3,1 min | 2,4 min |
| Mansión Roswaal | de punta a punta | 253 | 59 s | 45 s |
| Santuario | largo | 409 | 1,6 min | 1,2 min |
| Valdoria | plaza a borde | 72 | 17 s | 13 s |
| Bosque del Santuario | de lado a lado | 2.000 | 7,8 min | 6,0 min |
| Llanura de Lifaus | de lado a lado | 3.000 | 11,6 min | 8,9 min |
| Desierto de Augria | de lado a lado | 6.000 | 23,3 min | 17,9 min |
| Torre de las Pléyades | zona de acceso | 700 | 2,7 min | 2,1 min |

## 3. Espacio de exploración y recorridos [D]
| Lugar | Exploración prevista | Recorridos disponibles |
|---|---|---|
| Capital Real | 4 distritos, palacio por plantas, subsuelo, 320–410 interiores | ≥ 3 rutas entre cada par de distritos; 3–4 puertas |
| Priestella | 4 distritos con identidad, canales navegables, interiores (ver su diseño) | calles, canales en barca, puentes, esclusas |
| Clúster Reino central (Mathers, mansión y Capital contiguas) | mansión (interiores completos), jardines, bosque, cueva, Irlam | camino principal + 2 senderos + atajo secreto |
| Irlam («Arlam», dentro de `mathers`) | a medir; referencia 40–55 edificios | calle principal + 2 callejones |
| Santuario | aldea, tumba, entorno | en 2 capas: exterior y tumba |
| Bosque del Santuario | senderos, claros, ruinas | laberinto de senderos con 3 accesos |
| Llanura de Lifaus | llanura abierta, árbol, arena | campo abierto; 2–3 hitos |
| Augria | caminos, ciudad, oasis, tumbas | rutas de caravana + atajos por dunas |
| Torre de las Pléyades | torre de 285 de alto por niveles; salas remotas (pradera y túnel, reservadas) | escalera central + acceso secundario |

## 4. Densidad de puntos de interés [D]
- Ciudad: 1 punto de interés (interior visitable, NPC, pista, comercio, evento) cada 120–180 bloques.
- Campo poblado (Mathers, Irlam): 1 cada 250–400.
- Naturaleza abierta (Lifaus, desierto): 1 cada 500–800, siempre visible desde el anterior.
- Una ruta principal no debe pasar de **2 minutos sin nada que ver o hacer** en ciudad, de **5 minutos** en campo, de **8** en desierto/llanura.
- Las mazmorras nuevas del Culto (11 sitios en total con los 5 previos) cubren puntos de interés mayores; se reparten por región, no por distancia al origen.

## 5. Ritmo de viaje [D]
| Tipo de viaje | Duración objetivo | Mecanismo |
|---|---|---|
| Tramo de campaña obligatorio | 5–20 min caminando | camino directo |
| Viaje largo (Priestella, Augria) | 20–45 min | viaje rápido desde puntos ya visitados, caballo o transporte propio [pendiente de decisión] |
| Viaje rápido | 5–15 s de carga | solo a lugares descubiertos; nunca dentro de mazmorras ni eventos |

El viaje rápido y el transporte **no existen en el código**; son decisiones pendientes (ver `CONTINUACION_ESCALA.md`).

## 6. Escala de combate y eventos
- Arena de jefe del Árbol: radio 130 [M]; Petelgeuse: ≈ 66 × 66 [M]. Regla: arena de jefe = 60–130 de lado o radio.
- Evento de persecución: 200–500 bloques de recorrido lineal (con Petelgeuse ya hay una en el Árbol de Flugel).
- Evento urbano con multitud: plaza ≥ 90 × 90.

## 7. Guía para futuras ubicaciones
Responder en este orden antes de construir: clase (A–E), tiempo objetivo de cruce, cuántas rutas, cuántos puntos de interés (densidad), dónde empieza y dónde termina el espacio jugable, y qué se deja a propósito vacío.
