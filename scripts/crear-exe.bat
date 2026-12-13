@echo off
chcp 65001 >nul
echo ==================================================
echo   Generando el ejecutable de Gestion de Vehiculos
echo ==================================================
cd /d "%~dp0.."
call mvn clean package -Pexe
if errorlevel 1 (
  echo.
  echo Ocurrio un error. Verifique que tiene instalado JDK 17 o superior.
  echo En IntelliJ tambien puede: panel Maven ^> Profiles ^> exe, y luego Lifecycle ^> package.
  pause
  exit /b 1
)
echo.
echo Listo. El ejecutable esta en:
echo   target\jpackage\GestionVehiculos\GestionVehiculos.exe
echo.
echo Para entregarlo al cliente: comprima esa carpeta en un ZIP.
echo El cliente solo tiene que descomprimir y hacer doble clic en GestionVehiculos.exe.
pause
