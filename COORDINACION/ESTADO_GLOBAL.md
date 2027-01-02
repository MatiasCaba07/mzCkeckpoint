# Estado global (2027-01-01)

Objetivo: ver `DECISIONES.md`. Historial previo detallado: `ESTADO_DEL_PROYECTO.md` y `CAMBIOS.md`.

## WORLD-01 (2027-01-01): SIN COMPILAR NI PROBAR
Preset nuevo «Lugunica» con terreno, caminos y construcciones fijas (`worldgen/atlas/`, `data/mzcheckpoint/atlas/`). Ver `docs/world-01/`.

## Arquitectura
Un entrypoint `ModInitializer` por sistema (`fabric.mod.json`), todo el código en `src/main/java` (cliente en `client/`). Persistencia en `<mundo>/mzcheckpoint/*.properties` con `campaign/ArcFiles`. Estado de jugador que RBD devuelve: `Rewind.PLAYER_STATE`. Cámara de escenas: `client/direct/DirectorClient`.

## Etapa RPG 1: el usuario informó el 2027-01-01 que funcionó todo
- `rpg/`: modo RPG por mundo (mundos nuevos sí; existentes con `/zerorpg activar`).
- Sin hambre; no se rompen bloques vanilla (salvo vegetación instantánea) ni se colocan.
- Combate: esquiva, guardia, ataque pesado, resistencia, combo.
- Progresión: rango, 3 atributos, 4 habilidades; vuelve con RBD.
- HUD propio, pantalla de personaje, menú principal propio.

## Pendiente
- UI-01 (rama `wip/ui-01`, verificado por el usuario): inventario propio sin cuadrícula de fabricación. Faltan estadísticas por objeto, comerciantes y herreros.
- La mesa de fabricación sigue usable (dos recetas del mod dependen de ella: cristal y colgante).
- Cámara en tercera persona propia, locomoción y animaciones del jugador; animaciones de esquiva/guardia/golpe pesado.
- UI-03 (rama `wip/ui-01`, verificado por el usuario): pausa, muerte, opciones, carga, caja de diálogo, avisos, barra de jefe común.
- Mapa, diálogos con cámara y retrato.
- Mundo: sustituir generación vanilla, caminos, registro geográfico canónico (hay base en `data/mzcheckpoint/regions/regions.json`), investigación de mapas. No empezado en esta etapa.
- Visuales (terreno, cielo, iluminación), música, rutinas de NPC, decisiones y consecuencias.
- Experiencia por misiones (hoy solo por enemigos).

## Problemas conocidos
- `tools/verificar_proyecto.py` daba 1 fallo antes de estos cambios: sonidos `CHARGE_ROAR` y `HOWL` sin usar.
- `tools/run_pure_tests.py` declara 3 simulaciones que ya fallaban.
