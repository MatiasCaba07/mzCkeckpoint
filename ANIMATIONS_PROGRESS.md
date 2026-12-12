# Progreso de animaciones

| Secuencia | Código | Compila (CI) | Pruebas de lógica | Visto en el juego |
|---|---|---|---|---|
| Return by Death (3 niveles) | listo, corregido 11-dic | sí | RbdSim 38/0 | versión anterior; falta la nueva |
| Entrada al Jardín (rediseño "El pecho se hunde") | escrita | sin compilar aún | GardenEntrySim 32/0 | **no** |
| Salida del Jardín (rediseño "El precio saldado") | escrita | sin compilar aún | GardenExitSim 19/0 | **no** |

## Pruebas manuales pendientes
1. Muerte normal: dura poco, vuelve al checkpoint, inventario y mundo correctos, cámara y HUD restaurados.
2. Primera muerte tras 5 min: mano, latidos y recuerdos; el color se va; sin imagen estirada.
3. Bucle (10 muertes en 3 min): tres manos, recuerdos al revés, retrocede un checkpoint.
4. Muerte por caída, ahogo, fuego y enemigo.
5. ESC durante la muerte y después de reaparecer: devuelve el control.
6. Morir junto a un mob: sin daño mientras no hay control; después sí.
7. `doImmediateRespawn true`; morir en otra dimensión; desconectarse a mitad.
8. Con y sin Respawn Recap: no debe verse ni sonar su repetición.
9. Entrada: revelación sin atravesar bloques, Echidna visible, saludo al final.
10. Salida con silla y con comando; quedarse en la sala no debe reactivarla; salir y volver a entrar sí.
11. Multijugador: dos jugadores entrando, saliendo y muriendo a la vez.
12. Volumen y carácter de los 12 sonidos nuevos.
