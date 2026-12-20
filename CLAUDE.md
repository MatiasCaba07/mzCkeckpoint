# ZeroCheckpoint — contexto para Claude

Mod Fabric 1.21.11 (`com.mzcheckpoint`). El usuario habla español: responder en español, breve y sin gastar tokens de más. No hace falta entregar ZIP de respaldo.
**Idioma del mod: 100 % español latino** (neutro de Latinoamérica: nada de "vale", "vosotros", "coger", "ordenador", etc.). Aplica a textos, diálogos, subtítulos, menús, libros y guiones de voz.

## Reglas (del encargo original)
- Nunca modificar ni sobrescribir el mundo original `REZERO MAP` (repo `MatiasCaba07/mimundo`, solo lectura). Trabajar con copias.
- No eliminar ni reemplazar por placeholders los sistemas existentes: Sanctuary, Return by Death, checkpoints, memorias, Mabeasts, Culto de la Bruja, Garden, Ballena Blanca, etc.
- No inventar coordenadas, dimensiones ni ubicaciones. No afirmar que algo funciona si no se comprobó.
- Documentar todos los cambios. Sin generadores vacíos ni código de relleno.
- No implementar generación que destruya o sobrescriba chunks existentes (la generación retroactiva sería tarea aparte y confirmada).

## Estado actual
- Estructuras de REZERO MAP ya extraídas y limpiadas: `src/main/resources/data/mzcheckpoint/structure/<región>/<estructura>/pNN_NN.nbt` (13 estructuras, 1.302 piezas, DataVersion 3465).
- Informe completo: `ESTRUCTURAS_REZERO.md`. Manifiesto con orígenes, offsets, dimensiones y limpieza: `ESTRUCTURAS_MANIFEST.json`.
- Extractor: `tools/extractor_rezero/` (ver su LEEME; necesita el mundo y un escaneo previo, no probado en máquina limpia).
- Excluido a propósito: ciudad moderna, mansión nevada, campo de té de Echidna, Gran Gusano, estatuas de Mediocaballo y Ballena Blanca.

## Worldgen natural (rama feature/worldgen-regiones)
- Preset "RezeroMap (prototipo)": solo el templo de Petelgeuse (`worldgen/`, probado con CI y `tools/smoke`, y visto bien en el juego por el usuario). No tocar: es la prueba de regresión.
- `data/mzcheckpoint/regions/regions.json` (generado por `tools/regiones/gen_regions.py`, validado por `check_regions.py`): 8 grupos (Augria separada en augria, port_bloodsand, elven_lake_city). Pradera/túnel de Pléyades reservados.
- Preset `rezero_map`: compila en CI y se prueba con `tools/smoke/smoke_regions.py` (commits con `[smoke-eula]`; `[augria-eula]` corre solo `smoke_integracion.py`, máx. 6 min; ninguna prueba automática debe pasar de 6 min sin consultar). Sin probar visualmente ni con jugadores. Detalle en CAMBIOS.md.
- Aprobado: great_tree.bin solo modo mapa; LifausTerrain sin nivelar en natural; construcciones no exportadas fuera.

## Pendiente
- La compilación se hace en CI (workflow build); en el entorno de Claude maven de Fabric/Mojang dan 403.
- Probar que 1.21.11 convierte bien las plantillas; revisar cortes de terreno y caminos del desierto.
- Decidir la dimensión del bosque nevado del Santuario y de las salas remotas de Pléyades.
- Diseñar (sin implementar aún) la generación por regiones: layout relativo a Mathers, sin solapes, sin pisar Santuario/zonas protegidas/construcciones de jugadores, con estado persistente.
- Las coordenadas del mod (árbol, Santuario, zonas) son del mapa base: parametrizar si las estructuras se colocan en otro sitio.
- Confirmar permiso de los autores del mapa antes de distribuirlo.

## Notas
- `demos/`, `previews/` y `reference/` no están en este repo (solo en la copia local del usuario).
