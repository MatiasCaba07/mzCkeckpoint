# Escala global de ZeroCheckpoint

**Estado:** diseño en papel, 1-ene-2027. Nada de esto está implementado, compilado ni probado. No toca `worldgen/`, coordenadas, caminos ni los archivos de GEO-01/WORLD-01. Trabajo paralelo a WORLD-01 (otra cuenta).

## 0. Cómo leer las certezas
Todas las cifras de estos documentos llevan una etiqueta:

| Etiqueta | Significa |
|---|---|
| **[M]** | Medido en un archivo del repo (estructura exportada, constante del código). Se cita el origen. |
| **[U]** | Decisión registrada del usuario (`COORDINACION/DECISIONES.md`, `docs/priestella/ESTADO_Y_DECISIONES.md`). |
| **[C]** | Canon cualitativo de Re:Zero, escrito de memoria y **sin verificar en el repo**. GEO-01 debe confirmarlo o descartarlo. |
| **[E]** | Estimación derivada de [M]/[U] con una cuenta explícita. |
| **[D]** | Decisión de diseño propuesta por este trabajo. Requiere aprobación. |

**Re:Zero no da medidas oficiales en bloques ni en kilómetros.** Ninguna cifra de estos documentos es canon dimensional. El canon solo aporta relaciones (qué es más grande que qué, qué queda cerca de qué) y eso está marcado [C] cuando se usa.

## 1. Unidades de escala [D]
- **1 bloque = 1 metro.** El jugador mide 1,8 bloques; una puerta, 2×3; un piso de edificio, 4 bloques de piso a piso (3 de aire + 1 de losa).
- **Velocidades de referencia** (Minecraft vanilla, para tiempos de recorrido):
  - caminar 4,3 bloques/s (≈ 15,5 km/h)
  - correr 5,6 bloques/s (≈ 20 km/h)
  - caballo medio ≈ 9 bloques/s (≈ 32 km/h) — estimación; la velocidad real varía por caballo.
  - vehículo o carruaje propio del mod: **no existe**; 12 bloques/s es un objetivo de diseño [D], pendiente de decisión.
- Tiempo = distancia ÷ velocidad. La matriz y las tablas usan caminar y correr salvo que se diga otra cosa.

## 2. Principio: tres escalas por lugar
Cada lugar se define con:
1. **Geográfica**: superficie de territorio que ocupa y que nadie más puede ocupar.
2. **Arquitectónica**: tamaño de edificios, calles, plazas y murallas (ver `ESCALA_ARQUITECTURA.md`).
3. **Jugable**: espacio realmente recorrible, recorridos posibles y tiempos (ver `ESCALA_JUGABILIDAD.md`).

Regla: una ciudad importante nunca baja de su clase (sección 3). Si no hay presupuesto para construirla entera, se construye por fases (núcleo primero) y el resto del territorio queda reservado y vacío, no se achica la ciudad.

## 3. Clases de lugar [D]
| Clase | Lado típico | Superficie | Edificios | Recorrer de lado a lado (caminando) | Ejemplos |
|---|---|---|---|---|---|
| A. Caserío | 60–120 | 0,004–0,015 km² | 5–15 | 15–30 s | campamentos, ermitas, puestos |
| B. Aldea | 150–300 | 0,02–0,09 km² | 20–60 | 35–70 s | Irlam, aldea del Santuario, Valdoria (144) |
| C. Pueblo | 350–600 | 0,12–0,36 km² | 100–300 | 1,4–2,3 min | Puerto Arenasangre, Ciudad Élfica del Lago |
| D. Ciudad | 800–1.500 | 0,64–2,25 km² | 500–3.500 | 3–6 min | Augria (ampliada), Mirula (si se confirma) |
| E. Gran ciudad | 1.200–2.000 | 1,4–4 km² | 3.500–9.000 | 4,5–8 min | Capital Real, Priestella |

