@echo off
REM ============================================================
REM  MediCare - Demarrer le projet SANS reconstruire les images
REM  (utilise les images deja construites par docker-demarrer.bat)
REM ============================================================
setlocal
for %%I in ("%~dp0..\Backend") do set BACK=%%~fI
set LOG=%~dp0docker-lancer.log
echo Demarrage des conteneurs... (journal : %LOG%)
(
echo ===== %DATE% %TIME% =====
cd /d "%BACK%"
docker version --format "Docker {{.Server.Version}}" || echo DOCKER_NON_LANCE : ouvrez Docker Desktop
docker compose up -d --no-build && echo STEP_UP_OK || echo STEP_UP_ECHEC
docker compose ps --format "table {{.Name}}\t{{.Status}}"
) > "%LOG%" 2>&1
type "%LOG%"
echo.
echo Attendez 1 a 2 minutes que tout soit UP dans Eureka, puis :
echo   Front    : http://localhost:4200
echo   Swagger  : http://localhost:5000/swagger-ui.html
echo   Eureka   : http://localhost:8761
echo   Keycloak : http://localhost:8180  (admin / admin)
timeout /t 30
