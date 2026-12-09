@echo off
setlocal EnableExtensions EnableDelayedExpansion
cd /d "%~dp0"

rem ------------------------------------------------------------------
rem  Start MySQL 5.6 in a minimized window (port 3306) and WAIT until
rem  the port is really listening.
rem
rem  Every run appends a trace to data\startup-trace.log so that a
rem  failed attempt can be diagnosed afterwards (the visible window may
rem  be closed before anyone reads it).
rem
rem  Stop the server with xq-shutdown.bat (do not just close the window).
rem  NOTE: keep this file ASCII-only (English). See README.md.
rem ------------------------------------------------------------------

set "BASE=%~dp0"
if "%BASE:~-1%"=="\" set "BASE=%BASE:~0,-1%"
set "ERRLOG=%BASE%\data\%COMPUTERNAME%.err"
set "TRACE=%BASE%\data\startup-trace.log"
set "TMPDIR=%BASE%\tmp"

echo.>>"%TRACE%"
for /f %%i in ('powershell -NoProfile -Command "Get-Date -Format yyyy-MM-dd_HH:mm:ss"') do set "STAMP=%%i"
echo ==== %STAMP% : xq-startup called ====>>"%TRACE%"
echo cwd=%CD%>>"%TRACE%"

echo ============================================================
echo   MySQL 5.6 - port 3306
echo   Basedir : %BASE%
echo   Datadir : %BASE%\data
echo   Tmpdir  : %BASE%\tmp
echo   Accounts: root / 123456    exam / 123456
echo ============================================================
echo.

if not exist "tmp" mkdir "tmp"
if not exist "data\mysql\user.frm" (
    echo [ERROR] Data directory is not initialized.
    echo         Run 1-init.bat first, then run this script again.
    echo.
    echo result=DATA_NOT_INITIALIZED>>"%TRACE%"
    pause
    exit /b 1
)

netstat -an | findstr ":3306" | findstr "LISTENING" >nul
if errorlevel 1 (
    echo port_before=free>>"%TRACE%"
) else (
    echo port_before=busy>>"%TRACE%"
    echo [SKIP] Port 3306 is already LISTENING - MySQL is probably running.
    echo        If that is a different MySQL, stop it first.
    echo        To stop this one: xq-shutdown.bat
    echo.
    echo result=SKIPPED_ALREADY_RUNNING>>"%TRACE%"
    pause
    exit /b 0
)

echo [1/3] Launching mysqld (minimized window "MySQL-3306") ...
echo launching: "%BASE%\bin\mysqld.exe" --tmpdir="%TMPDIR%">>"%TRACE%"
start "MySQL-3306" /min "%BASE%\bin\mysqld.exe" --basedir="%BASE%" --datadir="%BASE%\data" --tmpdir="%TMPDIR%" --port=3306
echo start_exitcode=%ERRORLEVEL%>>"%TRACE%"

echo [2/3] Waiting for port 3306 to listen (up to 25s) ...
set /a WAITED=0
:waitloop
ping -n 2 127.0.0.1 >nul
netstat -an | findstr ":3306" | findstr "LISTENING" >nul
if not errorlevel 1 goto :ready
set /a WAITED+=1
if %WAITED% LSS 25 goto :waitloop

echo.
echo [FAIL] MySQL did not start within 25 seconds.
echo.
echo result=FAIL_TIMEOUT waited=%WAITED%s>>"%TRACE%"
if exist "%ERRLOG%" (
    echo ---- tail of %ERRLOG% ----
    powershell -NoProfile -Command "Get-Content -LiteralPath '%ERRLOG%' -Tail 20" 2>nul
    echo --------------------------
) else (
    echo   No error log found at %ERRLOG%
)
echo.
echo Common causes:
echo   1^) Port 3306 taken by another MySQL (net stop MySQL267^)
echo   2^) Data directory damaged / locked (see the log above^)
echo   3^) Antivirus blocked bin\mysqld.exe
echo.
pause
exit /b 1

:ready
echo result=READY waited=%WAITED%s>>"%TRACE%"
echo [3/3] MySQL is ready.
echo.
echo   Verify : netstat -ano ^| findstr ":3306"
echo   Stop   : xq-shutdown.bat
echo.
pause
exit /b 0