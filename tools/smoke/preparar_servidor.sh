#!/usr/bin/env bash
# Arma una carpeta NUEVA de servidor dedicado Fabric para el mod. No arranca nada.
# Uso (después de ./gradlew build):  ACCEPT_EULA=true bash tools/smoke/preparar_servidor.sh /ruta/servidor_nuevo
# Minecraft, Fabric API, GeckoLib y la versión del mod salen de gradle.properties. Fabric Loader: el último estable
# (como hacía smoke.yml); para fijarlo: LOADER_VERSION=x.y.z. ACCEPT_EULA=true significa que aceptas la EULA de Minecraft.
# Requiere bash, curl y python3 (en Windows: Git Bash).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
DEST="${1:?falta la carpeta de destino}"

prop() { sed -n "s/^$1=//p" "$ROOT/gradle.properties" | tr -d '\r'; }
MC="$(prop minecraft_version)"
FAPI="$(prop fabric_version)"
GECKO="$(prop geckolib_version)"
MODVER="$(prop mod_version)"
INSTALLER=1.0.1

fail() { echo "preparar_servidor: $*" >&2; exit 1; }
fetch() { curl -sSfL --retry 3 "$@"; }
for v in "$MC" "$FAPI" "$GECKO" "$MODVER"; do [ -n "$v" ] || fail "falta una versión en gradle.properties"; done

# Comprueba que el JAR sea el mod y la versión esperados según su fabric.mod.json.
check_jar() {
  python3 - "$1" "$2" "$3" <<'PY' || fail "$1 no es $2 $3"
import json, sys, zipfile
m = json.loads(zipfile.ZipFile(sys.argv[1]).read("fabric.mod.json"), strict=False)
ok = m.get("id") == sys.argv[2] and str(m.get("version", "")).startswith(sys.argv[3])
print("%s %s, depende de: %s" % (m.get("id"), m.get("version"), m.get("depends", {})))
sys.exit(0 if ok else 1)
PY
}

# Nunca tocar un servidor o un mundo que ya exista.
if [ -e "$DEST" ] && [ -n "$(ls -A "$DEST" 2>/dev/null)" ]; then
  fail "$DEST no está vacía; usa una carpeta nueva"
fi
[ "${ACCEPT_EULA:-}" = "true" ] || fail "define ACCEPT_EULA=true si aceptas https://aka.ms/MinecraftEULA"

MOD="$ROOT/build/libs/mzcheckpoint-$MODVER.jar"
[ -f "$MOD" ] || fail "no existe $MOD (primero ./gradlew build)"

# El mismo JAR de GeckoLib con el que Gradle compiló (repositorio y coordenadas de build.gradle).
GRADLE_HOME="${GRADLE_USER_HOME:-$HOME/.gradle}"
GECKO_NAME="geckolib-fabric-$MC-$GECKO.jar"
GECKO_JAR="$(find "$GRADLE_HOME/caches/modules-2/files-2.1/software.bernie.geckolib" -name "$GECKO_NAME" -print -quit 2>/dev/null || true)"
[ -n "$GECKO_JAR" ] || fail "no está $GECKO_NAME en la caché de Gradle (primero ./gradlew build)"

check_jar "$GECKO_JAR" geckolib "$GECKO"
check_jar "$MOD" mzcheckpoint "$MODVER"

LOADER="${LOADER_VERSION:-}"
if [ -z "$LOADER" ]; then
  LOADER="$(fetch https://meta.fabricmc.net/v2/versions/loader | python3 -c 'import json,sys;print(next(v["version"] for v in json.load(sys.stdin) if v["stable"]))')"
fi

# Si falla una descarga, borra la carpeta a medias tú mismo antes de repetir: el script nunca borra nada.
mkdir -p "$DEST/mods"
fetch -o "$DEST/server.jar" "https://meta.fabricmc.net/v2/versions/loader/$MC/$LOADER/$INSTALLER/server/jar"
FAPI_URL="${FAPI/+/%2B}"
fetch -o "$DEST/mods/fabric-api.jar" "https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/$FAPI_URL/fabric-api-$FAPI_URL.jar"
cp "$GECKO_JAR" "$DEST/mods/"
cp "$MOD" "$DEST/mods/"
echo "eula=true" > "$DEST/eula.txt"

echo "Servidor preparado en $DEST (Minecraft $MC, Loader $LOADER, Fabric API $FAPI, GeckoLib $GECKO)."
ls -1 "$DEST/mods"
