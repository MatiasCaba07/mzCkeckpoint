# Auditoría para el Arco 1: «El comienzo de una nueva vida»

Commit revisado: `0bdb9ee` (26-12-2026).
**Método: solo lectura de código.** No se compiló, no se ejecutaron pruebas ni se abrió el juego. «Existe» significa que el código está; no que funcione.

Versiones confirmadas en el repo: Minecraft 1.21.11, Loader 0.17.3, Fabric API 0.141.1, Loom 1.14.10, Gradle 9.9.3, Java 21, mod 2.0.0.

## 1. Estado de los sistemas

### Existen y sirven de base
| Sistema | Dónde | Uso en el arco |
|---|---|---|
| Return by Death | `ZeroCheckpoint`, `Rewind`, `BlockJournal`, `cinematic/Rbd*` | Base obligatoria |
| Estado de jugador reversible | `Rewind.PLAYER_STATE` (`PlayerStateRegistry`) | Guardar el progreso de campaña |
| Estado propio de entidades | `RewindAware` | NPC y jefe |
| Aviso tras restaurar | `Rewind.addListener` | Estado del ataque y eventos |
| Memorias por jugador | `memory/MemoryService`, `MemoryBook` | Lo que el protagonista recuerda entre ciclos |
| Olor de la Bruja | `witch/ScentModel`, `MabeastRules` | Persecución: los Wolgarm ya detectan más lejos cuanto más olor |
| Maldición de Wolgarm | `mabeast/CurseService`, `CurseBook` | Base para las maldiciones; revierte con RbD |
| Cristales perimetrales | `crystal/*` | Equivalen en parte a las gemas de protección y barrera |
| Zonas protegidas | `ecosystem/EcoProtection`, `map/MapZones`, `MapGuard` | Proteger Valdoria |
| Cámara que dibuja al jugador real | `mixin/CameraCinematicMixin` | Requisito de la skin real |

### Parciales (hay que ampliarlos)
| Sistema | Qué hay | Qué falta |
|---|---|---|
| Diálogos | Echidna: nodos, frases, opciones, expresiones, gestos, voz, subtítulos, menú en el mundo | Está atado a Echidna y a una sola sesión (ver §2) |
| Enciclopedia | «Registro de Memorias» (`sanctuary/RegistryBook`, `SanctuaryScreen`), 8 capítulos, se abre en el atril del Santuario | Personajes, bestiario 3D, objetos, recetas, historia; animaciones |
| Cinemáticas | Jardín, Ballena (`SceneScript`) y un motor genérico nuevo (`direct/`, `DirectorClient`) | El motor genérico solo tiene una demo; no lo dispara el servidor |
| Jefe | Ballena Blanca, con barras propias (`HpBars`) y fases | Nada genérico para un segundo jefe |
| Decisiones | `divergence/` (aldeanos, animales, eco de muerte) | Decisiones de diálogo, preparación y confianza |

### No existen
Misiones, capítulos, confianza o afinidad, NPC de Valdoria, pueblo, rutinas, Lobo Gigante, maldición del protagonista como tal, música de pueblo y de jefe del arco.

## 2. Sistema de conversación de Echidna

| Pieza | Función | Reutilización |
|---|---|---|
| `EchidnaDialogue` (`Beat`, `Opt`, `Node`, `Ctx`) | Guion en Java puro | Sacar los records a un paquete común; `Ctx` es propio de Echidna |
| `CeremonyScript` | Máquina de estados pura | Separar el menú y las frases de la lógica de sentarse y servir té |
| `TeaCeremony` | Efectos en el servidor | Queda como está; es la puesta en escena de Echidna |
| `DialogueMenuPayload`, `DialogueMenuClient` | Opciones flotantes (máx. 16), mirar y clic derecho | El cliente envía siempre `/zerotea pick`; hay que parametrizarlo |
| `SubtitlePayload`, `SubtitleClient` | Subtítulos | Sirven; el color solo distingue Echidna / jugador |
| `EchidnaEntity` | Sincroniza `pose`, `expression`, `gesture`, `cup` | Patrón para los NPC |
| `EchidnaVoice`, `VoiceTimings` | Voz solo para quien conversa | Sirve cuando haya audios |

Límites actuales: **una sola conversación a la vez** (`TeaCeremony.active`) y sin control de distancia (en el Jardín no hacía falta). Con cinco NPC se necesita una sesión por jugador, una reserva por NPC y cierre al alejarse.

El servidor ya valida que la opción elegida esté en oferta y que la sesión sea del jugador. Conviene conservarlo.

## 3. Return by Death: lo que condiciona el diseño

