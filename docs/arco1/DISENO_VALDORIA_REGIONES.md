# Valdoria e integración con las regiones

> **Desactualizado (27-dic-2026).** Valdoria se construyó por código con sitio propio (`VALDORIA.md`), no como grupo de `regions.tsv`. La integración con la campaña está en `INICIO_CAMPANA.md`. Lo que sigue es el diseño original.

## 1. Cómo funciona hoy el generador (leído en `worldgen/`)

- **Activación:** `NaturalWorldgen.regionsActive` solo es verdadero con la fuente de biomas de `mzcheckpoint:overworld_regions`, es decir, el preset **`mzcheckpoint:rezero_map`, «RezeroMap (regiones)»** (o mundos antiguos con `RezeroRegionsBiomeSource`). En un mundo normal no se genera ninguna región.
- **Datos:** `data/mzcheckpoint/regions/regions.tsv` (grupos, construcciones, piezas ≤ 48 bloques), generado por `tools/regiones/gen_regions.py` desde `ESTRUCTURAS_MANIFEST.json`.
- **Elección del sitio:** `RegionPlanner`, una vez por mundo, con semilla y terreno real sin generar chunks. Anillo de 1.500 a 10.000 bloques (ampliable), separación mínima 256, reglas de bioma y relieve en `RegionRules`. Los grupos se colocan **de mayor a menor superficie**.
- **Persistencia:** `<mundo>/mzcheckpoint/rezero_regions.properties`. Un grupo colocado no se mueve. Un archivo ilegible es error: nunca se recalcula en silencio.
- **Escritura:** `RegionFeature`, chunk a chunk durante la decoración; `RegionTerrain` adapta el relieve con datos `terrain/<id>.col.gz`.
- **Protección:** `RegionKeepOut` impide que estructuras de superficie ajenas nazcan encima (margen 128).

## 2. Contradicción a resolver antes de implementar

Pediste usar el sistema de regiones **sin depender del preset `rezero_map`**. En el código, **ese sistema es el preset `rezero_map`**. La plantilla REZERO MAP es otra cosa (`map/RezeroMap`, mundo instalado a mano) y sí puede quedar fuera.

| Opción | Qué implica |
|---|---|
| **A (recomendada)** | Valdoria es un grupo más del sistema de regiones. El jugador crea el mundo con «RezeroMap (regiones)». No usa la plantilla ni coordenadas fijas. |
| B | Activar las regiones en cualquier mundo nuevo. Cambia `regionsActive`, afecta a mundos sin preset (incluidos los existentes en chunks nuevos) y necesita pruebas propias. |

El resto de este diseño vale para las dos.

## 3. Grupo `valdoria`

Posiciones **relativas al grupo** (propuesta de diseño; no son coordenadas del mundo).

| Construcción | Tamaño aprox. | Posición relativa | Contenido |
|---|---|---|---|
| `valdoria_ruins` | 32×32 | oeste | Ruinas y piedra del símbolo |
| `valdoria_camp` | 24×24 | centro oeste | Campamento abandonado |
| `valdoria_markers` | piezas pequeñas cada ~40 bloques | entre ambas y el pueblo | Señales y sendero |
| `valdoria_village` | 144×144 | este, a ~300 bloques del punto de despertar | Los 9 sectores y la arena en la entrada del bosque |

El bosque intermedio es el terreno natural: no se pega un bosque artificial.

Distribución del pueblo: plaza al centro; posada junto a la plaza; herboristería con jardín al norte; herrería apartada al este; puesto de guardia junto a la entrada del bosque (oeste); biblioteca al noreste; casas al sur; campos en el borde sur; arena de unos 48×48 entre el pueblo y el bosque. Sin muralla. Todo dentro de 128 bloques del punto de control del ataque (límite de restauración de entidades).

Regla propuesta en `RegionRules`: biomas `plains`, `sunflower_plains`, `meadow`, `forest`, `birch_forest`, `flower_forest`, `river`; fracción mínima 0,70; relieve máximo 10.

## 4. Cambios necesarios

1. Plano propio de Valdoria y herramienta que genere las piezas `.nbt` y los `.col.gz`. No existe en el mapa original.
2. `gen_regions.py`: admitir un grupo que no viene del manifiesto, para que regenerar no lo borre.
3. `RegionPlanner.plan`: **colocar Valdoria al final**, sin importar su tamaño. Así los sitios de las regiones actuales no cambian para la misma semilla.
4. `RegionRules.RULES`: reglas de cada construcción (sin regla, `fit` lanza error).
5. `RezeroCommand.DEST`: añadir `valdoria`.
6. `MapZones`: zona de Valdoria para que Culto y ecosistema no construyan ni actúen allí.
7. Servicio de pueblo (servidor): coloca NPC y registra cristales cuando los chunks cargan. La plantilla solo lleva bloques. Cada NPC tiene un UUID guardado, para no duplicar.

## 5. Mundos existentes (riesgo real)

`RegionLayout.ensure` marca como «sin sitio» a un grupo que no está en el archivo guardado. `/rezero retry` lo colocaría **sin comprobar si esos chunks ya se generaron o si hay construcciones de jugadores**: el pueblo saldría cortado o encima de algo.

Solución propuesta: para Valdoria, descartar todo candidato cuya huella, con margen de 64, tenga algún chunk ya guardado en disco. La forma de consultarlo sin generar chunks **está por verificar**. Hasta entonces, Arco 1 solo en mundos nuevos.

## 6. Criterios de aceptación

- El pueblo aparece en un bioma válido y no toca otras regiones.
- Cerrar y reabrir no lo mueve ni lo duplica.
- Las demás regiones quedan en el mismo sitio que sin Valdoria, con la misma semilla.
- Si no hay sitio, se informa el motivo y la campaña no empieza.
