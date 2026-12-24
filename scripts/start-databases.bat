@echo off
REM ============================================================
REM  MediCare - bases locales portables (sans installation admin)
REM  PostgreSQL 16 (5432, postgres/postgres) + MongoDB 7 (27017)
REM  Premier lancement : telecharge + initialise. Ensuite : demarre.
REM ============================================================
setlocal
set BASE=%USERPROFILE%\medicare-db
set LOG=%~dp0databases.log
if not exist "%BASE%" mkdir "%BASE%"
cd /d "%BASE%"
echo Demarrage des bases MediCare... (journal : %LOG%)
call :main > "%LOG%" 2>&1
type "%LOG%"
echo.
echo Laissez la fenetre "MongoDB" ouverte (minimisee). Vous pouvez fermer celle-ci.
timeout /t 15
exit /b

:main
echo ===== %DATE% %TIME% =====
REM ---------- PostgreSQL ----------
if exist pgsql\bin\postgres.exe goto pginit
for %%V in (16.4-1 16.3-1 16.2-1) do (
  if not exist pg.zip (
    echo Telechargement PostgreSQL %%V ...
    curl.exe -L --fail -s -o pg.zip https://get.enterprisedb.com/postgresql/postgresql-%%V-windows-x64-binaries.zip || del pg.zip 2>nul
  )
)
if not exist pg.zip (echo ERREUR: telechargement PostgreSQL impossible & goto mongo)
echo Extraction PostgreSQL...
tar -xf pg.zip --exclude "pgsql/pgAdmin 4" --exclude "pgsql/StackBuilder" --exclude "pgsql/doc"
del pg.zip
:pginit
if exist pgdata\PG_VERSION goto pgstart
>pw.txt echo postgres
pgsql\bin\initdb.exe -D pgdata -U postgres --pwfile=pw.txt -A scram-sha-256 -E UTF8 --locale=C
del pw.txt
:pgstart
pgsql\bin\pg_ctl.exe -D pgdata status >nul 2>&1 && (echo PostgreSQL deja demarre) || pgsql\bin\pg_ctl.exe -D pgdata -l pg.log -w start
set PGPASSWORD=postgres
for %%D in (medicare_prescription_db medicare_billing_db) do (
  pgsql\bin\psql.exe -U postgres -h localhost -tAc "SELECT 1 FROM pg_database WHERE datname='%%D'" | findstr 1 >nul || pgsql\bin\psql.exe -U postgres -h localhost -c "CREATE DATABASE %%D"
)
pgsql\bin\psql.exe -U postgres -h localhost -tAc "SELECT 'PG_OK ' || string_agg(datname, ',') FROM pg_database WHERE datname LIKE 'medicare%%'"

:mongo
REM ---------- MongoDB ----------
if exist mongodb\bin\mongod.exe goto mstart
for %%V in (7.0.14 7.0.12 7.0.11) do (
  if not exist mongo.zip (
    echo Telechargement MongoDB %%V ...
    curl.exe -L --fail -s -o mongo.zip https://fastdl.mongodb.org/windows/mongodb-windows-x86_64-%%V.zip || del mongo.zip 2>nul
  )
)
if not exist mongo.zip (echo ERREUR: telechargement MongoDB impossible & goto :eof)
echo Extraction MongoDB...
tar -xf mongo.zip
del mongo.zip
for /d %%F in (mongodb-win32-*) do ren "%%F" mongodb
:mstart
if not exist mongodata mkdir mongodata
tasklist /fi "imagename eq mongod.exe" | find /i "mongod.exe" >nul && (echo MongoDB deja demarre & goto :eof)
start "MongoDB" /min mongodb\bin\mongod.exe --dbpath "%BASE%\mongodata" --port 27017 --bind_ip 127.0.0.1
echo MONGO_STARTED
goto :eof
