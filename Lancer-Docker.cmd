@echo off
setlocal
cd /d "%~dp0"
powershell.exe -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\Docker-AWD.ps1" %1
if errorlevel 1 (
 echo Echec du lancement. Voir le message ci-dessus.
 if "%~1"=="" pause
 exit /b 1
)
if "%~1"=="" pause
