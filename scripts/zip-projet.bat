@echo off
REM Cree un zip du projet MediCare sur le Bureau (sans target, .idea, .git, logs)
setlocal
for %%I in ("%~dp0..") do set ROOT=%%~fI
set NAME=MediCare-4DASI14-projet
set STAGE=%TEMP%\%NAME%
set ZIP=%USERPROFILE%\Desktop\%NAME%.zip
set LOG=%~dp0zip.log
(
if exist "%STAGE%" rmdir /s /q "%STAGE%"
robocopy "%ROOT%" "%STAGE%" /E /XD target .idea .git node_modules /XF *.log *.iml *.tgz /NFL /NDL /NJH /NJS /NP
if exist "%ZIP%" del "%ZIP%"
tar -a -c -f "%ZIP%" -C "%TEMP%" "%NAME%" && echo ZIP_OK
for %%A in ("%ZIP%") do echo TAILLE %%~zA
tar -tf "%ZIP%" | find /c /v ""
rmdir /s /q "%STAGE%"
) > "%LOG%" 2>&1
type "%LOG%"
timeout /t 5
