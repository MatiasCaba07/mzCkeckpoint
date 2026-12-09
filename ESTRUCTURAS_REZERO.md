# Estructuras de REZERO MAP en ZeroCheckpoint

Origen: `REZERO MAP` (commit f0692f8, 1.20.1, DataVersion 3465), solo lectura. Detalle por estructura y pieza: `ESTRUCTURAS_MANIFEST.json`.

## Exportado
13 estructuras, 1302 piezas de hasta 48×48, 29,878,951 posiciones. En `src/main/resources/data/mzcheckpoint/structure/<región>/<estructura>/`.

| Estructura | Región | X×Y×Z | Origen en el mapa | Piezas |
|---|---|---|---|---|
| `mathers` | territory_mathers | 499×119×778 | -496, 45, -975 | 161 |
| `sanctuary_village_tomb` | sanctuary | 409×62×271 | -508, 57, -1246 | 54 |
| `sanctuary_snow_forest` | sanctuary | 860×48×873 | -1146, 128, -5447 | 342 |
| `petelgeuse_temple` | petelgeuse_temple | 144×95×126 | -640, 58, -580 | 9 |
| `royal_capital` | royal_capital | 1206×231×1151 | -385, 35, -820 | 443 |
| `great_tree` | great_tree | 181×142×239 | 80, 66, -1388 | 20 |
| `augria_tower_ice` | augria_desert | 301×285×211 | -10, 35, 620 | 35 |
| `augria_capital` | augria_desert | 187×45×206 | 50, 55, 1445 | 20 |
| `augria_room_meadow` | augria_desert | 207×51×203 | -6018, 137, -40737 | 21 |
| `augria_room_tunnel` | augria_desert | 239×32×45 | -5808, 85, -40704 | 5 |
| `port_bloodsand` | independent_regions | 236×76×246 | 595, 42, 335 | 30 |
| `elven_lake_city` | independent_regions | 276×117×326 | -1225, 38, 1190 | 42 |
| `augria_roads` | augria_desert | 1550×67×1400 | -950, 56, 300 | 120 |

## Conservado / excluido (sobre las 35 entradas del inventario)
- Conservadas (23): 1-10, 12-17, 20-22, 28, 33-35.
- Excluidas por pedido (4): 11 Gran Gusano, 30 mansión nevada y bestia, 31 ciudad moderna, 32 campo del té. Además se quitaron las estatuas del Mediocaballo y de la Ballena Blanca.
- No seleccionadas (7): 18 cresta oeste, 19 ruina del ermitaño, 23 Smials, 24 The Oasis, 25 Torre de Nissus, 26 Darkest Dawn, 27 construcción menor del sur.
- 29 plataforma de teletransporte: sus bloques quedan dentro del palacio; sin comandos.
- La "Casa del botín de Rom" no se identificó con certeza; los arrabales van completos.
- La entrada 6 del inventario es la tumba del Santuario, no un segundo templo: solo se exporta un templo de Petelgeuse.

## Limpieza
| Estructura | Bloques eliminados o modificados |
|---|---|
| `mathers` | nada |
| `sanctuary_village_tomb` | bloques de comandos: 1 |
| `sanctuary_snow_forest` | bloques de comandos: 23; portal antiguo: 12 |
| `petelgeuse_temple` | redstone de comandos: 2; bloques de comandos: 2 |
| `royal_capital` | redstone de comandos: 11; bloques de comandos: 12; carteles vaciados: 7 |
| `great_tree` | Ballena Blanca (estatua): 40263; bloques de comandos: 8 |
| `augria_tower_ice` | Gran Gusano (estatua): 7688; bloques de comandos: 10; Mediocaballo (estatua): 261 |
| `augria_capital` | nada |
| `augria_room_meadow` | bloques de comandos: 1 |
| `augria_room_tunnel` | bloques de comandos: 1 |
| `port_bloodsand` | nada |
| `elven_lake_city` | carteles vaciados: 2 |
| `augria_roads` | nada |

Las cifras de estatuas incluyen bloques sobre el terreno que quedan fuera de las piezas. Un bloque de comandos rodeado de ≥3 bloques macizos se rellena con el material vecino; si no, queda aire. En los carteles vaciados se conserva el bloque.

