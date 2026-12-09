# Prueba de adaptación de terreno (beard_box) — NO validada en Minecraft

Datapack mínimo: 1 pieza NBT (`petelgeuse_temple/p02_01`, 48x13x48, copia idéntica del original, DataVersion 3465) + estructura Jigsaw de 1 elemento, `terrain_adaptation: beard_box`.
`pack.mcmeta`: `min_format/max_format 94` (data pack version 94.1 según las notas oficiales de 1.21.11; desde 1.21.9 `pack_format` ya no se usa).

## Instalar
1. Crear mundo nuevo en 1.21.11 (vanilla o con el mod), copiar `datapack/` a `<mundo>/datapacks/prueba_terreno/` (o añadirlo en "Create World > Data Packs").
2. Natural: explorar llanuras/bosque/sabana/taiga (spacing 6 chunks). Dirigido: `/place structure mzcheckpoint:terrain_test`.
## Qué comprobar (reportar)
- ¿Carga sin errores en el log (`terrain_test`, `template_pool`)?
- ¿La pieza aparece y se convierte bien desde DataVersion 3465?
- ¿Con beard_box el terreno se rellena/recorta alrededor, sobre colinas y laderas?
- ¿Choca con aldeas/árboles? Probar también con terreno plano y montañoso.
Nada de esto fue ejecutado: solo se validó la sintaxis JSON.
