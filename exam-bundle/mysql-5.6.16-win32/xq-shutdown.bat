@echo off
setlocal EnableExtensions
cd /d "%~dp0"

rem ------------------------------------------------------------------
rem  Stop MySQL on 127.0.0.1:3306.
rem
rem  Success is judged by "port 3306 stopped listening", NOT by the exit
rem  code of mysqladmin: mysqladmin returns 0 even when the shutdown was
rem  refused, and returns non-zero on some machines even when it worked.
rem  The old version therefore printed [FAIL] on a successful stop.
rem
rem  NOTE: keep this file ASCII-only (English). See README.md.
rem ------------------------------------------------------------------

echo Stopping MySQL on 127.0.0.1:3306 ...

netstat -an | findstr ":3306" | findstr "LISTENING" >nul
if errorlevel 1 (
    echo [SKIP] Port 3306 is not listening - MySQL is not running.
    echo.
    pause
    exit /b 0
)

echo   Sending shutdown (root/123456) ...
bin\mysqladmin.exe -h 127.0.0.1 -P3306 -uroot -p123456 shutdown 2>nul

set /a TRY=0
:waitloop
ping -n 2 127.0.0.1 >nul
netstat -an | findstr ":3306" | findstr "LISTENING" >nul
if errorlevel 1 goto :ok
set /a TRY+=1

if %TRY%==3 (
    echo   root/123456 did not work, trying empty password ...
    bin\mysqladmin.exe -h 127.0.0.1 -P3306 -uroot shutdown 2>nul
)
if %TRY% LSS 12 goto :waitloop

echo.
echo [FAIL] MySQL is still listening on 3306 after 12 attempts.
echo        Try manually:
echo          bin\mysqladmin.exe -h 127.0.0.1 -P3306 -uroot -p shutdown
echo        Last resort: end "mysqld.exe" in Task Manager.
echo.
pause
exit /b 1

:ok
echo.
echo [DONE] MySQL stopped.
echo.
exit /b 0