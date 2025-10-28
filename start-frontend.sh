#!/bin/bash

echo "================================"
echo "DumbDumb Skateshop Frontend"
echo "================================"
echo ""
echo "Checking if backend services are running..."
echo ""

# Check if backend is running
if curl -s http://localhost:8080/api/products > /dev/null 2>&1; then
    echo "[OK] Backend services detected!"
    echo ""
else
    echo "[WARNING] Backend services may not be running!"
    echo "Please ensure the following services are running:"
    echo "  - Store Service: http://localhost:8080"
    echo "  - Bank Service: http://localhost:8081"
    echo "  - Delivery Service: http://localhost:8082"
    echo "  - Email Service: http://localhost:8083"
    echo ""
    read -p "Press Enter to continue anyway, or Ctrl+C to exit..."
fi

echo "Navigating to frontend directory..."
cd frontend

echo ""
echo "Checking if node_modules exists..."
if [ ! -d "node_modules" ]; then
    echo "[INFO] node_modules not found. Installing dependencies..."
    npm install
    if [ $? -ne 0 ]; then
        echo "[ERROR] Failed to install dependencies!"
        exit 1
    fi
else
    echo "[OK] Dependencies already installed."
fi

echo ""
echo "================================"
echo "Starting React Development Server"
echo "================================"
echo ""
echo "The application will open at http://localhost:3000"
echo ""
echo "Login Credentials:"
echo "  Customer: customer / COMP5348"
echo "  Admin: admin / admin123"
echo ""
echo "Press Ctrl+C to stop the server"
echo ""

npm start




