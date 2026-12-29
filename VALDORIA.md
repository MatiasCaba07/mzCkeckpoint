# Valdoria y el Gran Bosque

**Compila en CI (`9c4b3a9`, 29-dic-2026); sin probar en el juego.** El entorno no tiene NPC, diálogos, misiones, enemigos ni eventos. El inicio de campaña y la llegada al pueblo están en `docs/arco1/INICIO_CAMPANA.md`.

## Dónde
En mundos normales y de regiones (no en el prototipo del templo): el sitio válido más cercano al centro, desde 600 bloques, en bosque, taiga o pradera. En un **mundo nuevo** el punto de aparición queda en el claro de los árboles gigantes. `/rezero valdoria` muestra las coordenadas; también quedan en `mzcheckpoint/valdoria.properties`.

## Contenido
- **Pueblo (144x144):** plaza con pozo y puesto, posada de tres plantas, herboristería con jardín, herrería con fragua, biblioteca de dos plantas, guardia con torre, 10 casas, 2 almacenes, 2 graneros, huertas, corrales, faroles y puentes. Sin muralla.
- **Bosque (radio 400):** transición rala junto al pueblo, árboles de varias especies, gigantes, bosque oscuro, abedules, claro de flores, arroyo, cascada, estanque, lago, ruinas, campamento, cueva natural, mirador y senderos.
- **Reservado:** espacio para la arena del jefe, al oeste.

## Generación y protección
- `valdoria/ValdoriaModel` (trazado), `Village` (construcciones), `Trees`, `ValdoriaSite` (sitio), `ValdoriaFeature` (escritura por chunk), `ValdoriaService` (registro, aparición, comando).
- Se elige una vez y no se mueve. Solo en chunks nunca generados; evita regiones, Priestella y la cueva. Aldeas y el Culto no construyen encima.
- Se genera a medida que se explora; no fuerza la carga de chunks.
- Cambia el terreno solo dentro de su huella: nivela el pueblo, los claros y las orillas, y levanta el cerro del mirador y el peñasco de la cueva.

## Diferencias con `docs/arco1/`
Ese diseño proponía plantillas `.nbt` dentro del sistema de regiones; se hizo por código, con sitio propio. Faltan los sectores de cristales y los habitantes.

## Pendiente
Probar: altura de la aparición, tirón al elegir el sitio, cortes de terreno en mundos quebrados, puertas, camas, escaleras y agua de la cascada.
