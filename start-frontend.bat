@echo off
echo ================================
echo DumbDumb Skateshop Frontend
echo ================================
echo.
echo Checking if backend services are running...
echo.

REM Check if backend is running
curl -s http://localhost:8080/api/products >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo [WARNING] Backend services may not be running!
    echo Please ensure the following services are running:
    echo   - Store Service: http://localhost:8080
    echo   - Bank Service: http://localhost:8081
    echo   - Delivery Service: http://localhost:8082
    echo   - Email Service: http://localhost:8083
    echo.
    echo Press any key to continue anyway, or Ctrl+C to exit...
    pause >nul
) else (
    echo [OK] Backend services detected!
    echo.
)

echo Navigating to frontend directory...
cd frontend

echo.
echo Checking if node_modules exists...
if not exist "node_modules\" (
    echo [INFO] node_modules not found. Installing dependencies...
    call npm install
    if %ERRORLEVEL% NEQ 0 (
        echo [ERROR] Failed to install dependencies!
        pause
        exit /b 1
    )
) else (
    echo [OK] Dependencies already installed.
)

echo.
echo ================================
echo Starting React Development Server
echo ================================
echo.
echo The application will open at http://localhost:3000
echo.
echo Login Credentials:
echo   Customer: customer / COMP5348
echo   Admin: admin / admin123
echo.
echo Press Ctrl+C to stop the server
echo.

call npm start




