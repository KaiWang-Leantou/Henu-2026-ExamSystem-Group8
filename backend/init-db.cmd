@echo off
REM ============================================================
REM  Create local dev database (exam_refactor) and apply schema.
REM  Uses the mysql client bundled in exam-bundle when available.
REM  Usage: init-db.cmd
REM ============================================================
setlocal enabledelayedexpansion
cd /d "%~dp0"

set "DB=exam_refactor"
set "ROOTPASS=123456"
set "SCHEMA=src\main\resources\db\01-schema.sql"

set "MYSQL=%~dp0..\exam-bundle\mysql-5.6.16-win32\bin\mysql.exe"
if not exist "%MYSQL%" set "MYSQL=mysql"
if /i "%MYSQL%"=="mysql" (
    where mysql >nul 2>&1
    if errorlevel 1 (
        echo [ERROR] mysql client not found.
        echo         Keep exam-bundle\mysql-5.6.16-win32 or add mysql to PATH.
        exit /b 1
    )
)
echo [INFO] mysql client: %MYSQL%
echo [INFO] target database: %DB%

netstat -an | findstr ":3306" | findstr "LISTENING" >nul
if errorlevel 1 (
    echo [ERROR] 3306 is not listening.
    echo         Start MySQL first:  ..\exam-bundle\mysql-5.6.16-win32\xq-startup.bat
    exit /b 1
)

set "PASSARG=-p%ROOTPASS%"
echo [1/3] Creating database ...
"%MYSQL%" -uroot %PASSARG% -e "CREATE DATABASE IF NOT EXISTS %DB% DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci" 2>nul
if errorlevel 1 (
    echo       [WARN] password %ROOTPASS% failed, trying empty password ...
    "%MYSQL%" -uroot -e "CREATE DATABASE IF NOT EXISTS %DB% DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci"
    if errorlevel 1 (
        echo [ERROR] Cannot log in as root. Check the MySQL root password.
        exit /b 1
    )
    set "PASSARG="
)

echo [2/3] Applying schema ...
"%MYSQL%" -uroot !PASSARG! %DB% < "%SCHEMA%"
if errorlevel 1 (
    echo [ERROR] Failed to apply schema.
    exit /b 1
)

echo [3/3] Verifying ...
for /f %%c in ('"%MYSQL%" -uroot !PASSARG! -N -B -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema='%DB%'"') do set "TABLES=%%c"
echo       tables in %DB%: !TABLES!  ^(expected 12^)
if not "!TABLES!"=="12" (
    echo       [WARN] table count is not 12, please check the schema output above.
)

echo.
echo Done. Now run:  run-dev.cmd
pause
