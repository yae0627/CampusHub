@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion
title CampusHub Dev Launcher

:: =============================================
::  CampusHub 本地开发启动脚本
::  用法:
::    start-dev.bat          正常启动
::    start-dev.bat --reset  重新初始化数据库
::    start-dev.bat --seed   启动 + 种子数据
:: =============================================

set "ROOT=%~dp0"
set "ROOT=%ROOT:~0,-1%"
set "BACKEND=%ROOT%\backend"
set "FRONTEND=%ROOT%\frontend"
set "LOCAL_CFG=%BACKEND%\src\main\resources\application-local.yml"
set "LOCAL_CFG_EX=%BACKEND%\src\main\resources\application-local.yml.example"
set "INIT_SQL=%ROOT%\init-schema.sql"

:: ── Check project structure ─────────────────
if not exist "%BACKEND%" (
    echo ERROR: backend/ not found.
    echo This script must be placed in the CampusHub project root.
    pause
    exit /b 1
)
if not exist "%INIT_SQL%" (
    echo ERROR: init-schema.sql not found.
    pause
    exit /b 1
)

:: ── Parse flags ──────────────────────────────
set RESET=0
set SEED=0
:parse_args
if "%~1"=="" goto :args_done
if /i "%~1"=="--reset" set RESET=1
if /i "%~1"=="--seed"  set SEED=1
shift
goto :parse_args
:args_done

echo ========================================
echo   CampusHub - Dev Startup
echo ========================================
echo.

:: ═══════════════════════════════════════════
:: Step 1: Check local config
:: ═══════════════════════════════════════════
echo [1/4] Check local config...

if not exist "%LOCAL_CFG%" (
    echo.
    echo   First run: application-local.yml not found.
    echo   Template: application-local.yml.example
    echo.
    set /p "PASS=  Enter your MySQL root password: "
    (
        echo spring:
        echo   datasource:
        echo     password: !PASS!
    ) > "%LOCAL_CFG%"
    echo.
    echo   Saved to application-local.yml
    echo.
) else (
    echo   application-local.yml found.
)

:: ── Read password from config ─────────────
set "MYSQL_PASS="
for /f "tokens=2 delims=: " %%a in ('findstr "password:" "%LOCAL_CFG%"') do set "MYSQL_PASS=%%a"
if "%MYSQL_PASS%"=="" (
    echo   ERROR: Cannot read password from application-local.yml
    echo   Make sure the file contains: password: your_password
    pause
    exit /b 1
)

:: ═══════════════════════════════════════════
:: Step 2: Check MySQL / Init database
:: ═══════════════════════════════════════════
echo [2/4] Check MySQL...

:: Check mysql is available
where mysql >nul 2>&1
if errorlevel 1 (
    echo   ERROR: mysql command not found in PATH.
    echo   Make sure MySQL is installed and added to PATH.
    pause
    exit /b 1
)

mysql -u root -p%MYSQL_PASS% -e "SELECT 1" >nul 2>&1
if errorlevel 1 (
    echo   ERROR: Cannot connect to MySQL.
    echo   - Is MySQL running?
    echo   - Is the password in application-local.yml correct?
    pause
    exit /b 1
)
echo   MySQL connected.

:: ── Decide whether to init ────────────────
set NEED_INIT=0
if %RESET%==1 (
    set NEED_INIT=1
    echo   --reset: reinitializing database...
) else (
    mysql -u root -p%MYSQL_PASS% -e "SELECT 1 FROM campushub.users LIMIT 1" >nul 2>&1
    if errorlevel 1 (
        set NEED_INIT=1
        echo   Tables not found, initializing database...
    ) else (
        echo   Database already initialized, skip.
    )
)

if %NEED_INIT%==1 (
    mysql -u root -p%MYSQL_PASS% < "%INIT_SQL%" 2>nul
    if errorlevel 1 (
        echo   ERROR: Database initialization failed.
        echo   Check init-schema.sql and MySQL permissions.
        pause
        exit /b 1
    )
    echo   Database initialized successfully.
)

:: ═══════════════════════════════════════════
:: Step 3: Check environment
:: ═══════════════════════════════════════════
echo [3/4] Check environment...

where java >nul 2>&1
if errorlevel 1 (
    echo   ERROR: Java not found in PATH.
    pause
    exit /b 1
)