Conservado a propósito (revisar si molesta): redstone decorativa y del ascensor del coliseo, portales decorativos de ciudades, cofres con contenido, libros, spawners, barreras, bloques de luz, créditos de autores, montón de huesos bajo la torre (se consideró escenografía).

- Bloques especiales / entidades de bloque: barrier 55304, pearlescent_froglight 7113, chest 6270, light_gray_terracotta 5328, shroomlight 4843, bed 4364, banner 3379, skull 2474, furnace 2240, sign 2152, light_blue_terracotta 2049, light_blue_carpet 1478, enchanting_table 1286, light_blue_wall_banner 1271, dropper 1215, light_gray_carpet 1080, barrel 1004, light_blue_wool 791, light_gray_wool 535, light_gray_glazed_terracotta 334, light_blue_stained_glass_pane 294, jukebox 276, brewing_stand 218, end_portal 216, light_blue_glazed_terracotta 209, light_gray_stained_glass_pane 199, light_blue_bed 188, shulker_box 168, beacon 164, nether_portal 162, light_gray_bed 142, ender_chest 139, light_weighted_pressure_plate 128, dragon_egg 99, campfire 92, hopper 87, light 74, lectern 67, blast_furnace 59, trapped_chest 58, smoker 47, light_blue_stained_glass 46, daylight_detector 25, light_gray_stained_glass 24, light_gray_wall_banner 21, light_blue_concrete 20, chiseled_bookshelf 19, light_blue_banner 18, dispenser 13, bell 13, decorated_pot 11, conduit 10, light_gray_shulker_box 9, mob_spawner 2, spawner 2, light_gray_concrete 2, hanging_sign 1, light_gray_banner 1, comparator 1
- Entidades conservadas: item_frame 869, armor_stand 190, painting 117, boat 11, glow_item_frame 2
- Entidades no exportadas: rabbit 132, strider 126, pig 93, sheep 76, cow 54, horse 51, parrot 31, chicken 18, tropical_fish 18, villager 12, hoglin 9, item 9, chest_minecart 8, zombie 6, salmon 2, donkey 2, wolf 2, mooshroom 2, armor_stand 1, cod 1, pufferfish 1
- Tablas de botín referenciadas: solo vanilla (`chests/simple_dungeon`, `chests/jungle_temple`).

## Uso y generación futura (NO implementada)
Las plantillas se cargan solas; no hace falta código. Prueba manual en un mundo de prueba:
`/place template mzcheckpoint:territory_mathers/mathers/p00_00 <x y z>` (cada pieza en origen + `offset`).

Para generarlas más adelante:
1. Un colocador propio que lea el manifiesto y ponga las piezas por lotes (varios ticks). Una región entera es demasiado grande para jigsaw.
2. Mantener `posicion_relativa_a_mathers` en las regiones del Overworld.
3. Antes de colocar, despejar por encima de cada columna (el aire superior no está en las piezas).
4. Rechazar zonas con construcciones de jugadores, Santuario o áreas protegidas, y chunks ya generados.
5. Guardar en estado persistente qué piezas ya se pusieron.
6. La generación retroactiva debe ser una tarea aparte y confirmada.

## Pendientes y límites
- **No compilado:** `maven.fabricmc.net` y Mojang responden 403 desde este entorno. No se cambió código Java.
- **No probado en Minecraft.** La conversión 3465 → 1.21.11 la hace el juego al cargar y está sin verificar.
- Las piezas no guardan biomas (el manifiesto lista los de origen).
- El mod tiene coordenadas fijas del mapa base (árbol, Santuario, zonas): si las estructuras se colocan en otro sitio, habrá que parametrizarlas.
- Bordes: unos pocos bloques artificiales quedan justo fuera (≤9 por estructura) y 12 bajo el suelo de la capital.
- Falta una revisión visual en juego de cortes de terreno, caminos del desierto y posibles estatuas de animales pequeñas no detectadas.
- Falta decidir la dimensión del bosque nevado y de las salas remotas.
- El jar crece unos 75 MB.
- El mapa es de terceros: confirmar permiso de los autores antes de distribuir.

## Verificación realizada
Relectura de las 1302 piezas (tamaño, posiciones únicas y dentro de rango), cero bloques de comandos, sin `clickEvent` ni correos, comparación bloque a bloque con el original (las únicas diferencias son las de la limpieza) y vistas del árbol y la zona del gusano.
