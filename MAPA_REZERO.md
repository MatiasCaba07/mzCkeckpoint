> **Reemplazado en la Etapa 2A por `MUNDO_BASE.md`** (ya no hay importador de chunks ni `exportar_mapa.bat`). Lo siguiente es histórico; la lista de lugares y las coordenadas siguen vigentes.

# MAPA_REZERO.md: generador del mapa (Etapa 1, 2026-12-05)

**Estado: exportador ejecutado y verificado sobre el mundo real. El código del mod NO se compiló ni se probó en Minecraft.**

## Cómo usarlo (Windows, JDK 21)
1. Clonar `https://github.com/MatiasCaba07/mimundo`.
2. En la carpeta del proyecto: `.\exportar_mapa.bat "C:\ruta\mimundo\REZERO MAP"` (crea `src\main\resources\rezero_map`, unos 310 MB).
3. `.\gradlew.bat clean build`. Si hay errores, pasar la salida completa.
4. Crear un mundo **nuevo** con la semilla `4413434678807135412` (la del mapa original), para que el terreno de los bordes encaje mejor.
5. `/zeromap info` y `/zeromap tp <lugar>` (en creativo o espectador).

## Funcionamiento
- Al iniciar el servidor: mundo sin regiones guardadas y mod con datos = mundo de mapa (`<mundo>/mzcheckpoint/rezero_map.flag`).
  Un mundo existente nunca se convierte.
- `ChunkMapRezeroMixin`: si un chunk no está guardado en disco, se toma del paquete y se actualiza de 1.20.1 con el DataFixer del juego.
  Un chunk ya guardado nunca se reemplaza. No hay copia del mundo al iniciar ni trabajo por tick.
- Dimensiones: Overworld y Nether. El resto se genera normal.
- Memoria: hasta 6 regiones en caché.

## Resultado real de la exportación
70.435 chunks; 12.413 incompletos omitidos (los genera Minecraft); 0 ilegibles; 46.652 bloques de la ballena de bloques quitados
(caja X 105..340, Z -1355..-1105, Y >= 206); 64 bloques de comandos vaciados. `MapSim`: 35 comprobaciones, 0 fallos.

## Pausado en mundos de mapa (hasta adaptarlo)
Construcción del Santuario, tick de la barrera, bosque, nivelado y árbol de Lifaus, nidos/eventos del ecosistema y tick del Culto
(incluye sus encuentros). En mundos normales todo funciona como antes. Los comandos siguen registrados; los que dependen de esas
construcciones no darán resultado en un mundo de mapa.

## Limitaciones de la Etapa 1
- No se importan entidades (aldeanos, animales) ni puntos de interés.
- Los bloques de comandos quedan vacíos: los teletransportes originales no funcionan (usar `/zeromap tp`).
- En los bordes puede haber cortes de terreno.
- APIs sin verificar contra 1.21.11: `ChunkMap#readChunk`, campo `ChunkMap#level`, `DataFixTypes.CHUNK.updateToCurrentVersion`,
  `NbtIo.read(DataInput, NbtAccounter)`, `CompoundTag#getIntOr`.
- Hay construcciones de terceros sin licencia visible: **uso privado**, no distribuir el jar.

## Etapas siguientes
2. Santuario y barrera (tumba + aldea; centro aprox. -292,-1159, radio ~210) y protección de zonas.
3. Gran Árbol del mapa como árbol del encuentro (centro aprox. 145,-1285), incluida la caída.
4. Nidos de Mabeasts y retiro de construcciones antiguas ("Atalaya" sin identificar).
5. Culto de la Bruja, migración explícita de mundos existentes.
