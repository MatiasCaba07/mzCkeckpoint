# OPTIMIZACION_RECURSOS.md (2026-12-06)

**No se ejecutó `gradlew clean build` (no hay red para descargar Gradle) y no hay JAR; nada se probó dentro de Minecraft.** Las cifras son de los archivos de `src/main/resources` (lo que va al JAR) y de las carpetas de referencia. Respaldo previo: `BACKUP_ZeroCheckpoint_antes_de_optimizar.zip`.

## Antes y después (bytes; "comprimido" = deflate nivel 9, como en un JAR)
| Categoría | Antes | Después | Comprimido antes → después |
|---|---|---|---|
| Sonidos Echidna (58 OGG) | 3.888.848 | 3.064.568 | 3.848.748 → 3.026.839 |
| Sonidos Mabeast (70 OGG) | 838.655 | 838.655 | sin cambios |
| Otros sonidos (4 OGG) | 378.381 | 378.381 | sin cambios |
| Texturas PNG (82) | 296.575 | 281.984 | 246.108 → 229.814 |
| JSON (284) | 154.176 | 154.176 | sin cambios |
| Otros | 45.826 | 45.826 | sin cambios |
| **Recursos del JAR** | **5.602.461** | **4.763.590** | **5.343.087 → 4.504.884** |
| `reference/` y `previews/` (23 PNG, fuera del JAR) | 5.165.974 | 4.545.808 | (no van al JAR) |

**Ahorro:** recursos del JAR −838.871 B (−0,80 MiB, **−15,0 %**; −15,7 % comprimido). Con `reference`/`previews`: **−1.459.037 B (−1,39 MiB)** en total. El JAR final (clases + recursos) no se midió: no se pudo compilar.

## Qué se hizo
- **PNG (lossless):** recompresión con optimización máxima de 56 de 82 PNG del mod y 23 de las carpetas de referencia. Cada archivo se reabrió y se verificó **idéntico píxel a píxel** (modo, tamaño y RGBA) antes de reemplazar; solo se reemplazó si pesaba menos. No se redujeron dimensiones: los de la Ballena (2048×2048) ya pesan ~35 KB y reducirlos cambiaría la densidad del UV. Sin animaciones (`.mcmeta`) en el proyecto.
- **Echidna (OGG → OGG, libvorbis calidad 4, mismo 44,1 kHz mono):** 57 de 58 reemplazados (ceremony y future, incluidas las voces reservadas). Se aceptó cada uno solo si pesaba al menos 5 % menos, la duración difería ≤ 30 ms y la relación señal/error era ≥ 15 dB. Resultado: SNR mínima 15,4 dB, mediana 18,8 dB, diferencia máxima de duración 21,8 ms. `greet_return_01.ogg` quedó **sin tocar** (14,4 dB). Mismos nombres y rutas; `sounds.json` sigue resolviendo sus 92 entradas (0 faltantes). Los 132 OGG se decodifican con ffmpeg sin mensajes. **Incidencia corregida:** la primera pasada dejó 11 archivos con avisos de marcas de tiempo al final del flujo (`non monotonically increasing dts`); se rehicieron pasando por WAV intermedio (mismo q4) y quedaron limpios; se volvieron a medir SNR y duración.
- **Limitación importante:** son OGG recomprimidos (pérdida de segunda generación). **No se escucharon**: el SNR no mide calidad percibida. Escuchá unas líneas de Echidna antes de aceptar; si alguna molesta, el original está en el respaldo y en `voces_originales/` (MP3).

## Qué NO se tocó y por qué
- **Mabeast y sonidos del resto:** audio sintetizado y de efectos, ahorro posible ~0,2 MB y mayor riesgo audible; además sus sintetizadores no están en `tools/audio`, así que no se regenerarían.
- **WAV:** no hay WAV en el mod. Los `demos/*.wav` (9,6 MB) son la mezcla sin pérdida de los demos; convertirlos los degrada: se dejaron (decidí no convertirlos sin tu confirmación).
- **JSON:** minificar ahorra ~0 en el JAR (ya comprime 154 → 68 KB) y deja los archivos ilegibles para las próximas etapas.
- **Modelos, partículas, texturas de la Ballena, recursos Echidna futuros:** intactos. Formatos: Minecraft solo admite PNG para texturas y OGG Vorbis para sonidos; no se convirtió nada a otro formato.
