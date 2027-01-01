# Conflictos y dependencias

Archivos compartidos tocados por RPG-01: `fabric.mod.json` (2 entrypoints; `RpgService` va antes de `ZeroCheckpoint` a propósito), `lang/es_es.json`, `lang/en_us.json`, `campaign/ArcService.java` (`isCreating` pasa a público).

Interacciones a vigilar:
- UI-03: `BossBarSkinMixin` reemplaza el dibujo de las barras de jefe en modo RPG; los avisos de barra rápida (`overlay`) pasan a `ZeroNotices`.
- `RpgService` usa `ALLOW_DAMAGE`: esquiva y guardia podrían evitar daño de algún guion con menos de 1000 de daño.
- `RpgClient` y `DirectorClient` reemplazan los mismos elementos del HUD (se encadenan).
- La vida máxima usa el modificador `mzcheckpoint:rpg_vigor`.
- El fijado de hambre (17) anula efectos de comida y de hambre.
- `CameraCinematicMixin` es compartido: coordinar antes de CAM-01.

Git: RPG-01 se subió a `main` el 2027-01-01 por pedido del usuario, con `[skip ci]`. Sin compilar.

Otra sesión también sube a `main` (p. ej. `ea4c716`, `RbdService`): hacer `git fetch` antes de cada commit o push.
