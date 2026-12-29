# Cueva del Culto: Petelgeuse

**Compila en CI (`9c4b3a9`, 29-dic-2026); sin probar en el juego.** Inspirada en la cueva del episodio 15; túneles, sector del Culto y arena son ampliaciones propias.

## Dónde
En el mundo normal de Minecraft y en RezeroMap (no en el prototipo del templo). Bosque o taiga con la entrada a 68 o más de altura: en regiones, en el lugar válido más cercano al territorio de Mathers (ningún punto de la cueva a menos de 96 bloques, para que sus laderas no la tapen); en otros mundos, desde 200 bloques del centro (0, 0). Si cerca no hay terreno sin generar, busca más lejos. `/rezero cueva` muestra las coordenadas.

## Sectores (profundidad bajo la entrada)
| Sector | Medidas | Profundidad |
|---|---|---|
| Entrada: peñasco y cortina de hojas | boca ~5 x 4 | 0 |
| Túneles con 2 cámaras laterales | 3-7 de ancho | 0 a 22 |
| Culto: reunión, descanso, depósito, estudio | reunión ~22 x 18 | 22 |
| Cámara de Petelgeuse: contrafuerte, cadenas, centro libre | ~32 x 26 | 30 |
| Arena: 6 columnas irregulares, 2 repisas, luz invisible | ~66 x 66, alto 28 | 52 |

## Ampliación (sin compilar ni probar)
Sectores propios, agregados a la cueva sin cambiar su ubicación, lo ya construido ni la arena.

| Sector | Qué tiene | Profundidad |
|---|---|---|
| Prisión | 7 celdas con rejas y puerta de hierro, camas, cadenas, sala de guardia | 22 |
| Santuario del Culto | altar sobre tres escalones, columnas, candelabros, estandartes | 30 |
| Biblioteca | estantes, mesas de lectura, archivo, galería alta con escalera | 24 |
| Lago subterráneo | orillas irregulares, profundidad variable, cascadas, estalagmitas | 44 |
| Galería de puentes | grieta vertical con pasarelas a -16, -28, -36 y -43 | 16 a 43 |
| Cámara secreta | paso angosto oculto tras una pantalla de roca en el santuario | 34 |
| Apoyo | 2 dormitorios, depósito, cocina, taller | 18 a 30 |

`cave/CaveExpansion` tiene la geometría y la decoración. Puertas de hierro cerradas sin botón; libros y arcas sin contenido.

**Compatibilidad:** la ampliación solo se genera en cuevas elegidas desde ahora (`version=2` en las propiedades). En mundos con una cueva ya guardada no cambia nada; para verla completa hace falta un mundo nuevo.

## Generación y protección
- `cave/CaveModel` (geometría), `CaveFeature` (escritura por chunk), `CaveSite` (sitio), `CaveService` (registro, comando, cultistas).
- El sitio se elige una vez y se guarda en `mzcheckpoint/cueva_petelgeuse.properties`. Solo en chunks nunca generados; evita regiones, Priestella, Santuario y zonas excluidas del Culto. Sin sitio adecuado no se genera.
- Ni los sitios aleatorios del Culto ni otras estructuras se construyen encima.
- Cultistas (1 guía, 1 adepto, 4 comunes) y botín de 4 cofres: una sola vez, al acercarse un jugador.

## Pendiente
Compilar y probar (jefe y cinemáticas: ver PETELGEUSE.md); ficha de enciclopedia; ajustar fidelidad con capturas del episodio.
