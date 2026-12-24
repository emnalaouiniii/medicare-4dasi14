@echo off
REM ============================================================
REM  MediCare - Mise a jour Docker apres une modification du code
REM  (seules les images modifiees sont reconstruites et recreees)
REM ============================================================
setlocal
for %%I in ("%~dp0..\Backend") do set BACK=%%~fI
set LOG=%~dp0docker.log
echo Mise a jour en cours... (journal : %LOG%)
call :main > "%LOG%" 2>&1
type "%LOG%" | findstr /i "STEP_ BUILD_ ERROR failed Container"
echo Front : http://localhost:4200   Keycloak : http://localhost:8180
timeout /t 20
exit /b

:main
echo ===== %DATE% %TIME% =====
cd /d "%BACK%"
echo STEP_1 docker compose build : une image apres l'autre (Maven compile dans chaque image)
set ERR=
for %%S in (eureka-server api-gateway user-service appointment-service medical-record-service prescription-service billing-service notification-service form-service certificate-service frontend) do call :build %%S
if defined ERR (echo STEP_1_ECHEC : image^(s^)%ERR% & goto :eof)
echo STEP_1_OK
echo STEP_2 docker compose up -d
docker compose up -d
if errorlevel 1 (echo STEP_2_ECHEC & goto :eof)
echo STEP_2_OK
docker compose ps
goto :eof

:build
REM 3 essais par image (reseau instable pendant le telechargement Maven / npm)
for /l %%N in (1,1,3) do (
  echo BUILD %1 essai %%N
  docker compose build %1 && (echo BUILD_OK %1 & goto :eof)
  ping -n 6 127.0.0.1 >nul
)
echo BUILD_ECHEC %1
set ERR=%ERR% %1
goto :eof
