@echo off
REM ============================================================
REM  MediCare - Import des bases (a lancer APRES :
REM   1) XAMPP > MySQL Start   2) scripts\start-databases.bat)
REM ============================================================
setlocal
for %%I in ("%~dp0..\database") do set DBD=%%~fI
set DB=%USERPROFILE%\medicare-db
set LOG=%~dp0import.log
echo Import en cours... (journal : %LOG%)
call :main > "%LOG%" 2>&1
type "%LOG%"
pause
exit /b

:main
echo ===== %DATE% %TIME% =====
echo --- MySQL (XAMPP) ---
C:\xampp\mysql\bin\mysql.exe -u root --default-character-set=utf8mb4 < "%DBD%\mysql\medicare_mysql.sql" && echo MYSQL_OK

echo --- PostgreSQL ---
set PGPASSWORD=postgres
for %%F in ("%DBD%\postgresql\*.sql") do (
  "%DB%\pgsql\bin\psql.exe" -U postgres -h localhost -d postgres -q -f "%%F" && echo PG_OK %%~nF
)

echo --- MongoDB ---
if exist "%DB%\mongotools\bin\mongorestore.exe" goto mrestore
pushd "%DB%"
curl.exe -L --fail -s -o tools.zip https://fastdl.mongodb.org/tools/db/mongodb-database-tools-windows-x86_64-100.10.0.zip
tar -xf tools.zip
del tools.zip
for /d %%F in (mongodb-database-tools-*) do ren "%%F" mongotools
popd
:mrestore
"%DB%\mongotools\bin\mongorestore.exe" --uri mongodb://localhost:27017 "%DBD%\mongodb" && echo MONGO_OK
echo.
echo Import termine. Lancez maintenant les microservices dans IntelliJ.
goto :eof
