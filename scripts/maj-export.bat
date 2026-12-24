@echo off
REM Ajoute EXPLICATION-MICROSERVICES.txt au dossier exporte et regenere le zip
setlocal
for %%I in ("%~dp0..") do set ROOT=%%~fI
set OUT=%USERPROFILE%\Desktop\MediCare-4DASI14
set LOG=%~dp0export.log
(
copy /y "%ROOT%\Documentation\EXPLICATION-MICROSERVICES.txt" "%OUT%\EXPLICATION-MICROSERVICES.txt" && copy /y "%ROOT%\Documentation\EXPLICATION-MICROSERVICES.txt" "%OUT%\Documentation\" && echo COPY_OK
tar -a -c -f "%USERPROFILE%\Desktop\MediCare-4DASI14.zip" -C "%USERPROFILE%\Desktop" MediCare-4DASI14 && echo ZIP_OK
tar -tf "%USERPROFILE%\Desktop\MediCare-4DASI14.zip" | find /c /v ""
) > "%LOG%" 2>&1
type "%LOG%"
timeout /t 8
