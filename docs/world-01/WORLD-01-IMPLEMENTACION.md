# Implementación y pruebas

Nada se compiló ni ejecutó. Las librerías de Minecraft no se podían descargar desde la sesión.

## Firmas de 1.21.11 sin verificar (mirar primero si falla la compilación)
- Métodos de `ChunkGenerator` en `AtlasChunkGenerator` (`fillFromNoise`, `applyCarvers`, `addDebugScreenInfo`, etc.).
- `ChunkAccess.setBlockState(pos, estado)`, `Heightmap.Types.isOpaque()`, llamadas de `spawnOriginalMobs`.

## Hecho solo de forma estática
Huellas sin solapes, medidas iguales a `regions.tsv`, caminos fuera de las construcciones; una segunda revisión independiente muestreó orillas y caminos con una copia en Python del atlas (previa a los últimos arreglos).

## Prueba en el juego (mundo NUEVO, preset Lugunica)
1. El mundo se crea y el registro no muestra errores de `[mzcheckpoint]`.
2. Aparición en el bosque de Valdoria (1792, 70, 1600); el camino llega al pueblo.
3. `/rezero` muestra las regiones; visitar capital (0,0), Mathers (-8800,0), Santuario (-10680,-1530), árbol (-4200,-400), Augria (32000,0), Priestella (-36000,0).
4. Camino real: faroles y puente sobre el río en x≈-2050.
5. Bordes de cada construcción: sin paredes ni escalones.
6. Campaña: despertar, capital, mansión; NPC en su sitio.
7. Santuario: barrera y sala del portal.
8. Abrir un mundo viejo: igual que antes.

## Limitaciones conocidas
- Sin cuevas ni barrancos (salvo la cueva de Petelgeuse y lo que traigan las plantillas).
- Los caminos llegan al borde de la huella, no necesariamente a la puerta de la construcción.
- No se comprobó por qué lado entra el camino a los puentes de Priestella.
- Los lagos de lava vanilla de la decoración podrían caer sobre un camino.
- El inicio del sendero al Santuario, pegado a Mathers, puede quedar deformado por la rampa de la región.
- Sin rutas de NPC, mapa en pantalla ni viaje rápido.
