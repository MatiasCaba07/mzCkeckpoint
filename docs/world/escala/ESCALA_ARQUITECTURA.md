# Escala arquitectónica

Certezas: ver `ESCALA_GLOBAL.md` §0. Todo es [D] salvo lo marcado. Sirve de regla para estructuras nuevas; **no cambia ninguna estructura exportada**. Las cifras de Priestella son [U]/[M] de su documento.

## 1. Módulos básicos
| Elemento | Medida en bloques |
|---|---|
| Altura de piso a piso | 4 (3 de aire + 1 de losa); sala grande 5–6; salón/templo 8–14 |
| Puerta | 2 × 3 (entrada noble 3 × 4; portón 4–6 × 5–7) |
| Ventana | 1–2 ancho × 2 alto |
| Escalera | 1–2 de ancho (3 en edificios públicos); pendiente 1:1 |
| Pasillo interior | mínimo 2 (3 en edificios de uso público) |
| Muro exterior | 1–2 (casas), 2–3 (mansiones), 4–8 (muralla) |
| Jugador | 0,6 ancho × 1,8 alto; techo mínimo utilizable 3 |

## 2. Viviendas y edificios [E]
| Tipo | Huella | Plantas | Nota |
|---|---|---|---|
| Choza / cabaña | 5 × 6 a 7 × 8 | 1 | 1–2 estancias |
| Casa de aldea | 8 × 10 a 12 × 14 | 1–2 | granero/huerta aparte |
| Casa urbana en hilera | fachada 5–11 (Priestella) × fondo 12–16 | 2–4 | patio interior |
| Taberna/posada | 14 × 18 a 22 × 28 | 2–3 | Posada Pluma de Agua (Priestella) más grande |
| Gremio/ayuntamiento | 30 × 40 a 60 × 80 | 2–4 | sala principal 20 × 30 |
| Iglesia/templo pequeño | 16 × 30 | 1 + torre | nave 8–10 de ancho |
| Catedral/templo mayor | 40 × 70 a 60 × 110 | 1 + torres 40–70 de alto | — |
| Mansión noble | 30 × 50 a 60 × 90 | 2–4 | jardín ≥ 2 × la huella |
| Palacio Real | 200 × 300 a 400 × 500 | 3–6 + torres | debe verificarse contra la estructura real [C/D] |
| Mansión Roswaal | **253 × 94 × 94 de alto** [M] | 6–8 según planta de 12 | existente |

## 3. Calles, plazas y murallas
| Elemento | Medida |
|---|---|
| Calle mayor (avenida) | 12–16 de ancho (se mide sobre la calle; a los lados, aceras de 2) |
| Calle secundaria | 6–8 |
| Callejón | 3–4 |
| Canal (Priestella) | 12 (anulares) y 22 (radiales) [U] |
| Camino rural | 5–7 |
| Plaza de aldea | 25 × 25 a 35 × 35 |
| Plaza de pueblo | 45 × 45 a 70 × 70 |
| Plaza principal de ciudad | 90 × 90 a 160 × 160 |
| Plaza de armas/palacio | 150 × 200 |
| Muralla de ciudad clase D/E | espesor 6–10, alto 18–28 (Priestella: 16 de espesor, coronación Y=88 [U]) |
| Torre de muralla | 10 × 10 a 14 × 14, 28–40 de alto |
| Puerta de ciudad | vano 8–12 de ancho × 9–12 de alto |
| Puente | 8–14 de ancho; longitud según cauce |

## 4. Proporciones dentro de un sector [E]
- Manzana: 60–90 × 60–90 (cuatro a seis parcelas de 10–16).
- Superficie edificada/vías/verde: 55 % / 25 % / 20 % en barrios densos; 35 % / 20 % / 45 % en distritos nobles.
- Cada 120–180 bloques debe aparecer una plaza o cruce reconocible; cada 250–350, un hito alto (torre, campanario, árbol).

## 5. Interiores
- Los interiores explorables siguen la matriz de `ESCALA_CIUDADES.md` (10–20 % de los edificios).
- Mobiliario con escaleras, losas y trampillas (decisión de Priestella, `docs/priestella/diseno.md`), sin entidades, para no sobrecargar el mundo.
- Habitación doméstica: 4 × 5 mínimo; dormitorio noble 6 × 8; salón de recepción 12 × 16; salón de baile 20 × 30.

## 6. Altura y silueta
- Una ciudad tiene un perfil: casas de 8–14 de alto, edificios públicos 16–30, hitos 40–80.
- Hitos de referencia existentes [M]: Árbol de Flugel ≈ 140 de alto (caja 132 × 121), Torre de las Pléyades 285 de alto, Capital Real 231 de alto máximo (estructura).
- Los hitos de más de 150 de alto deben verse desde ≥ 1.000 bloques con distancia de visión alta; con distancia baja (≈ 190) no se ven. Esto es una limitación real a documentar, no un defecto de diseño.

## 7. Escala de mazmorras y ruinas
- Pasillo de mazmorra 3 × 3 (mínimo 2 × 3 en galerías secretas), salas 8 × 10 a 20 × 24, salón principal 24 × 30 a 40 × 50.
- Altura de sala 5–8; salas de jefe 10–14.
- Cantidad de salas por clase: ver `ESCALA_REGIONES.md` §6.

## 8. Reglas para estructuras nuevas
1. Partir de la clase (A–E) y de la tabla anterior; no inventar tamaños sueltos.
2. Respetar el módulo de 4 de piso y puertas 2 × 3 para que los NPC, el jugador y las cinemáticas encajen.
3. Escalas de estructuras exportadas del mapa original se dejan como están aunque no cumplan estas reglas; se arreglan rodeándolas, no modificándolas.
