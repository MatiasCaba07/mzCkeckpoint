# Informe del rework de sistemas (M1-M4, M6 parte 1) — 12-dic-2026

Rama `feature/worldgen-regiones`. Sin JARs (los compila el usuario: `./gradlew clean build`, ver `COMPILAR_EN_PC.md`). **Nada de esto está probado en Minecraft.**

## Arquitectura
Cada sistema separa **lógica pura** (sin Minecraft, probada offline) de **servicio** (Fabric/servidor) y **cliente** (render/audio):
| Módulo | Lógica pura | Servicio | Cliente |
|---|---|---|---|
| M1 Olor | `ScentModel`, `ShadowVeil` | `WitchService`, `ScentConfig` | `WitchClient` (sombra) |
| M2 Manifestaciones | `PresenceModel` | `WitchService.handRises`, `ShadowFigure`, `WitchEntities` | `WitchClient.renderHand`, `ShadowFigureModel/Renderer` |
| M3 Mabestias | `CurseBook`, `MabeastRules` | `CurseService`, `Rewind`(+`RewindAware`), `PackHunt` | `MabeastModel`, `MabeastEyesLayer` |
| M4 Eventos | `WorldEventBook` | `WorldEventService` | — (usa M2/M3) |
| M6 Audio | `WitchAudioMix` | `WitchSounds` | `WitchAudio` |
Integración: el olor (M1) alimenta a M2, M3, M4 y M6; el director M4 dispara las sombras M2 y las manadas M3; M3 y M4 avisan a **Return by Death** vía `Rewind.addListener`; los cristales se respetan en todo punto de aparición.
Persistencia (todo en `<mundo>/mzcheckpoint/`, formatos tolerantes a líneas ilegibles): `witch.properties`, `curses.zwc`, `events.zwe`; olor en el libro de memorias (compatible hacia atrás: `w` + `w2`).
Multijugador: estado por jugador; las sombras y sus sonidos solo llegan a su dueño.
Rendimiento: comprobaciones cada 10 s por jugador; sin entidades permanentes; capas de audio detenidas cuando son inaudibles.

## Pruebas (offline, `python3 tools/run_pure_tests.py Sim`)
ScentSim 48, WitchSim 25, PresenceSim 13, WitchAudioSim 12, CurseSim 26, MabeastSim/PackSim (ya existentes, actualizada la primera), WorldEventSim 39, MemorySim 166: todas en verde. Fallos conocidos, no míos: LifausPlainsSim, FinaleSim, SceneSim (heredados) y **RbdSim** (otra instancia; hace fallar el job `build` antes de compilar, no tocado por instrucción). Compilación: workflow temporal `compile-check` (`compileJava`) en verde con estos cambios. **No hay pruebas automáticas de render, audio ni comportamiento en el juego.**

## Pruebas manuales
`PENDIENTES_DE_PRUEBA_EN_MINECRAFT.md`, puntos 14-26 (cómo probar: comandos `/zerowitch`, `/zeroevento`, `/zerocurse`, `/zerosombra`, `/zerosonido`).

## Qué es canon y qué adaptación
Detalle por tabla en `OLOR_DE_LA_BRUJA.md`, `MABEASTS_M3.md`, `MANIFESTACIONES_M2.md`, `EVENTOS_M4.md`, `AUDIO_M6.md`. Canon: el miasma que perciben las mabestias, la maldición del Wolgarm ligada al lanzador, los ojos rojos, la mano negra al revelar el Retorno por Muerte (solo como referencia, sin castigo). Todo lo demás (vida media del olor fresco, presagios, rata vigía, siluetas, sonidos) es **adaptación marcada**.

## Pendiente
- Tabú del Retorno por Muerte: espera aprobación de `OLOR_DE_LA_BRUJA.md` §6.
- M6: ambiente del bosque y equilibrio de mabestias (necesita escucha en juego).
- M5 (recuerdos cinemáticos): requiere coordinar con la instancia de cinemáticas (`MemoryFrameRecorder`, `RbdSim`).
- M3 opcional: población lejana abstracta, día/noche y caza de animales.
- Quitar el workflow temporal `compile-check` cuando ya no haga falta.
- Confirmar permiso de los autores del mapa antes de distribuir.