1. **Los checkpoints viven en memoria.** Se borran al detener el servidor. Al volver a entrar se crea uno donde esté el jugador, aunque sea en pleno ataque.
2. **Autoguardado cada 60 s.** Puede guardar en medio del ataque o del jefe y dejar un punto sin salida. La regla de bucle (10 muertes en 3 min) tarda en sacarlo. Hace falta poder suspender el autoguardado y fijar puntos de capítulo; `save` hoy es privado.
3. **Las entidades vivas posteriores al checkpoint se borran** (radio de 128). Si Valdoria se genera después de un checkpoint, sus bloques podrían quedar (si se colocan sin diario) y sus NPC desaparecer. Hay que protegerlos en `Rewind` o recrearlos.
4. **Los archivos por jugador no se revierten.** Si «misión cobrada» se guarda ahí y el inventario retrocede, la recompensa se pierde. El progreso de campaña debe ir en `PLAYER_STATE` y además persistirse.
5. **Fuera del radio de 128 no se restauran entidades.** El ataque y la arena deben caber dentro.
6. **Multijugador: el diario de bloques es global.** Por el código, la muerte de un jugador revierte cambios de todos y descarta los segmentos más nuevos, incluidos los de otros. Tiempo y clima también retroceden para todos. El «progreso individual» de la Parte 20 es posible para misiones y diálogos, **no para el mundo**, sin rediseñar Return by Death.

## 4. Mabeasts

- Especies: Wolgarm (hostil, manadas, maldice), Wagpig (territorial), Rata de Alas Negras (según `MabeastRules`, no ataca). El Lobo Gigante sería nuevo.
- Los cristales activos frenan a las Mabeasts. Un pueblo bien protegido con ellos **anularía el ataque**: el guion necesita que fallen, que los sectores se rompan o que el jefe los atraviese.
- La protección de daño de los cristales cubre aldeanos vanilla (`AbstractVillager`), no NPC propios.
- La maldición actual se rompe al matar al lanzador y va causando daño. La del protagonista debe **persistir tras el jefe**: conviene que sea un estado aparte, sin tocar las reglas del Wolgarm.

## 5. Cambios previstos

**Modificar (cambios pequeños):** `ZeroCheckpoint` (suspender y fijar checkpoints), `Rewind` (proteger NPC), `DialogueMenuClient` y `DialogueMenuPayload` (comando y color), `TeaCeremony` (usar los tipos comunes), `RegistryBook` y `SanctuaryScreen` (capítulos nuevos), `fabric.mod.json`, idiomas.

**Nuevos paquetes propuestos:** `dialogue/`, `campaign/` (capítulos, misiones, confianza, persistencia), `village/` (plano, construcción, NPC, rutinas), `boss/wolf/`, `client/village/`.

**Recursos a crear:** 11 modelos y texturas de NPC (o una base humana común), modelo, textura y sonidos del lobo, estructuras del pueblo, música.

## 6. Riesgos

| Riesgo | Gravedad |
|---|---|
| Multijugador frente a reversión global (§3.6) | Alta |
| Autoguardado en el ataque o el jefe (§3.2) | Alta |
| NPC borrados por Return by Death (§3.3) | Alta |
| Pueblo generado sobre construcciones o zonas protegidas | Alta |
| Refactor de diálogos que rompa la ceremonia del té | Media: `tools/.../echidna/EchidnaSim` permite comprobarlo |
| Muchas APIs del repo marcadas como «UNVERIFIED» y sin probar en juego | Media: construir sobre ellas arrastra esa duda |
| `client/ClientPolicy` sin fuente (clase precompilada, ver `CLASES_PRECOMPILADAS.md`) | Media |

## 7. Estrategia de implementación (Etapa 2)

Cada paso debe compilar y probarse antes del siguiente (compila el autor).

1. Núcleo de diálogos extraído de Echidna, sin cambiar su comportamiento.
2. Campaña: estado, misiones y compatibilidad con Return by Death.
3. **Prueba vertical:** Alden, una conversación y una misión, muriendo y reiniciando el mundo.
4. Valdoria y los demás habitantes.
5. Capítulos I a III.
6. Gemas, ataque, Lobo Gigante.
7. Cinemáticas, enciclopedia, sonido.

## 8. Decisiones del autor y hallazgos posteriores

Decidido: Valdoria en el sistema de regiones; campaña para un jugador con multijugador desde el diseño; cristales como base de las gemas; ampliar el Registro. Diseño completo en `docs/arco1/`.

Hallazgos al revisar el generador y el Registro:

- El sistema de regiones solo se activa con el preset `mzcheckpoint:rezero_map`.
- Un grupo nuevo en un mundo existente queda «sin sitio», y `/rezero retry` lo colocaría sin mirar chunks ya generados ni construcciones.
- El planificador coloca por superficie: un grupo nuevo grande cambiaría los sitios de las demás regiones en mundos nuevos.
- En mundos de regiones `StructureService` está pausado: el atril del Registro probablemente no existe (no comprobado en juego).

Pendiente de aprobación: `docs/arco1/APROBACIONES_PENDIENTES.md`.

## 9. Notas de proyecto

- `CLAUDE.md` pide español latino neutro y dice que no hace falta ZIP de respaldo, al contrario que el megaprompt. El historial de git sirve de respaldo.
- `CAMBIOS.md` y `ESTADO_DEL_PROYECTO.md` ya existen: se amplían, no se reemplazan.
- `map/MapPlaces` no tiene Mathers; el preset de regiones sí.
