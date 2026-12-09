# Cristales perimetrales de protección (cuenta 6)

Un único ítem/bloque: `mzcheckpoint:protection_crystal` ("Cristal de Protección"): una gema pequeña (no un cubo) que crece desde la cara donde se coloca, como un cúmulo de amatista: **suelo, techo o cualquier pared** (necesita un bloque sólido que la sostenga; si ese bloque desaparece, se rompe y suelta el ítem). **No hay cristal central ni radio**: la protección es el interior de un rectángulo (alineado con los ejes) cuyas esquinas y puntos intermedios son cristales colocados por el jugador. El nivel solo depende de cuántos cristales hay y dónde.

## Los cuatro niveles
Lados del rectángulo: N (oeste→este), E, S, O. Cada lado se divide en `s` tramos iguales.

| Nivel | Cristales | Tramos por lado | Distribución | Tamaño máx. orientativo |
|---|---|---|---|---|
| 1 | 4  | 1 | 4 esquinas | 32×32 |
| 2 | 8  | 2 | 4 esquinas + 4 puntos medios | 64×64 |
| 3 | 16 | 4 | 4 esquinas + 12 intermedios (punto medio de cada tramo del nivel 2) | 128×128 |
| 4 | 32 | 8 | 4 esquinas + 28 intermedios | 256×256 |

- Los niveles son anidados: el nivel 3 contiene las posiciones del nivel 2 del mismo rectángulo. Al completar el siguiente nivel sobre el mismo rectángulo, el perímetro **se mejora** (misma identidad). Mientras se construye la mejora, el nivel anterior sigue activo.
- Para ampliar la aldea basta con colocar un rectángulo nuevo mayor; no hace falta conservar coordenadas. Si el nuevo rectángulo reutiliza cristales de uno anterior, el anterior queda absorbido siempre que **todos** sus cristales formen parte del nuevo.

## Validación (`PerimeterRegistry`, lógica pura)
Un perímetro es válido solo si:
1. Las 4 esquinas son cristales y forman un rectángulo alineado con los ejes (mismas X en los lados O/E, mismas Z en N/S, exactas).
2. Existen **todos** los puntos del nivel (4/8/16/32) en su posición: el punto ideal `k·W/s` se acepta redondeado hacia abajo o arriba (|c − ideal| < 1), de modo que tamaños impares también funcionan. Un punto corrido más de eso, o fuera de la línea del lado, no cuenta.
3. Tramos consecutivos: distancia horizontal entre `MIN_SEGMENT`=4 y `MAX_SEGMENT`=32 (constante en `CrystalRules`).
4. La comprobación es horizontal. Solo se exige que consecutivos no difieran más de `MAX_ADJACENT_DY`=24 en altura (terreno irregular).
5. El anillo cierra (el último punto conecta con la esquina inicial).

Propiedad de cristales: un cristal pertenece como máximo a un perímetro. Una estructura nueva solo puede quitarle cristales a otro perímetro si **todos** los de este quedan dentro de la nueva (absorción). Así, si se rompe un cristal de un perímetro de 8, **las mitades no se activan solas**.

Un perímetro incompleto queda como registro inactivo (conserva su nivel y los cristales restantes) hasta que se repara. Solo baja de nivel si el jugador retiró todos los cristales sobrantes (reducción intencional). Romper un cristal "nuevo" de un nivel 3 lo desactiva (no cae al nivel 2).

Cada perímetro tiene un `UUID`; varios perímetros (también superpuestos o cruzados) conviven y son independientes. Aldeas vecinas pueden compartir calle usando cristales distintos y contiguos (no se comparten cristales).

## Área protegida
`área = (x1 − x0) × (z1 − z0)` con las posiciones reales de las esquinas. La zona protegida es el rectángulo cerrado `x0 ≤ x ≤ x1`, `z0 ≤ z ≤ z1` (incluye la línea de cristales), a toda altura y en la dimensión donde se construyó. No hay radio circular.
Los cristales sobrantes de un intento fallido pueden formar rectángulos válidos más pequeños **dentro** del propio rectángulo; nunca se protege nada fuera.

