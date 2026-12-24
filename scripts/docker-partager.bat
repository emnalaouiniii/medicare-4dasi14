@echo off
REM ============================================================
REM  MediCare - Partager les 11 images sur Docker Hub
REM  1) lancez d'abord docker-demarrer.bat (les images doivent etre construites)
REM  2) creez un compte gratuit sur https://hub.docker.com
REM  3) double-clic sur ce fichier : identifiant Docker Hub puis mot de passe
REM  Les autres membres recuperent ensuite une image avec :
REM     docker pull <identifiant>/medicare-user-service:v1.0
REM ============================================================
setlocal EnableDelayedExpansion
set LOG=%~dp0docker-partager.log
set /p HUB=Identifiant Docker Hub : 
if "%HUB%"=="" (echo Identifiant vide. & pause & exit /b)
set TAG=v1.0
echo Connexion a Docker Hub (tapez votre mot de passe Docker Hub) :
docker login -u %HUB%
if errorlevel 1 (echo Connexion refusee. & pause & exit /b)
echo ===== %DATE% %TIME% ===== > "%LOG%"
for %%S in (eureka-server api-gateway user-service appointment-service medical-record-service prescription-service billing-service notification-service form-service certificate-service frontend) do (
  echo --- medicare/%%S  ^>  %HUB%/medicare-%%S:%TAG%
  docker tag medicare/%%S %HUB%/medicare-%%S:%TAG% >> "%LOG%" 2>&1
  docker push %HUB%/medicare-%%S:%TAG% >> "%LOG%" 2>&1
  if errorlevel 1 (echo     ECHEC ^(voir %LOG%^)) else (echo     OK)
)
echo.
echo Images visibles sur https://hub.docker.com/u/%HUB%
pause
