# Return by Death y la campaña

## Comportamiento actual (leído)
Checkpoints en memoria (10 por jugador), autoguardado cada 60 s, `/checkpoint` en cualquier momento, diario de bloques global, entidades restauradas en 128 bloques, tiempo y clima del mundo. Tras 10 muertes en 3 min retrocede un checkpoint más. En hardcore no hay cinemática de regreso.

## Problemas y soluciones
| Problema | Solución propuesta |
|---|---|
| Autoguardado en pleno ataque | API en `ZeroCheckpoint`: `suspenderAutoguardado(jugador, motivo)` y `fijarPunto(jugador)`. Ataque y jefe fijan un punto antes de empezar. |
| `/checkpoint` durante el jefe | Rechazarlo con un mensaje (cambia un comando: **requiere tu aprobación**). |
| NPC posteriores al checkpoint se borran | `village_npc` entra en la lista protegida de `Rewind`; su estado lo gobierna la campaña. |
| Jefe y refuerzos | No protegidos: se restauran o eliminan como cualquier entidad; el jefe implementa `RewindAware`. |
| Progreso que no retrocede | Participante `campaign` en `PLAYER_STATE`. |
| Reinicio del servidor | Los checkpoints se pierden. La campaña reinicia el evento en curso desde su comienzo y repara solo los bloques que ella misma anotó (cristales, barricadas, con su estado previo). |
| Conversación o cinemática abierta | Se cierran al morir y al restaurar (`Rewind.addListener`). |
| Cristales rotos | Si se rompen con `setBlock`, el diario los revierte y el registro de perímetros los vuelve a leer. |
| Ataque fuera del radio de 128 | Arena, sectores y puntos de aparición dentro. |

La generación del pueblo se escribe durante el worldgen. Las reparaciones posteriores van con `BlockJournal.unrecorded`; los daños del ataque **sí** se registran.

## Primera muerte
Punto fijado antes del encuentro → muerte → cinemática de RbD → al volver, frase del protagonista y opción de evitar la zona. No se explica el mecanismo.

## Comprobaciones
Morir en cada fase; morir 10 veces seguidas; morir con una recompensa recién cobrada; salir y entrar en mitad del ataque; comprobar que no hay NPC duplicados ni ausentes.
