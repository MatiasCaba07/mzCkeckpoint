# Cinemáticas

Base: el motor `direct/` (`Sequence`, `Shot`) y `client/direct/DirectorClient`, que ya permite saltar, esquiva paredes y devuelve el control. Hoy solo tiene una demo: falta un paquete servidor → cliente que inicie una escena por identificador, y comprobar en juego que se ve el modelo del jugador (`DirectorCameraMixin` fuerza la cámara separada para eso).

| # | Escena | Duración | Planos |
|---|---|---|---|
| 1 | Despertar | 40 s | Negro y sonidos; voz; suelo; acercamiento; abre los ojos: «¿...Dónde estoy?» |
| 2 | Primera muerte | — | Cinemática de RbD existente + frase al volver |
| 3 | Llegada | 15 s | Del sendero al pueblo |
| 4 | Posada | 20 s | Recorrido por la mesa |
| 5 | Maldición | 15 s | Muestra, cara de Liria, mano |
| 6 | Silueta | 8 s | Ojos entre árboles; desaparece |
| 7 | Inicio del ataque | 12 s | Gemas, torre, puertas |
| 8 | El Lobo | 12 s | De las patas a los ojos |
| 9 | Cambio de fase | 3 s | Sin quitar la cámara en grupo |
| 10 | Victoria | 20 s | Caída, silencio, vecinos |
| 11 | Maelis | diálogo | Conversación con planos |
| 12 | Partida | 30 s | Camino, viento, símbolo, negro, «ARCO 1 COMPLETADO / El comienzo de una nueva vida» |

## Reglas
- El servidor decide cuándo empieza; el cliente solo la reproduce y confirma el fin, con plazo máximo.
- Daño bloqueado mientras dura (mismo principio que el escudo de `RbdService`), con límite de tiempo.
- Desconexión, muerte o restauración la cortan y devuelven el control.
- «Vista» se guarda como memoria persistente: tras retroceder no se repite completa.
- En grupo: participan los miembros a 48 bloques; cada uno puede saltarla; el resto no queda bloqueado.
- Sin mod en el cliente: se aplica el resultado y se muestran subtítulos.
