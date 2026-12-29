# Servidor dedicado: preparación y primer arranque

**Procedimiento preparado, nunca ejecutado.** El código actual no se arrancó en ningún servidor.

## Requisitos
| Componente | Versión | De dónde sale |
|---|---|---|
| Java | 21 | `fabric.mod.json` |
| Minecraft | 1.21.11 | `gradle.properties` |
| Fabric Loader | último estable (mínimo 0.17.3; el mod se compila con 0.18.1) | el script lo consulta a `meta.fabricmc.net` |
| Fabric API | 0.141.1+1.21.11 | `gradle.properties` |
| GeckoLib | 5.4.4 (`geckolib-fabric-1.21.11-5.4.4.jar`) | `build.gradle`, obligatoria |
| Memoria | 3 GB (`-Xmx3G`) | lo que usan las pruebas `smoke` |

Cada **cliente** necesita lo mismo: el mismo `.jar` del mod, Fabric Loader, Fabric API y GeckoLib. Respawn Recap es opcional.

## Pasos (en una copia limpia del repositorio)
Hacen falta `bash`, `curl` y `python3`. En Windows, usar Git Bash.
```
./gradlew build
ACCEPT_EULA=true bash tools/smoke/preparar_servidor.sh ~/servidor_prueba
cd ~/servidor_prueba
printf 'level-name=mundo_prueba\nlevel-type=minecraft\\:flat\n' > server.properties
java -Xmx3G -jar server.jar nogui
```
`ACCEPT_EULA=true` significa que aceptas la EULA de Minecraft. El script solo acepta una carpeta vacía o inexistente y no borra nada: si una descarga falla, borra tú la carpeta a medias.
Toma GeckoLib de la caché de Gradle (`~/.gradle/caches/modules-2/...`, o `GRADLE_USER_HOME`) y comprueba el `id` y la versión de ese `.jar` y del mod. Eso no garantiza que carguen: solo el arranque lo dice.
Para repetir con un Loader concreto: `LOADER_VERSION=0.18.1`.

## Qué mirar
1. Aparece `Done (` y luego se apaga bien con `stop`.
2. En `logs/latest.log` no hay `Incompatible mods`, `Mixin apply failed`, errores de registro ni `ERROR` de `mzcheckpoint`.
3. Recién entonces, un segundo arranque en **otra carpeta nueva** sin `level-type`: el mod reemplaza el tipo de mundo normal por sus regiones (`world_preset/normal.json`), y ahí se cargan estructuras y biomas.

Nunca uses un mundo existente ni el mapa original.
