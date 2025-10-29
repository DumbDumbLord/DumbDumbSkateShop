@echo off
echo ================================
echo Starting All Backend Services
echo ================================
echo.

REM Get the script directory
set SCRIPT_DIR=%~dp0
cd /d "%SCRIPT_DIR%"

echo Starting services...
echo.
echo Please open 4 separate PowerShell/CMD windows and run:
echo.
echo Window 1 - Store Service (Main):
echo   gradlew :store:bootRun
echo.
echo Window 2 - Bank Service:
echo   gradlew :bank:bootRun
echo.
echo Window 3 - Delivery Service:
echo   gradlew :delivery:bootRun
echo.
echo Window 4 - Email Service:
echo   gradlew :email:bootRun
echo.
echo ================================
echo.
echo Or run them all together (will see mixed logs):
echo.
pause

start "Store Service" cmd /k "gradlew :store:bootRun"
timeout /t 10
start "Bank Service" cmd /k "gradlew :bank:bootRun"
timeout /t 5
start "Delivery Service" cmd /k "gradlew :delivery:bootRun"
timeout /t 5
start "Email Service" cmd /k "gradlew :email:bootRun"

echo.
echo All services started in separate windows!
echo Close those windows to stop the services.
pause

