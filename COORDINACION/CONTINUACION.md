# Continuación (2027-01-01, después de UI-03)

**Estado:** `main` tiene la etapa RPG 1 y UI-01 a UI-03, probadas por el usuario (integradas el 2027-01-01). La rama `wip/ui-01` tiene además CAM-01, SIN COMPILAR NI PROBAR.
**Primero:** que el usuario compile `wip/ui-01` y corregir lo que falle.
**A probar (CAM-01):** paredes y techos bajos, cambio de hombro (B), F5, combate y esquiva, marcador de misión, menú de diálogo, monturas, Return by Death, cinemáticas.
**Después:** GEO-01.
**No modificar:** Priestella, estructuras, guion de campaña ni la lógica de RBD. Otras sesiones también suben a `main`: `git fetch` antes de cada push.
**A revisar:** `client/rpg/`, `rpg/`, `client/QuestClient`, `DECISIONES.md` (punto 10, concepto visual).

## Prompt para otra cuenta

```
Trabajás en ZeroCheckpoint: repo https://github.com/MatiasCaba07/mzCkeckpoint (Fabric 1.21.11, Java 21).
No es un mod tradicional: es un videojuego nuevo, un RPG de acción de mundo semiabierto basado en Re:Zero.
Trabajá en la rama wip/ui-01. Antes de tocar nada leé CLAUDE.md y todo COORDINACION/ de ESA rama y mirá el git log.
El código del repo vale más que las notas.
main tiene la etapa 1 y UI-01 a UI-03, que ya probé: funcionó todo. wip/ui-01 tiene además la cámara de
tercera persona (CAM-01), sin compilar ni probar. Si te paso errores de compilación, corregilos primero.
Seguí con GEO-01 (ver COORDINACION/TAREAS.md).
Actualizá COORDINACION/ a medida que avanzás. Podés commitear y pushear avances a wip/ui-01 con [skip ci];
no toques main sin que te lo pida. No compiles, no ejecutes Gradle, pruebas ni CI, no abras Minecraft.
Respondeme en español.
```
