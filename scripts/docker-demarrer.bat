@echo off
REM ============================================================
REM  MediCare - Docker : 1) docker compose build  2) docker compose up
REM  Maven est installe DANS les images (Dockerfile multi-etapes) :
REM  pas besoin de Maven ni de Java sur le PC, seulement Docker Desktop.
REM  Arretez d'abord les services lances dans IntelliJ (memes ports).
REM ============================================================
setlocal
for %%I in ("%~dp0..\Backend") do set BACK=%%~fI
set LOG=%~dp0docker.log
echo Construction des 11 images puis demarrage... (journal : %LOG%)
echo La premiere fois, Maven telecharge les dependances : comptez 5 a 10 minutes.
call :main > "%LOG%" 2>&1
type "%LOG%" | findstr /i "STEP_ BUILD_ PORT_ DOCKER_ Container ERROR failed"
echo.
echo Termine (Keycloak met environ 30 secondes a demarrer).
echo   Front    : http://localhost:4200
echo   Swagger  : http://localhost:5000/swagger-ui.html
echo   Eureka   : http://localhost:8761
echo   Keycloak : http://localhost:8180  (admin / admin, realm medicare)
timeout /t 30
exit /b

:main
echo ===== %DATE% %TIME% =====
cd /d "%BACK%"
echo STEP_0 verification des ports
set BUSY=
for %%P in (8761 5000 8081 8083 8084 8085 8086 8087 8088 8089 8180 4200 3307 5433 27018) do (
  netstat -ano | findstr /r /c:"TCP.*:%%P .*LISTENING" >nul && (echo PORT_OCCUPE %%P & set BUSY=1)
)
if defined BUSY (echo STEP_0_ECHEC : arretez les services lances dans IntelliJ puis relancez & goto :eof)
echo STEP_0_OK
docker version --format "Docker {{.Server.Version}}" || (echo DOCKER_NON_LANCE : ouvrez Docker Desktop & goto :eof)
echo STEP_1 docker compose build : une image apres l'autre (Maven compile dans chaque image)
set ERR=
for %%S in (eureka-server api-gateway user-service appointment-service medical-record-service prescription-service billing-service notification-service form-service certificate-service frontend) do call :build %%S
if defined ERR (echo STEP_1_ECHEC : image^(s^)%ERR% & goto :eof)
echo STEP_1_OK
docker images "medicare/*"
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