## Efectos (solo sobre Wolgarm, Rata de Alas Negras y Wagpig)
- Aparición: doble capa. (1) las tres reglas de `MabeastEntities` rechazan posiciones protegidas; (2) cada Mabeast sobrescribe `checkSpawnRules` y rechaza cualquier origen automático (natural, generación de chunk, estructura, spawner, evento, refuerzos...). Solo se permiten `/summon`, ítems de aparición, mobs guardados, dispensadores, cría y conversión; los que queden dentro por esas vías salen caminando.
- **Barrera dura:** los tres mobs sobrescriben `Entity#move` y cualquier paso que los meta en una zona activa se cancela (`PerimeterGeometry.clampMove`): no entran caminando, ni empujados por retroceso u otros mobs. Se deslizan por el borde, nunca se teletransportan, y un mob que ya está dentro puede salir siempre. Solo afecta a estas tres especies.
- `MabeastGoals.AvoidPerimeter` (prioridad 0, navegación normal): dentro → sale por el lado más cercano; fuera a ≤5 bloques → se aleja. Sin teletransporte, sin desaparición, sin barrera invisible (si no hay camino, solo recibe un pequeño empuje hacia la salida). Descarta objetivos que estén dentro de la zona.
- Los jugadores dentro de una zona activa no son detectados/seguidos (`MabeastGoals.nearest`).
- Aldeanos: no reciben daño de las tres especies dentro de una zona activa (`ALLOW_DAMAGE`).
- El Wagpig no vuelve a "su hogar" si este quedó dentro de una zona protegida.
- Mobs vanilla: sin ningún cambio.

## Indicación visual
Estado `active` del bloque (el modelo tiene 6 orientaciones × 2 estados): textura más brillante, luz 12 (apagado: textura oscura, luz 5), partículas discretas del lado cliente, ráfaga de partículas + sonido de baliza al activarse, humo + sonido al romperse, mensaje en la barra de acción a jugadores cercanos. Clic derecho sobre un cristal (sin sostener cristales) muestra el estado: nivel, tamaño, cristales faltantes con coordenadas. Comandos: `/zeroperimeter info` (perímetro más cercano) y `/zeroperimeter list`.

## Receta
2 cristales por: `A L A / L D L / A L A` con A = fragmento de amatista, L = lapislázuli, D = diamante. Nivel 1 = 2 crafteos (2 diamantes, 8 fragmentos, 8 lapislázuli); nivel 4 = 16 diamantes, 64 fragmentos, 64 lapislázuli. Se rompe con pico y se recupera.

## Rendimiento y persistencia
- Los eventos de bloque solo encolan la posición; al final del tick se lee el bloque real (independiente del orden de llamadas; cubre explosiones, pistones, `/setblock` y la reversión de Return by Death). Búsqueda local solo al colocar/romper.
- Consulta de protección O(1) por índice de chunks de perímetros activos. No se recorren bloques del área ni todos los cristales por tick: verificación de 2 cristales registrados por tick (solo si su chunk está cargado; nunca carga chunks).
- Guardado: `<mundo>/mzcheckpoint/crystals/perimeters.zcc` (cristales, perímetros con UUID, nivel, activo, miembros), atómico, cada ≤5 s si hay cambios y al cerrar. Al cargar se revalida cada perímetro (un archivo manipulado o duplicado no activa nada falso; archivo ilegible → `.corrupt`).
- Los cambios visuales (`active`) usan `BlockJournal.unrecorded`: Return by Death no los revierte; sí revierte colocar/romper cristales, y el registro sigue al mundo.

## API para el ecosistema (guaridas, nidos, territorios, acontecimientos)
`CrystalService.isProtected(Level, BlockPos)`, `isProtected(Level,x,z)`, `intersectsProtected(Level,minX,minZ,maxX,maxZ)`, `escapeFor(...)`, `isMabeast(Entity)`.

## Integración con la cuenta 5: estado real del ZIP
El ZIP contiene **solo** las tres entidades y su aparición natural (`MabeastEntities`, `MabeastGoals`, ...). **No existen** guaridas, nidos, territorios (más allá del radio de 14 del Wagpig), rastros propios ni acontecimientos. Integrado: aparición natural, expulsión/evitación, protección de aldeanos, hogar del Wagpig. **Pendiente de integrar cuando existan:** generación de guaridas, nidos, territorios y acontecimientos → deben llamar a `CrystalService.isProtected/intersectsProtected` antes de crearlos.

## Forma del cristal
Modelo propio (`models/block/protection_crystal*.json`): cuerpo facetado que se afina en punta + dos esquirlas laterales inclinadas y una frontal; hitbox ~8×13×8 según la orientación. Ícono de ítem plano basado en la gema de referencia. La posición que cuenta para el perímetro es la del bloque donde está el cristal, sea cual sea su orientación. Las esquirlas inclinadas usan rotaciones de ±22,5° cuyo sentido no pude comprobar visualmente: si apuntan hacia dentro en vez de hacia fuera, basta invertir el signo en `gen_crystal_resources.py`.


## Integración con el ecosistema (versión integrada)
`EcosystemService.onInitialize` registra una zona en `EcoProtection` que consulta `CrystalService.intersectsProtected` (solo perímetros ACTIVOS, Overworld). Efecto: no se construyen guaridas/nidos/territorios ni se ejecutan eventos dentro de un perímetro activo. Sin probar en Minecraft.