where node >nul 2>&1
if errorlevel 1 (
    echo   ERROR: Node.js not found in PATH.
    pause
    exit /b 1
)

:: Show versions
for /f "tokens=*" %%a in ('java -version 2^>^&1 ^| findstr /i "version"') do echo   Java: %%a
for /f "tokens=*" %%a in ('node -v 2^>^&1') do echo   Node: %%a

:: ═══════════════════════════════════════════
:: Step 4: Start services
:: ═══════════════════════════════════════════
echo [4/4] Start services...
echo.

:: ── Check port conflicts ──────────────────
for /f "tokens=5" %%a in ('netstat -ano 2^>nul ^| findstr ":8080 " ^| findstr "LISTENING"') do (
    echo   Port 8080 is in use by PID %%a, killing...
    taskkill /F /PID %%a >nul 2>&1
    timeout /t 1 /nobreak >nul
)
for /f "tokens=5" %%a in ('netstat -ano 2^>nul ^| findstr ":5173 " ^| findstr "LISTENING"') do (
    echo   Port 5173 is in use by PID %%a, killing...
    taskkill /F /PID %%a >nul 2>&1
    timeout /t 1 /nobreak >nul
)

set "APP_PROFILES=local"
if %SEED%==1 set "APP_PROFILES=local,seed"

start "CampusHub Backend" /D "%BACKEND%" cmd /k "mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=%APP_PROFILES%"
echo   Backend  starting...  (profiles: %APP_PROFILES%)

start "CampusHub Frontend" /D "%FRONTEND%" cmd /k "npm run dev"
echo   Frontend starting...
echo.

:: ── Wait for backend :8080 ────────────────
<nul set /p "=  Waiting for backend :8080 "
set BACKEND_OK=0
for /l %%i in (1,1,90) do (
    curl -s -o nul -m 2 http://localhost:8080 >nul 2>&1
    if not errorlevel 1 (
        set BACKEND_OK=1
        goto :backend_ready
    )
    <nul set /p "=."
    timeout /t 2 /nobreak >nul
)
:backend_ready
if %BACKEND_OK%==1 (echo  OK) else echo  TIMEOUT

:: ── Wait for frontend :5173 ───────────────
<nul set /p "=  Waiting for frontend :5173 "
set FRONTEND_OK=0
for /l %%i in (1,1,30) do (
    curl -s -o nul -m 2 http://localhost:5173 >nul 2>&1
    if not errorlevel 1 (
        set FRONTEND_OK=1
        goto :frontend_ready
    )
    <nul set /p "=."
    timeout /t 2 /nobreak >nul
)
:frontend_ready
if %FRONTEND_OK%==1 (echo  OK) else echo  TIMEOUT

echo.
echo ========================================
if %BACKEND_OK%==1 if %FRONTEND_OK%==1 (
    echo   All services ready.
)
echo   Frontend : http://localhost:5173
echo   Backend  : http://localhost:8080
echo ========================================
echo.
echo   Press any key to stop all services...
echo.

:: Open browser
start http://localhost:5173

pause >nul

:: ── Cleanup: kill services ─────────────────
echo.
echo Stopping services...

:: Kill backend (port 8080)
for /f "tokens=5" %%a in ('netstat -ano 2^>nul ^| findstr ":8080 " ^| findstr "LISTENING"') do (
    taskkill /F /PID %%a >nul 2>&1
)

:: Kill frontend (port 5173)
for /f "tokens=5" %%a in ('netstat -ano 2^>nul ^| findstr ":5173 " ^| findstr "LISTENING"') do (
    taskkill /F /PID %%a >nul 2>&1
)

:: Close service cmd windows
taskkill /FI "WINDOWTITLE eq CampusHub Backend*" /F >nul 2>&1
taskkill /FI "WINDOWTITLE eq CampusHub Frontend*" /F >nul 2>&1

:: Clean up local storage
echo Cleaning local storage...
if exist "%BACKEND%\localstorage" (
    rd /s /q "%BACKEND%\localstorage" 2>nul
)

:: Reset database
echo Resetting database...
mysql -u root -p%MYSQL_PASS% < "%INIT_SQL%" 2>nul
if errorlevel 1 (
    echo   WARNING: Database reset failed.
) else (
    echo   Database reset successfully.
)

echo All services stopped.
echo.
echo Press any key to close this window...
pause >nul
