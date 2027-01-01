# Continuación (2027-01-01, después de UI-03)

**Estado:** `main` tiene la etapa RPG 1. La rama `wip/ui-01` tiene además UI-01, UI-02 y UI-03. El usuario informó el 2027-01-01 que lo probó y funcionó todo.
**Primero:** integrar `wip/ui-01` en `main` solo si el usuario lo pide.
**Después:** CAM-01 y GEO-01.
**No modificar:** Priestella, estructuras, guion de campaña ni la lógica de RBD. Otras sesiones también suben a `main`: `git fetch` antes de cada push.
**A revisar:** `client/rpg/`, `rpg/`, `client/QuestClient`, `DECISIONES.md` (punto 10, concepto visual).

## Prompt para otra cuenta

```
Trabajás en ZeroCheckpoint: repo https://github.com/MatiasCaba07/mzCkeckpoint (Fabric 1.21.11, Java 21).
No es un mod tradicional: es un videojuego nuevo, un RPG de acción de mundo semiabierto basado en Re:Zero.
Trabajá en la rama wip/ui-01. Antes de tocar nada leé CLAUDE.md y todo COORDINACION/ de ESA rama y mirá el git log.
El código del repo vale más que las notas.
main tiene la etapa 1 y la probé: funcionó todo. wip/ui-01 tiene además el inventario propio, el nuevo estilo de
interfaz y UI-03, que ya probé: funcionó todo. Si te paso errores de compilación, corregilos primero.
Seguí con CAM-01 y GEO-01 (ver COORDINACION/TAREAS.md).
Actualizá COORDINACION/ a medida que avanzás. Podés commitear y pushear avances a wip/ui-01 con [skip ci];
no toques main sin que te lo pida. No compiles, no ejecutes Gradle, pruebas ni CI, no abras Minecraft.
Respondeme en español.
```
