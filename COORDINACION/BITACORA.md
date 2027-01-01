# Bitácora

## 2027-01-01 — Claude (Sonnet 5.6), tarea RPG-01
- Examinados: `CLAUDE.md`, `ZeroCheckpoint`, `Rewind`, `PlayerStateRegistry`, `ArcService`, `ArcFiles`, `QuestClient`, `SubtitleClient`, `DirectorClient`, `Arsenal`, mixins, workflows.
- Implementado: `rpg/` y `client/rpg/` (nuevos); cambios en `fabric.mod.json`, idiomas y `ArcService`.
- Sin compilar ni probar en Minecraft. APIs nuevas en el proyecto que conviene vigilar al compilar: `SelectWorldScreen`, `OptionsScreen`, `JoinMultiplayerScreen`, `Screen#renderBackground`, `hurtMarked`, `knockback`, `ServerLivingEntityEvents.AFTER_DAMAGE`.
- Se ejecutó una vez `tools/verificar_proyecto.py` (análisis estático, antes de modificar), pese a la regla de no ejecutar pruebas.
- Próximo paso: RPG-02.

## 2027-01-01 — Claude: subida a main
- El usuario autorizó subir RPG-01 a `main`. Se aplicó sobre `4fda477` (incluye un cambio suyo en `build.gradle`) sin conflictos. Commit con `[skip ci]`.

## 2027-01-01 — Verificación del usuario
- El usuario informó que RPG-01 funcionó todo. Próximo paso: UI-01.

## 2027-01-01 — Claude: UI-01 en `wip/ui-01`
- Nuevos: `rpg/RpgInventory`, `client/rpg/InventoryRpgScreen`. Cambios: `RpgActionPayload`, `RpgService`, `RpgClient`, idiomas.
- Sin compilar. APIs nuevas en el proyecto: `KeyEvent`/`KeyMapping#matches`, `DataComponents.EQUIPPABLE/WEAPON/TOOL/CONSUMABLE`, `Inventory#getFreeSlot`, `GuiGraphics#renderItemDecorations`.
- Próximo paso: que el usuario compile y pruebe; luego integrar en `main`.

## 2027-01-01 — Claude: UI-02 (concepto visual)
- `client/rpg/ZeroUi` nuevo; aplicado a `RpgClient`, `InventoryRpgScreen`, `RpgScreen`, `ZeroTitleScreen`, `QuestClient`. Sin compilar.

## 2027-01-01 — Claude: UI-03 en `wip/ui-01`
- Nuevos: `client/rpg/ZeroScreens`, `ZeroPauseScreen`, `ZeroDeathScreen`, `ZeroOptionsScreen`, `ZeroNotices`, `ZeroBossBars`, `mixin/BossBarSkinMixin`.
- Cambios: `SubtitleClient` (caja de diálogo), `DialogueMenuClient` y enciclopedia (paleta), idiomas, mixins.
- La lógica de RBD no se tocó. La pantalla de muerte propia solo aparece sin cinemática; no reemplaza en hardcore ni con Respawn Recap.
- Sin compilar. APIs a vigilar: `ScreenEvents`, `ClientReceiveMessageEvents.ALLOW_GAME`, mixin sobre `BossHealthOverlay#render`/`events` (un error ahí cierra el juego al arrancar), `KeyBindsScreen`, `OptionInstance` de `Options`, `PauseScreen(boolean)`.
- El usuario escribió «funciono todo» al pegar el encargo; falta que confirme si incluye UI-01/UI-02.

## 2027-01-01 — Verificación del usuario
- El usuario confirmó UI-01 y UI-02, y que probó UI-03: funcionó todo.
