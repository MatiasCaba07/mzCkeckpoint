# AUDITORIA_LIMPIEZA.md (2026-12-06)

**Resultado: no se eliminó ningún archivo.** Ningún candidato cumple "obsolescencia demostrada"; todo lo grande está protegido o es dudoso, y las reglas dicen conservar ante la duda.

## Qué se midió
- Proyecto: 31 MB. `src` 8,8 MB (JAR = clases + `src/main/resources`: 6,7 MB de `assets`, sobre todo sonidos, 260 KB de `data`). Fuera del JAR: `demos` 10 MB, `voces_originales` 5,4 MB, `reference` 3,1 MB, `previews` 2 MB, `tools` 0,66 MB.
- 509 recursos: se buscó cada nombre/ruta en todo el código y los JSON. Sin referencia por nombre: 6, todos en uso por mecanismos implícitos (`lang/es_es.json`, `lang/en_us.json`, `fabric.mod.json`, el tag `shovel.json`) o reservados (**`leviathan_dying.png`, `leviathan_bloody.png`**: fases futuras de la Ballena).
- Duplicados exactos (MD5) en recursos: ninguno.
- 185 clases Java: una sin referencias, `echidna/EchidnaLayout` (127 líneas): Echidna, se conserva.
- Sin cachés, `.pyc`, `.bak`, `.tmp`, JAR sueltos (solo `gradle-wrapper.jar`, necesario).
- Código del importador de chunks: ya se eliminó en la Etapa 2A (MapPack, MapSource, ChunkMapRezeroMixin, exportador, 310 MB de recursos).

## Lista de candidatos y de conservación
| Archivo | Decisión | Motivo |
|---|---|---|
| `demos/*.wav` (9,6 MB) | **CONSERVAR (dudoso)** | Duplican los `.mp3`, pero son la mezcla sin pérdida, y `tools/audio` no contiene los sintetizadores (`mabeast_synth*.py`) que cita `AUDIO_MABEASTS.md`: no se podrían regenerar. Si confirmás que no los necesitás, ahorran 9,6 MB del ZIP (no del JAR). |
| `demos/*.mp3`, `*_indice.txt` | CONSERVAR | Referenciados por la documentación. |
| `voces_originales/` | CONSERVAR | Sonidos originales (protegidos). |
| `previews/` | CONSERVAR (dudoso) | Los generan `tools/art/preview_*.py` y los cita `LEVIATAN_PROGRESS.md`; son referencia de la Ballena y Lifaus. |
| `reference/echidna/` | CONSERVAR | Citado desde el código y es referencia de Echidna. |
| `tools/org/joml/Vector4f.java` | CONSERVAR | Apoyo a las herramientas. |
| `src/.../leviathan_*` y sonidos `echidna/future` | CONSERVAR | Reservados para etapas futuras. |
| Documentación `.md` | CONSERVAR | Explican sistemas actuales o futuros. |

## Tamaños
Antes = después. ZIP del proyecto sin cambios de contenido (salvo estos dos documentos). **JAR: no se pudo compilar** (`gradlew` no puede descargar Gradle sin red), así que no hay JAR ni comparación de tamaños; no se afirma reducción alguna. Para reducir el JAR de forma real habría que tocar sonidos o texturas, que están protegidos.
