# INSTALACION_DEL_MUNDO.md

**Qué hay realmente en el proyecto:** no existe ningún script `.ps1`. La instalación es `instalar_mundo.bat` (Windows) / `instalar_mundo.sh` (Linux/Mac), que compilan y ejecutan `tools/com/mzcheckpoint/map/WorldInstaller.java`. Se llaman desde PowerShell tal cual. La parte Java se probó en Linux (paquete real de 677.841.012 bytes, instalación, rechazo de un segundo intento con el mismo nombre); los `.bat` y PowerShell **no se ejecutaron** (no hay Windows aquí).

## Requisitos
- JDK 21 con `javac` y `java` en el PATH (`javac -version`).
- El paquete del mundo `ZeroCheckpoint_MundoBase_ReZero.zip` (no está en el ZIP del código). Se genera del repo del mapa, carpeta **`REZERO MAP`** de `https://github.com/MatiasCaba07/mimundo` (debe contener `level.dat` y `region`):

```powershell
cd C:\ruta\a\ZeroCheckpoint
.\empaquetar_mundo.bat "C:\ruta\mimundo\REZERO MAP" ZeroCheckpoint_MundoBase_ReZero.zip
```
(SHA-256 verificado con el mapa del repo: `81a7a78f816d4da5593ad1cf6cd3b40f9ddf9535af09aa2e4ffb7961e9d3e82b`, 848 archivos.)

## Instalar el mundo
Ejecutar **desde la carpeta raíz del proyecto** (donde está `instalar_mundo.bat`):

```powershell
cd C:\ruta\a\ZeroCheckpoint
.\instalar_mundo.bat ZeroCheckpoint_MundoBase_ReZero.zip "$env:APPDATA\.minecraft\saves" "ReZero_ZeroCheckpoint"
```
Argumentos: 1) el paquete, 2) la carpeta `saves` (para un servidor, su carpeta), 3) el nombre del mundo nuevo.
Qué hace: crea `saves\ReZero_ZeroCheckpoint` como copia independiente (regiones, Nether, End, entidades, POI, datos), sin `playerdata`, logros ni estadísticas, con el jugador guardado quitado de `level.dat`, el nombre cambiado y el marcador `mzcheckpoint\template.json`. Trabaja en `ReZero_ZeroCheckpoint.instalando` y renombra al final. Si el mundo ya existe **no lo toca** y termina con error (en la salida aparece un seguimiento de pila: es el aviso "ya existe un mundo llamado ...").

## Iniciar
1. Mod ZeroCheckpoint en `.minecraft\mods` (Fabric 1.21.11, Java 21), junto con Fabric API y GeckoLib 5.4.4 (obligatorias).
2. Minecraft → Un jugador → elegir **ReZero_ZeroCheckpoint** → Jugar. Minecraft convierte los chunks de 1.20.1 al cargarlos (la primera vez tarda).
3. Primera carga: el mod guarda `mzcheckpoint\world_init.properties` (migración) y crea el cuadrado del colgante y la limpieza de la ballena de bloques, con respaldos en `mzcheckpoint\`. `/zeromap info` muestra el estado.

## Si ya tenés un mundo copiado a mano (sin instalador)
El mod solo trata como mapa un mundo con `mzcheckpoint\template.json`. Para marcarlo sin perder nada (haciendo antes una copia de la carpeta del mundo):
```powershell
$w = "$env:APPDATA\.minecraft\saves\ReZero_ZeroCheckpoint"
New-Item -ItemType Directory -Force "$w\mzcheckpoint" | Out-Null
'{"template":"rezero","package_version":1}' | Set-Content "$w\mzcheckpoint\template.json" -Encoding ascii
```
(Comando propio, no probado en PowerShell.) Un `level.dat` con el jugador guardado de la copia manual no se corrige con esto.

## Archivos que NO deben borrarse (instalación)
`instalar_mundo.bat|sh`, `empaquetar_mundo.bat|sh`, `tools/com/mzcheckpoint/map/` (`WorldInstaller`, `Nbt`, `MapSim`), `MUNDO_BASE.md`.
