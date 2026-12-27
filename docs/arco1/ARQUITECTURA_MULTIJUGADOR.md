# Multijugador

## Por qué hoy no es seguro
- El diario de bloques no distingue quién cambió qué. La restauración de A revierte lo de B y descarta los segmentos posteriores, incluido el punto de B.
- Entidades y objetos en 128 bloques se restauran aunque sean de otro.
- Hora y clima retroceden para todo el servidor.

**Esto afecta al mod actual, con o sin campaña.**

## Etapa A: modo seguro (primera versión)
Con 2 o más jugadores conectados: **no se revierte el mundo**. Al morir, el jugador vuelve a su punto y conserva sus recuerdos.

Cuidado con la duplicación: si se restaurara el inventario sin revertir el mundo, quedarían copias en cofres o en el suelo. En modo seguro **no se rebobina el inventario**: se conserva el actual y no se sueltan objetos.

- Los dos sistemas no se mezclan: el historial de bloques se descarta al pasar a modo seguro, y al volver a quedar solo se crea un punto nuevo.
- Campaña compartida por grupo, sin ciclos: si el grupo cae en el ataque o el jefe, se reinicia el evento y la campaña repara sus propios bloques.
- Es un cambio de comportamiento en servidores: **requiere tu aprobación**.

## Etapa B (posterior, no habilitar antes): ciclos de grupo
1. `CycleScope`: zona (la de Valdoria) + miembros que aceptaron compartir ciclo.
2. Un diario por alcance, filtrado por chunk; fuera de la zona nunca se revierte.
3. Historial de checkpoints del grupo, no por jugador.
4. Entidades: solo las de la zona. Hora y clima: no se revierten.
5. Si hay alguien ajeno en la zona, se usa el modo seguro.
6. Objetos que salieron de la zona: política de anti-duplicado antes de habilitar.
7. Muerte de un miembro = regresa todo el grupo, avisado al unirse.

Límite: redstone, fluidos o mecanismos que cruzan el borde quedan a medias. Requiere pruebas propias.

## Reparto
| Tema | Regla |
|---|---|
| Grupo | Invitar y aceptar; sin grupo, progreso propio |
| Progreso | Del grupo. Quien entra tarde sigue al grupo; al salir se lleva una copia |
| Diálogo | Una sesión por NPC; los demás ven subtítulos |
| Decisiones | Elige quien habla; las importantes piden confirmación del líder |
| Recompensas | Una por miembro y por recompensa |
| Recuerdos y enciclopedia | Individuales |
| Jefe | Uno por grupo; dos grupos no lo activan a la vez |
| Pueblo | Uno por mundo; su estado sigue al primer grupo que inicia el ataque |

Último punto: dos grupos en capítulos distintos comparten un mismo pueblo. Recomendado en la primera versión: **una campaña por mundo**.
