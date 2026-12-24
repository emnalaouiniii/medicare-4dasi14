@echo off
cd /d "%~dp0..\Backend"
docker compose ps -a > "%~dp0docker-logs.log" 2>&1
docker logs medicare-appointment >> "%~dp0docker-logs.log" 2>&1
