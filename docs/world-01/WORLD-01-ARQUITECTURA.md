# Arquitectura

```
data/mzcheckpoint/atlas/lugunica_v1.txt
        └─ Atlas (Java puro): column(x,z) -> altura, agua, camino, puente, rol de bioma
              ├─ AtlasBiomeSource   (bioma; marca el mundo en level.dat)
              ├─ AtlasChunkGenerator (bloques, chunk por chunk)
              └─ AtlasRoadFeature    (quita vegetación de los caminos)
NaturalWorldgen.regionsActive() = true  ->  RegionLayout.fromAtlas()  ->  mismas estructuras y sistemas de siempre
```

- **Un solo sistema de colocación.** El atlas solo reemplaza la *búsqueda* de sitio (`RegionPlanner`) por posiciones fijas. Estampado, `rezero_regions.properties`, `MapFrame`, campaña y NPC no cambian.
- Valdoria, cueva de Petelgeuse y Priestella toman su sitio del atlas.
- El templo prototipo (`PetelgeuseSliceFeature`) se desactiva en mundos de atlas: el grupo Mathers ya trae el templo.
- Estructuras ajenas bloqueadas en el overworld de atlas, salvo fortalezas (portal al End).

## Persistencia
- `level.dat` guarda el generador y el nombre del atlas.
- El terreno no depende de la semilla: el mismo atlas da siempre el mismo mapa.
- Posiciones: los mismos `mzcheckpoint/*.properties` de siempre.
- **No editar `lugunica_v1.txt` una vez que haya mundos creados**: habría escalones entre chunks viejos y nuevos. Todavía no se publicó, así que hoy sí se puede ajustar.

## Protección de mundos existentes
Todo cambio de comportamiento depende de que la fuente de biomas sea `AtlasBiomeSource`. La única excepción: `zz_atlas_roads` se agrega a los biomas de todos los mundos, pero sale sin hacer nada fuera de un atlas. No hay migración.
