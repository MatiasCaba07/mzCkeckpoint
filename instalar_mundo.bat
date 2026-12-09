@echo off
rem Uso: instalar_mundo.bat paquete.zip "carpeta\saves" "Nombre del mundo"
if "%~3"=="" (echo Uso: instalar_mundo.bat paquete.zip "carpeta\saves" "Nombre" & exit /b 2)
javac -d build\mapa_tool tools\com\mzcheckpoint\map\Nbt.java tools\com\mzcheckpoint\map\WorldInstaller.java || exit /b 1
java -cp build\mapa_tool com.mzcheckpoint.map.WorldInstaller install "%~1" "%~2" "%~3"
