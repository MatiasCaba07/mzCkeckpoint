#!/bin/sh
javac -d build/mapa_tool tools/com/mzcheckpoint/map/Nbt.java tools/com/mzcheckpoint/map/WorldInstaller.java && java -cp build/mapa_tool com.mzcheckpoint.map.WorldInstaller install "$1" "$2" "$3"
