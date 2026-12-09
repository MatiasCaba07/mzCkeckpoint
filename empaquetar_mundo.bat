@echo off
rem Uso: empaquetar_mundo.bat "ruta\REZERO MAP" paquete.zip
if "%~2"=="" (echo Uso: empaquetar_mundo.bat "ruta\REZERO MAP" paquete.zip & exit /b 2)
javac -d build\mapa_tool tools\com\mzcheckpoint\map\Nbt.java tools\com\mzcheckpoint\map\WorldInstaller.java || exit /b 1
java -cp build\mapa_tool com.mzcheckpoint.map.WorldInstaller pack "%~1" "%~2"
