@echo off
REM ============================================================
REM  MediCare - Export du projet complet + dumps des bases
REM  Resultat : Bureau\MediCare-4DASI14 (dossier) + .zip
REM ============================================================
setlocal
for %%I in ("%~dp0..") do set ROOT=%%~fI
set DB=%USERPROFILE%\medicare-db
set NAME=MediCare-4DASI14
if exist "%USERPROFILE%\Desktop\%NAME%" set NAME=MediCare-4DASI14_%RANDOM%
if exist "%USERPROFILE%\Desktop\%NAME%.zip" set NAME=MediCare-4DASI14_%RANDOM%
set OUT=%USERPROFILE%\Desktop\%NAME%
set LOG=%~dp0export.log
echo Export en cours... (journal : %LOG%)
call :main > "%LOG%" 2>&1
type "%LOG%"
timeout /t 15
exit /b

:main
echo ===== %DATE% %TIME% =====
echo OUT=%OUT%
mkdir "%OUT%\database\mysql" "%OUT%\database\postgresql" "%OUT%\database\mongodb"
echo --- Copie du code ---
robocopy "%ROOT%" "%OUT%" /E /XD target .idea .git /XF databases.log export.log *.iml /NFL /NDL /NJH /NJS /NP

echo --- MySQL ---
C:\xampp\mysql\bin\mysqldump.exe -u root --default-character-set=utf8mb4 --databases medicare_patient_db medicare_doctor_db medicare_appointment_db > "%OUT%\database\mysql\medicare_mysql.sql" && echo MYSQL_OK

echo --- PostgreSQL ---
set PGPASSWORD=postgres
for %%D in (medicare_prescription_db medicare_billing_db) do (
  "%DB%\pgsql\bin\pg_dump.exe" -U postgres -h localhost -C -E UTF8 -d %%D -f "%OUT%\database\postgresql\%%D.sql" && echo PG_OK %%D
)

echo --- MongoDB ---
if exist "%DB%\mongotools\bin\mongodump.exe" goto mdump
pushd "%DB%"
curl.exe -L --fail -s -o tools.zip https://fastdl.mongodb.org/tools/db/mongodb-database-tools-windows-x86_64-100.10.0.zip
tar -xf tools.zip
del tools.zip
for /d %%F in (mongodb-database-tools-*) do ren "%%F" mongotools
popd
:mdump
for %%D in (medicare_record_db medicare_notification_db) do (
  "%DB%\mongotools\bin\mongodump.exe" --uri mongodb://localhost:27017 --db %%D --out "%OUT%\database\mongodb" && echo MONGO_OK %%D
)

echo --- Zip ---
tar -a -c -f "%USERPROFILE%\Desktop\%NAME%.zip" -C "%USERPROFILE%\Desktop" "%NAME%" && echo ZIP_OK %USERPROFILE%\Desktop\%NAME%.zip
goto :eof