Mazmorras y complejos (Culto, cuevas, torres): ver `ESCALA_REGIONES.md` §6; siguen la escala del pedido del Culto (avanzadas 25–40, secundarias 50–90, principales 100–180+).

## 4. Tabla de escala maestra
La matriz completa con 11 columnas está en `MATRIZ_UBICACIONES.md`. Resumen:

| Lugar | Huella (bloques) | Superficie | Clase | Certeza |
|---|---|---|---|---|
| Capital Real | 1.206 × 1.151 (0,98 km² ocupados) | 1,39 km² (caja) | E | [M] estructura `royal_capital` |
| Priestella | Ø 1.600 (muralla 1.632) + lago Ø 3.000 | 2,0 km² ciudad + 7,1 km² con lago | E | [U] |
| Territorio de Mathers (núcleo exportado) | 499 × 778 | 0,39 km² | — | [M] |
| Clúster «Reino central» (Capital + Mathers + templo; contiguas: APROBADO) | huella declarada 1.493 × 1.338 (desfase B aprobado); con entorno ≈ 2.293 × 2.138 | 2,0 km² (4,9 con entorno) | región | M + APROBADO + [D] |
| Mansión Roswaal | 253 × 94 × 94 de alto | 0,024 km² | — | [M] `MANSION_MATHERS.md` |
| Aldea Irlam («Arlam», ya dentro de `mathers`, sin medir) | referencia 260 × 260 | 0,068 km² | B | [M] existencia, tamaño pendiente |
| Santuario (aldea + tumba) | 409 × 271 | 0,11 km² | B | [M] |
| Bosque del Santuario | Ø 2.000 | 3,1 km² | región | [D] |
| Llanura de Lifaus | 3.000 × 3.000 | 9 km² | región | [D] |
| Árbol de Flugel | 181 × 239 (estructura), caja 132 × 121, alto ≈ 140 | 0,04 km² | — | [M] |
| Augria (caminos exportados) | 1.550 × 1.400 | 2,17 km² | región | [M] |
| Torre de las Pléyades («Atalaya de Pléyades y escudo de hielo», incluye cuevas, rampa, escudo de hielo y terreno) | 301 × 211 × 285 de alto | 0,064 km² | — | [M] |
| Mirula | sin datos en el repo | — | — | pendiente GEO-01 |

## 5. Presupuesto técnico de escala (orden de magnitud) [E]
- 1 chunk = 256 bloques² de huella. Capital Real ≈ 5.400 chunks; Augria (caminos) ≈ 8.500; Priestella ciudad ≈ 8.500 y con lago ≈ 31.500 (cifra de `docs/priestella/diseno.md`).
- Regla de diseño: ninguna ubicación debería exigir que el jugador cargue más de lo que permite su distancia de visión normal (12 chunks ≈ 190 bloques de radio según el informe de Priestella). Las ciudades grandes se sienten por sectores, no por panorama.
- Cualquier cifra de rendimiento (FPS, tamaño de guardado) **no está medida**. No afirmar viabilidad sin prueba.

## 6. Distancias entre lugares (ver `REGLAS_DISTANCIA_WORLD01.md` y `ESCALA_REGIONES.md` §3)
**APROBADO (1-ene):** Capital ↔ Mathers contiguas; no hay distancia universal: cuatro clases de relación (contigua, cercana, distante, separada por accidente).
Rango de trabajo: todo dentro del anillo que ya usa el planificador de regiones (1.500 a 10.000 bloques del origen; separación mínima entre huellas 256; lectura de `docs/priestella/diseno.md`, sin modificar). Las distancias entre lugares son **metas de diseño en línea recta**; las rutas reales y su longitud las decide WORLD-01.

## 7. Qué NO decide este trabajo
- Coordenadas absolutas, terreno, biomas, caminos, ríos, costa, posición relativa real: **WORLD-01 / GEO-01**.
- Qué estructura exportada se usa o se reemplaza: no se altera ninguna.
- Aprobación de cifras [D]: ver `CONTINUACION_ESCALA.md`.
