@echo off
echo ================================
echo Starting Store Service Only
echo ================================
echo.
echo This will start the main Store service on port 8080
echo.
echo Note: For full functionality, you also need:
echo   - Bank Service (port 8081)
echo   - Delivery Service (port 8082)
echo   - Email Service (port 8083)
echo.
pause

gradlew :store:bootRun

