@echo off
REM ============================================================
REM  MediCare - Reconstruire et relancer SEULEMENT le front (Angular + nginx)
REM  (apres une modification dans Frontend\medicare-front)
REM ============================================================
setlocal
for %%I in ("%~dp0..\Backend") do set BACK=%%~fI
set LOG=%~dp0docker-front.log
echo Reconstruction du front... (journal : %LOG%)
(
echo ===== %DATE% %TIME% =====
cd /d "%BACK%"
docker compose build frontend && echo BUILD_OK frontend || echo BUILD_ECHEC frontend
docker compose up -d --no-deps frontend && echo STEP_UP_OK || echo STEP_UP_ECHEC
) > "%LOG%" 2>&1
findstr /i "BUILD_ STEP_ ERROR" "%LOG%"
echo Front : http://localhost:4200   (Ctrl+F5 pour recharger sans cache)
timeout /t 20
