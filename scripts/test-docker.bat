@echo off
REM Teste tous les microservices via la gateway (Docker ou IntelliJ) - resultat dans test-docker.log
powershell -NoProfile -ExecutionPolicy Bypass -File "%~dp0test-docker.ps1" > "%~dp0test-docker-console.log" 2>&1
docker logs --tail 120 medicare-user > "%~dp0user-service.log" 2>&1
docker logs --tail 60 medicare-keycloak > "%~dp0keycloak.log" 2>&1
type "%~dp0test-docker.log"
timeout /t 30
