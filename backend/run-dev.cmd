@echo off
REM ============================================================
REM  Start the backend in dev profile.
REM  - auto-detects JDK 17 if JAVA_HOME is not set
REM  - uses application-dev.yml (database: exam_refactor)
REM  Usage: run-dev.cmd
REM ============================================================
setlocal enabledelayedexpansion
cd /d "%~dp0"

echo [1/3] Checking JDK...
if defined JAVA_HOME goto :javaok
for /d %%D in ("C:\Program Files\Microsoft\jdk-17*") do set "JAVA_HOME=%%~fD"
if not defined JAVA_HOME for /d %%D in ("C:\Program Files\Java\jdk-17*") do set "JAVA_HOME=%%~fD"
if not defined JAVA_HOME for /d %%D in ("C:\Program Files\Eclipse Adoptium\jdk-17*") do set "JAVA_HOME=%%~fD"
if not defined JAVA_HOME for /d %%D in ("C:\Program Files\Amazon Corretto\jdk17*") do set "JAVA_HOME=%%~fD"

:javaok
if not defined JAVA_HOME (
    echo [ERROR] JDK 17 not found. Install JDK 17 or set JAVA_HOME manually.
    exit /b 1
)
if not exist "%JAVA_HOME%\bin\java.exe" (
    echo [ERROR] JAVA_HOME does not look like a JDK: %JAVA_HOME%
    exit /b 1
)
echo       JAVA_HOME=%JAVA_HOME%
for /f "tokens=3" %%v in ('"%JAVA_HOME%\bin\java.exe" -version 2^>^&1 ^| findstr /i "version"') do (
    echo       java version %%v
    goto :jverdone
)
:jverdone

echo [2/3] Checking database port 3306...
netstat -an | findstr ":3306" | findstr "LISTENING" >nul
if errorlevel 1 (
    echo       [WARN] 3306 is not listening. The app can still start,
    echo              but login will fail until the database is up.
    echo              Start it with: exam-bundle\mysql-5.6.16-win32\xq-startup.bat
) else (
    echo       3306 is listening
)

echo [3/3] Starting Spring Boot (profile=dev, port 8080)...
echo.
call "%~dp0mvnw.cmd" -Dspring-boot.run.profiles=dev ^
    -Dspring-boot.run.jvmArguments="-Duser.timezone=Asia/Shanghai -Djava.net.preferIPv4Stack=true" ^
    spring-boot:run

echo.
echo Backend stopped (exit code %ERRORLEVEL%).
pause
