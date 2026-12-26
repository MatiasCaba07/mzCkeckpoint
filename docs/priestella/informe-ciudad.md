# Priestella: ciudad completa

La franja del prototipo pasa a ser el círculo entero (vista desde arriba: `vista-ciudad-completa.png`, dibujo de las pruebas).

- Las cuatro vías radiales son la sur girada: canales, esclusas (16), puentes, puerta con torre y puente del lago hasta la orilla.
- Casas en los cuatro distritos, lago de radio 1500 con islas, dique y rampa hasta el terreno natural.
- Jardín, palacio, castillo y Compañía Muse siguen siendo únicos.
- El preset pasa a llamarse "Priestella". Los mundos creados con la franja tendrían cortes: hay que crear uno nuevo.

## Comprobado (pruebas puras)
Las cuatro vías coinciden columna a columna, el agua queda contenida también en la orilla (modelo propio), puertas giradas con sus escaleras, casas en los cuatro distritos.

## Sin comprobar
En el juego solo se probó la franja. Las esclusas de las vías norte, este y oeste no se usaron nunca dentro de Minecraft.

## Medición en servidor real (P8)
Minecraft 1.21.11 con Fabric, cuatro zonas (centro, puerta este, casas del noroeste, lago norte); ejecución 51971359550 de `smoke`.

| Medida | Resultado | Límite del diseño |
|---|---|---|
| Tiempo de la construcción por chunk (media, 579 chunks) | 4,5 ms | 40 ms |
| Peso comprimido por chunk (media / máximo, 144 chunks) | 2,3 / 4,2 KB | 35 KB |
| Block entities por chunk | 0 | 20 |

El tiempo es solo el de la construcción de Priestella (no incluye la generación normal de Minecraft). En disco cada chunk ocupa al menos un sector de 4 KB:
explorar el círculo entero (unos 27.600 chunks) serían alrededor de 110 MB (estimación).
Los bloques comprobados en los archivos guardados (agua en centro y lago, cristal de la puerta este) coinciden y no hubo errores del mod en el registro.
