# Instalar y probar "RezeroMap (regiones)"

## Instalar
1. Minecraft 1.21.11, Java 21, Fabric Loader 0.17.3 o superior, Fabric API para 1.21.11.
2. Hacé una copia de tus mundos.
3. En `mods`, quitá el `mzcheckpoint` anterior y poné `mzcheckpoint-2.0.0.jar` (no el `-sources`).
4. Crear mundo nuevo > pestaña Mundo > Tipo de mundo > **RezeroMap (regiones)**. Activá los trucos.
   La primera creación puede tardar varios minutos: se buscan los sitios una sola vez.

## Comandos (en un jugador, u operador en servidor)
- `/rezero list`: destinos, coordenadas y estado.
- `/rezero info <destino>`
- `/rezero tp help`
- `/rezero tp <destino>`: lugunica, augria, port_bloodsand, elven_city, mathers, sanctuary, great_tree, snow_forest, pleiades.
  El primer viaje genera los chunks y puede congelar el juego un rato. La construcción empieza 24 bloques al este.

## Qué revisar a mano (nada de esto está probado en el juego)
- [ ] Crear el mundo, entrar, salir y volver a entrar sin errores; inventario y posición se conservan.
- [ ] Un mundo anterior tuyo (en copia) entra sin "Datos del jugador no válidos".
- [ ] `/rezero tp` a los 8 destinos: llegada segura, sin caídas ni quedar dentro de bloques.
- [ ] Cada construcción: cortes de terreno, bordes, agua, caminos de Augria.
- [ ] Mansión de Roswaal visible y montaña sin huecos; montaña y acantilado del templo completos.
- [ ] Sin árboles ni cerros atravesando edificios; sin agua flotando ni paredes de agua en las costas; laderas sin cortes rectos.
- [ ] Pléyades: `/rezero tp pleiades`.
- [ ] Augria: `/rezero info augria` indica tramos colocados y omitidos; revisar cortes y desniveles de los caminos.
- [ ] Port Bloodsand: el mar está cerca y del lado correcto del puerto (la orientación no se controla).
- [ ] snow_forest: está sobre el techo del Nether (Y >= 128).
- [ ] Reiniciar: `/rezero list` muestra las mismas coordenadas.
- [ ] Preset "RezeroMap (prototipo)": el templo sigue igual. Un mundo normal no cambia.
- [ ] Return by Death, checkpoints y memorias siguen funcionando; muerte con RespawnRecap.
- [ ] Multijugador y permisos de un jugador sin operador.

Si algo falla, mandá `.minecraft/logs/latest.log`.
