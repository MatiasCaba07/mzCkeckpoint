# Return by Death: un jugador y multijugador

Implementado en `ZeroCheckpoint.java` (Etapa 2). **Sin compilar ni probar.**

| Al morir | 1 jugador (como antes) | 2 o más conectados |
|---|---|---|
| Posición | Último checkpoint | Último punto de regreso del jugador |
| Inventario y experiencia | Los del checkpoint | Los que tenía; no suelta nada |
| Vida, hambre, efectos | Los del checkpoint | Los de una reaparición normal |
| Bloques, cofres, criaturas, objetos | Retroceden | No cambian |
| Hora y clima | Retroceden | No cambian |
| Poderes y enfriamientos | Retroceden | No cambian |
| Maldiciones del jugador | Se deshacen las posteriores | Se quitan las posteriores |
| Eventos del mundo y Culto ligados a la restauración | Retroceden | No cambian |

- Cuando entra un segundo jugador se descarta el historial individual: restaurarlo desharía lo que haga el otro.
- Cuando vuelve a quedar uno solo se crea un checkpoint nuevo.
- En un bucle de muertes sin un punto más antiguo, en multijugador se reaparece en el punto normal de Minecraft, porque el peligro sigue ahí.
- En LAN o servidor cuenta cualquier jugador conectado, aunque esté lejos.

## Bloqueo de checkpoints
`CheckpointLock` impide crear o actualizar checkpoints (autoguardado, entrada al mundo y `/checkpoint`) y tampoco deja que un bucle de muertes borre el último. **Nada lo activa todavía**: lo usarán el ataque y el jefe.

## Para probar
1. Un jugador: morir funciona como antes.
2. LAN con dos: A coloca bloques, B muere. Los bloques siguen; B conserva el inventario y no hay objetos en el suelo.
3. Salir el segundo jugador y morir: vuelve el ciclo completo desde que quedó uno solo.
4. Morir con `keepInventory` en `true` y en `false`: no se duplica nada.
