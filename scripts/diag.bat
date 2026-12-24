@echo off
(
echo LOCALAPPDATA=%LOCALAPPDATA%
where mvn
dir /b "%LOCALAPPDATA%\Programs\IntelliJ IDEA 2025.2.4\plugins\maven\lib"
dir /b "%LOCALAPPDATA%\Programs\IntelliJ IDEA 2025.2.4\plugins\maven\lib\maven3\bin"
dir /b "%USERPROFILE%\.jdks"
where java
java -version
set "JAVA_HOME=%USERPROFILE%\.jdks\openjdk-25.0.2"
call "%LOCALAPPDATA%\Programs\IntelliJ IDEA 2025.2.4\plugins\maven\lib\maven3\bin\mvn.cmd" -v
) > "%~dp0diag.log" 2>&1
