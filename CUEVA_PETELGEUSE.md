# Cueva del Culto: Petelgeuse

**Sin compilar ni probar.** Inspirada en la cueva del episodio 15; túneles, sector del Culto y arena son ampliaciones propias.

## Dónde
Solo en mundos de regiones (Predeterminado / RezeroMap). Bosque o taiga a 200-600 bloques del territorio de Mathers, con la entrada a 68 o más de altura. `/rezero cueva` muestra las coordenadas.

## Sectores (profundidad bajo la entrada)
| Sector | Medidas | Profundidad |
|---|---|---|
| Entrada: peñasco y cortina de hojas | boca ~5 x 4 | 0 |
| Túneles con 2 cámaras laterales | 3-7 de ancho | 0 a 22 |
| Culto: reunión, descanso, depósito, estudio | reunión ~22 x 18 | 22 |
| Cámara de Petelgeuse: contrafuerte, cadenas, centro libre | ~32 x 26 | 30 |
| Arena: 6 columnas irregulares, 2 repisas, luz invisible | ~66 x 66, alto 28 | 52 |

## Generación y protección
- `cave/CaveModel` (geometría), `CaveFeature` (escritura por chunk), `CaveSite` (sitio), `CaveService` (registro, comando, cultistas).
- El sitio se elige una vez y se guarda en `mzcheckpoint/cueva_petelgeuse.properties`. Solo en chunks nunca generados; evita regiones, Priestella, Santuario y zonas excluidas del Culto. Sin sitio adecuado no se genera.
- Ni los sitios aleatorios del Culto ni otras estructuras se construyen encima.
- Cultistas (1 guía, 1 adepto, 4 comunes) y botín de 4 cofres: una sola vez, al acercarse un jugador.

## Pendiente
Compilar y probar; Petelgeuse como personaje y jefe; cinemática; límites de combate y fases; ficha de enciclopedia; ajustar fidelidad con capturas del episodio.
