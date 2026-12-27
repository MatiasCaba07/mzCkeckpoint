# Arquitectura de campaña y persistencia

Nombres nuevos = propuesta.

| Paquete | Contenido | Puro (probable sin juego) |
|---|---|---|
| `dialogue/` | Guion, sesión, menú | Sí, salvo efectos |
| `campaign/` | Capítulos, misiones, confianza, grupo, códec | Sí el modelo |
| `village/` | Plano, NPC, rutinas, sectores | Plano y horarios |
| `attack/` | Oleadas | Máquina de estados |
| `boss/wolf/` | Jefe | Fases y patrones |
| `encyclopedia/` sobre `sanctuary/` | Entradas | Sí |

## Flujo
Eventos del juego → `CampaignService` (servidor) → modelo puro `CampaignState` → efectos y paquetes. El cliente nunca decide progreso.

## Tres clases de datos
| Dato | Retrocede con RbD | Dónde |
|---|---|---|
| Capítulo, misiones, objetivos, confianza, recompensas cobradas, decisiones, ataque, jefe, estado de la maldición, sectores | **Sí** | Estado de campaña; instantánea en `Rewind.PLAYER_STATE` |
| Fichas y documentos descubiertos, cinemáticas vistas, lo que el protagonista recuerda | **No** | Memoria del jugador / archivo de enciclopedia |
| Sitio de Valdoria, UUID de NPC, pueblo colocado | **No** | `rezero_regions.properties` y archivo de pueblo |

Archivos: `<mundo>/mzcheckpoint/campaign/<grupo>.zcq` y `encyclopedia/<uuid>.zce`; texto versionado, escritura atómica y cuarentena si está dañado, como `RealmStore`.

No se usan las banderas de `MemoryBook` para misiones: no retroceden y tienen tope de 200.

## Idempotencia
Cada recompensa tiene identificador; se marca y entrega en el mismo tick del servidor. Cerrar y reabrir un diálogo no repite acciones.

## Maldición del protagonista
Estado propio de campaña, aparte de `CurseBook` (que se rompe matando al lanzador). No causa daño por sí sola. Aumenta la distancia a la que los Wolgarm lo detectan y los hace priorizarlo en las escenas del arco. Persiste tras el jefe.

## Compatibilidad
Ningún comando ni sistema existente se elimina. Textos en español latino neutro.
