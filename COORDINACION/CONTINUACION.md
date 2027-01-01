# Continuación (2027-01-01 17:08)

**Estado:** `main` tiene la etapa RPG 1, verificada por el usuario. La rama `wip/ui-01` tiene además UI-01 (inventario propio) y UI-02 (estilo `ZeroUi`), SIN COMPILAR NI PROBAR.
**Primero:** que el usuario compile `wip/ui-01` y corregir lo que falle. Si anda y lo pide, integrar en `main`.
**Después:** UI-03 (pausa, muerte, opciones, carga, diálogos, enciclopedia, jefes, avisos). Luego CAM-01 y GEO-01.
**No modificar:** Priestella, estructuras, guion de campaña ni la lógica de RBD. Otras sesiones también suben a `main`: `git fetch` antes de cada push.
**A revisar:** `client/rpg/`, `rpg/`, `client/QuestClient`, `DECISIONES.md` (punto 10, concepto visual).

## Prompt para otra cuenta

```
Trabajás en ZeroCheckpoint: repo https://github.com/MatiasCaba07/mzCkeckpoint (Fabric 1.21.11, Java 21).
No es un mod tradicional: es un videojuego nuevo, un RPG de acción de mundo semiabierto basado en Re:Zero.
Trabajá en la rama wip/ui-01. Antes de tocar nada leé CLAUDE.md y todo COORDINACION/ de ESA rama y mirá el git log.
El código del repo vale más que las notas.
main tiene la etapa 1 y la probé: funcionó todo. wip/ui-01 tiene además el inventario propio y el nuevo estilo de
interfaz, sin compilar ni probar. Si te paso errores de compilación, corregilos primero.
Después seguí con UI-03 (pausa, muerte con Return by Death, opciones, carga, diálogos, enciclopedia, jefes y avisos)
con el mismo estilo (client/rpg/ZeroUi) y distribución propia en cada pantalla. Te puedo pasar la imagen del concepto.
Actualizá COORDINACION/ a medida que avanzás. Podés commitear y pushear avances a wip/ui-01 con [skip ci];
no toques main sin que te lo pida. No compiles, no ejecutes Gradle, pruebas ni CI, no abras Minecraft.
Respondeme en español.
```
