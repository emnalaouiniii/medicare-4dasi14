@echo off
REM Arrete et supprime les conteneurs MediCare (les donnees restent dans les volumes)
cd /d "%~dp0..\Backend"
docker compose down
timeout /t 10
