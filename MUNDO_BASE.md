# MUNDO_BASE.md: sistema de mundo plantilla (Etapa 2A, 2026-12-05)

**Estado: instalador y empaquetador probados con el mapa real (fuera de Minecraft). El mod NO se compiló ni se probó en Minecraft.**

## Cómo funciona
1. El mapa vive en un **paquete separado** (`ZeroCheckpoint_MundoBase_ReZero.zip`, ~650 MB; no va en el ZIP del código).
2. `instalar_mundo` crea una **copia independiente** en la carpeta `saves` (o del servidor): regiones, Nether, End, entidades, POI y datos.
   Quita `playerdata`, logros y estadísticas, borra el jugador guardado en `level.dat`, pone el nombre del mundo y agrega
   `mzcheckpoint/template.json`. No sobrescribe nada: si el nombre existe, falla. Copia en carpeta temporal y renombra al final.
3. Minecraft 1.21.11 abre el mundo (1.20.1) y convierte cada chunk con su DataFixer al cargarlo. **No hay importador de chunks, mixin, ni trabajo por tick.**
   Se conservan coordenadas, semilla original (`level.dat`) y construcciones, porque es el mundo real y no una reconstrucción.
4. Al iniciar, `RezeroMap` ve `template.json` → mundo activo. Una sola vez corre la preparación y guarda `mzcheckpoint/world_init.properties`
   (`migration=1`). Return by Death no toca ese archivo ni las regiones. Mundos sin `template.json` funcionan como siempre.

Por qué un paso previo: Minecraft no permite elegir una plantilla en "Crear mundo" mediante un mod (el nivel ya está abierto cuando el mod arranca). Un instalador de un clic antes de crear la partida es la opción más segura.

## Obtener el paquete
- Ya existe el mapa en `https://github.com/MatiasCaba07/mimundo` (carpeta `REZERO MAP`). Para generar el paquete (necesita JDK 21):
  `empaquetar_mundo.bat "C:\ruta\mimundo\REZERO MAP" ZeroCheckpoint_MundoBase_ReZero.zip` (Linux/Mac: `.sh`).
  Resultado verificado aquí: 848 archivos, 677.841.012 bytes, SHA-256 `81a7a78f816d4da5593ad1cf6cd3b40f9ddf9535af09aa2e4ffb7961e9d3e82b`.
- Publicar ese ZIP (GitHub Releases, Drive, etc.).

## Instalar
`instalar_mundo.bat ZeroCheckpoint_MundoBase_ReZero.zip "%APPDATA%\.minecraft\saves" "Re Zero 1"` y abrir el mundo desde "Un jugador" (con el mod). Servidor: carpeta del servidor y `level-name=<nombre>`.

## Pendiente (Etapas 2B en adelante)
El mundo se instala **tal cual**: aún están la ballena de bloques (caja X 105..340, Z -1355..-1105, Y>=206) y los bloques de comandos armados
del original. Quitarlos (con respaldo, por bloques identificados) es parte de la migración 2 junto con Santuario, árbol, barrera, Mabeasts y Culto.
Hasta entonces esos sistemas siguen pausados en mundos de mapa. Las construcciones de terceros no tienen licencia visible: uso privado.
