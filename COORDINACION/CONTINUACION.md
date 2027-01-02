# Continuación (2027-01-01, WORLD-01)

**Estado:** WORLD-01 implementado sobre `wip/ui-01`, **sin compilar, sin probar y sin commit**. Se entregó como `world-01.patch`.
**Primero:** aplicar el parche, compilar y corregir; después la prueba de `docs/world-01/WORLD-01-IMPLEMENTACION.md`.
**Ojo:** `main` tiene 6 commits que `wip/ui-01` no tiene (incluyen cambios en los dos archivos de idioma).
**Prompt para otra cuenta:** `docs/world-01/WORLD-01-CONTINUACION.md`.

---

## Nota anterior (histórica)

**Estado:** `main` tiene la etapa RPG 1 y UI-01 a UI-03. `wip/ui-01` tiene además CAM-01 (probada por el usuario) y GEO-01.
**Primero:** preguntar si CAM-01 pasa a `main`, y que el usuario decida la disposición del mundo: el canon consultado no fija direcciones ni distancias entre capital, Lifaus y Roswaal.
**Después:** WORLD-01 (generador propio y caminos), con `data/mzcheckpoint/regions/geografia.json`.
**No modificar:** Priestella, estructuras, guion de campaña ni la lógica de RBD. Otras sesiones también suben a `main`: `git fetch` antes de cada push.
**A revisar:** `client/rpg/`, `rpg/`, `client/QuestClient`, `DECISIONES.md` (punto 10, concepto visual).

## Prompt para otra cuenta

```
Trabajás en ZeroCheckpoint: repo https://github.com/MatiasCaba07/mzCkeckpoint (Fabric 1.21.11, Java 21).
No es un mod tradicional: es un videojuego nuevo, un RPG de acción de mundo semiabierto basado en Re:Zero.
Trabajá en la rama wip/ui-01. Antes de tocar nada leé CLAUDE.md y todo COORDINACION/ de ESA rama y mirá el git log.
El código del repo vale más que las notas.
main tiene la etapa 1 y UI-01 a UI-03, que ya probé: funcionó todo. wip/ui-01 tiene además la cámara de
tercera persona (CAM-01), que ya probé, y el registro geográfico. Si te paso errores de compilación, corregilos primero.
Seguí con WORLD-01 (ver COORDINACION/TAREAS.md).
Actualizá COORDINACION/ a medida que avanzás. Podés commitear y pushear avances a wip/ui-01 con [skip ci];
no toques main sin que te lo pida. No compiles, no ejecutes Gradle, pruebas ni CI, no abras Minecraft.
Respondeme en español.
```
