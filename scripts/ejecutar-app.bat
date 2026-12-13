@echo off
chcp 65001 >nul
echo Abriendo Gestion de Vehiculos (modo desarrollo, requiere Maven)...
cd /d "%~dp0.."
call mvn clean javafx:run
pause
