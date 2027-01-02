# Tareas

| ID | Tarea | Estado | Archivos principales | Depende de |
|---|---|---|---|---|
| RPG-01 | Núcleo RPG, sin supervivencia, combate, progresión, HUD, menú | VERIFICADA POR EL USUARIO | `rpg/`, `client/rpg/` | — |
| RPG-02 | Compilar y corregir errores de RPG-01 | VERIFICADA POR EL USUARIO | los de RPG-01 | usuario |
| UI-01 | Inventario y equipamiento propios | VERIFICADA POR EL USUARIO (rama `wip/ui-01`) | `client/rpg/`, `rpg/` | — |
| CAM-01 | Cámara de tercera persona | VERIFICADA POR EL USUARIO (rama `wip/ui-01`) | `mixin/CameraCinematicMixin`, `QuestClient` (marcador asume primera persona) | RPG-02 |
| ANIM-01 | Animaciones del jugador en combate | PENDIENTE | `client/rpg/` | RPG-02 |
| GEO-01 | Investigar geografía canónica y crear registro con nivel de certeza | HECHA, CON HUECOS (`regions/geografia.json`) | `data/mzcheckpoint/regions/` | — |
| WORLD-01 | Generador propio y caminos para mundos nuevos | IMPLEMENTADA, SIN COMPILAR NI PROBAR (`docs/world-01/`) | `worldgen/` | GEO-01 |
| ECO-01 | Comerciantes, herreros y experiencia por misiones | PENDIENTE | `npc/` | RPG-02 |
| UI-02 | Estilo común `ZeroUi` en HUD, inventario, personaje, misiones y menú | VERIFICADA POR EL USUARIO (rama `wip/ui-01`) | `client/rpg/ZeroUi` | UI-01 |
| UI-03 | Pausa, muerte (RBD), opciones, carga, diálogos, enciclopedia, jefes, avisos | VERIFICADA POR EL USUARIO (rama `wip/ui-01`) | `client/rpg/Zero*`, `SubtitleClient`, `DialogueMenuClient`, `client/encyclopedia/`, `mixin/BossBarSkinMixin` | UI-02 |
| UI-04 | Mapa y minimapa, tienda, árbol de habilidades, maná | PENDIENTE | — | GEO-01, ECO-01 |
