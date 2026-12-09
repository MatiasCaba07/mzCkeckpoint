# Auditoría previa: mapa Re:Zero en ZeroCheckpoint (2026-12-05)

Estado: **solo auditoría**. No se modificó el proyecto ni el mundo. No se generó un ZIP nuevo.
Backup: copia idéntica del ZIP v35 (SHA-256 verificado) en el espacio de trabajo.

## 1. Compilación
- `gradlew build` **no se puede ejecutar aquí**: la descarga de Gradle devuelve 403 en el proxy; Mojang y Fabric Maven tampoco responden.
- Java 21 disponible. Pruebas puras del proyecto sin cambios: 23 de 24 pasan.
- `LifausPlainsSim`: 20 OK, 5 fallos (colinas, montañas, pendiente, agua, bajo el mar). Ya fallan en el ZIP recibido.

## 2. Incoherencia en el ZIP v35
`BIOMA_Y_RENDIMIENTO.md` dice que se eliminaron la generación del árbol, la pradera y la arena (`buildUnit`, `dressChunk`,
`dressArena`, `LifausMeadow`, `LifausArena`). En el código recibido **siguen presentes y `LifausService` las llama**.
Puede que la fusión haya recuperado una versión anterior. Conviene confirmar cuál es la rama buena.

## 3. Mundo original
Minecraft **1.20.1** (DataVersion 3465), guardado con Forge, WorldEdit y mapas Xaero. Destino: 1.21.11 (hay que convertir con DataFixer).

| Zona | Regiones | Chunks | Tamaño | Comprimido (estimado por muestra, xz) |
|---|---|---|---|---|
| Principal (Overworld) | 50 | 51.200 | 465 MB | ~213 MB |
| Norte lejana | 30 | 18.969 | 147 MB | ~45 MB |
| Mansión nevada | 2 | 930 | 8 MB | ~5 MB |

No incluye Nether, End, entidades ni POI. Meter el terreno completo daría un mod de unos 260 MB o más.

## 4. Coordenadas
Método: lectura de regiones, carteles, bloques de comandos y mapas generados. Nada se comprobó dentro del juego.

| Lugar | Coordenadas | Verificación |
|---|---|---|
| Mansión Roswaal | -206, 120, -816 | Construcción vista; nombre por forma y cartel de camino |
| Gran Árbol | centro aprox. 145, -1285 (copa X 90..200, Z -1342..-1229) | Tronco desde Y~72, copa hasta ~200. 170,210,-1285 cae dentro |
| Ballena (estatua de bloques) | 222, 310, -1175 | Vista; es una construcción fija, no una entidad |
| Tumba de Echidna | ruina X -476..-397, Z -1178..-1115 | **Deducido** (forma y bloques) |
| Aldea junto a la tumba | X -275..-107, Z -1242..-1075 | Vista (camas, cofres); nombre "Arlam" **deducido** |
| Fiesta del té | -5958, 148, -39540 | Destino del bloque de comandos en -477,81,-1150 |
| Capital | -9, 72, -176 | Destino de un bloque de comandos; carteles |
| Castillo | 500, 270, -736 | Construcción vista; nombre deducido |
| Coliseo | 704, 70, -431 | Cartel |
| Torre de las Pléyades | 171, 70, 739 | Torre y teletransportes; nombre deducido |
| Mansión nevada | -193304, 96, 21732 | Destino del bloque en -520,69,-513 |
| Gran Conejo (Nether) | -740, 140, -5080 | Entidades "killer bunny" |
| Ciudad lejana | -6239, -41367 | Vista; sin nombre verificable |

## 5. Santuario y barrera
- **En el mapa no hay un pueblo que rodee la tumba.** El más cercano está unos 120 bloques al este.
- Santuario actual: centro calculado por semilla (1800 a 3000 bloques del origen), radio 48, 24 pilares.
- Una barrera circular que cubra tumba y esa aldea: centro aprox. -292, -1159, radio ~210 (el máximo del código es 512).
  Pisaría unos 16 bloques del borde norte de los jardines de la mansión. Hacen falta más pilares.

## 6. Otros puntos
- "Atalaya": no encontré ninguna construcción con ese nombre en el código. Falta identificarla.
- El comando real es `/zerorealm` (el pedido dice `/zerzerorealm`).
- Autoría: hay carteles de terceros (DMEDVED, Paulzero, THSchutt/TomBuilder). No encontré ninguna licencia entre los archivos
  del mundo. Antes de distribuir el mod con estas construcciones hace falta permiso de sus autores.

## 7. Diseño propuesto (sin implementar)
1. Exportador fuera del juego: regiones 1.20.1 a un paquete por chunk, con manifiesto de lugares y dimensiones.
2. Mundos nuevos marcados: cada chunk se aplica una sola vez al generarse (conversión con DataFixer). Sin copiar el mundo al iniciar.
3. Mundos existentes: nada automático; migración explícita con backup.
4. Santuario, barrera, árbol del encuentro y teletransportes leen las posiciones del manifiesto.
5. Nidos de Mabeasts y Culto: se reutilizan los sistemas actuales, con zonas excluidas.
