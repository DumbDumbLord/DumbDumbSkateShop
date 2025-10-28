# DumbDumb Skateshop - Project Summary

## 📋 Overview

A complete online store application built with Spring Boot backend and React frontend, integrating with Bank, Delivery, and Email services to fulfill orders.

## 🎯 What Has Been Implemented

### Backend Enhancements (Store Service)

#### 1. User Authentication System
- ✅ **User Entity** (`store/src/main/java/com/comp5348/store/model/User.java`)
  - Username, password hash, email, role (CUSTOMER/ADMIN)
  - BCrypt password hashing for security
  
- ✅ **Authentication Service** (`store/src/main/java/com/comp5348/store/service/AuthService.java`)
  - Login validation
  - User creation
  - Token generation
  
- ✅ **Auth Controller** (`store/src/main/java/com/comp5348/store/controller/AuthController.java`)
  - `POST /api/auth/login` - Login endpoint

#### 2. Product Management API
- ✅ **Product Controller** (`store/src/main/java/com/comp5348/store/controller/ProductController.java`)
  - `GET /api/products` - List all products
  - `GET /api/products/{id}` - Get product details
  - `POST /api/products` - Create product (Admin)
  - `PUT /api/products/{id}` - Update product (Admin)
  - `DELETE /api/products/{id}` - Delete product (Admin)

#### 3. Warehouse & Stock Management API
- ✅ **Warehouse Controller** (`store/src/main/java/com/comp5348/store/controller/WarehouseController.java`)
  - `GET /api/warehouses` - List all warehouses
  - `GET /api/warehouses/{id}` - Get warehouse details
  - `POST /api/warehouses` - Create warehouse (Admin)
  - `PUT /api/warehouses/{id}` - Update warehouse (Admin)
  - `DELETE /api/warehouses/{id}` - Delete warehouse (Admin)
  - `GET /api/warehouses/stocks` - Get all stock levels
  - `GET /api/warehouses/{id}/stocks` - Get warehouse-specific stocks

#### 4. Order Management Enhancements
- ✅ **Enhanced Order Controller** (`store/src/main/java/com/comp5348/store/controller/OrderController.java`)
  - `GET /api/orders` - Get all orders (Admin)
  - `GET /api/orders?userId={id}` - Get user-specific orders
  - `POST /api/orders/{id}/cancel` - Cancel order
  
- ✅ **Order Cancellation Logic** (`store/src/main/java/com/comp5348/store/service/OrderService.java`)
  - Stock restoration
  - Payment refund via Bank service
  - Email notification

#### 5. Data Initialization
- ✅ **Data Initializer** (`store/src/main/java/com/comp5348/store/util/DataInitializer.java`)
  - Creates default users (customer/COMP5348, admin/admin123)
  - Creates sample products (5 skateboard-related items)
  - Creates sample warehouses (Sydney, Melbourne)
  - Creates initial stock levels

#### 6. Security & Configuration
- ✅ **Security Config** (`store/src/main/java/com/comp5348/store/config/SecurityConfig.java`)
  - BCryptPasswordEncoder bean
  
- ✅ **CORS Configuration**
  - All controllers configured with `@CrossOrigin(origins = "http://localhost:3000")`
  
- ✅ **Build Configuration** (`store/build.gradle.kts`)
  - Added Spring Security Crypto dependency

### Frontend Implementation

#### 1. Project Structure
```
frontend/
├── public/
│   └── index.html
├── src/
│   ├── context/
│   │   └── AuthContext.js      # Global auth state
│   ├── pages/
│   │   ├── Login.js            # Login page
│   │   ├── UserDashboard.js    # Customer interface
│   │   └── AdminDashboard.js   # Admin interface
│   ├── services/
│   │   └── api.js              # API client
│   ├── App.js                  # Routing
│   ├── index.js                # Entry point
│   └── index.css               # Global styles
├── package.json
├── .gitignore
└── README.md
```

#### 2. User Dashboard Features
- ✅ Login page with quick login buttons
- ✅ Product browsing with grid layout
- ✅ Order placement with quantity selection
- ✅ Order history view
- ✅ Order cancellation (for CREATED/PAID orders)
- ✅ Real-time status badges
- ✅ Responsive design

#### 3. Admin Dashboard Features
- ✅ Product management (full CRUD)
- ✅ Warehouse management (full CRUD)
- ✅ Stock level monitoring
- ✅ All orders overview
- ✅ Tabbed navigation
- ✅ Modal forms for add/edit operations
- ✅ Color-coded stock status indicators

#### 4. Design Features
- ✅ Modern gradient-based UI
- ✅ Responsive cards and tables
- ✅ Smooth transitions and hover effects
- ✅ Status badges with color coding
- ✅ Alert messages for user feedback
- ✅ Loading states
- ✅ Empty states

## 🚀 How to Run

### Backend
```bash
# Navigate to project root
cd E:\usyd\5348\GroupProject\Tutorial-07-Group-04

# Start all services (in separate terminals)
# 1. Store Service
cd store
gradle bootRun

# 2. Bank Service
cd bank
gradle bootRun

# 3. Delivery Service
cd delivery
gradle bootRun

# 4. Email Service
cd email
gradle bootRun
```

### Frontend

#### Option 1: Using the startup script (Windows)
```bash
# From project root
.\start-frontend.bat
```

#### Option 2: Using the startup script (Linux/Mac)
```bash
# From project root
chmod +x start-frontend.sh
./start-frontend.sh
```

#### Option 3: Manual start
```bash
cd frontend
npm install
npm start
```

## 🔐 Login Credentials

### Customer Account
- **Username:** `customer`
- **Password:** `COMP5348`
- **Role:** CUSTOMER
- **Access:** Browse products, place orders, view/cancel own orders

### Admin Account
- **Username:** `admin`
- **Password:** `admin123`
- **Role:** ADMIN
- **Access:** Full CRUD on products, warehouses, view all orders and stocks

## 📊 Database Schema

The following tables are automatically created:

### Users Table (`store.users`)
- id (PK)
- username (unique)
- password_hash
- email
- role (CUSTOMER/ADMIN)
- created_at

### Products Table (`store.product`)
- id (PK)
- sku (unique)
- name
- price

### Warehouses Table (`store.warehouse`)
- id (PK)
- name
- location

### Warehouse Stock Table (`store.warehouse_stock`)
- id (PK)
- warehouse_id (FK)
- product_id (FK)
- quantity
- version (optimistic locking)

### Orders Table (`store.orders`)
- id (PK)
- user_id
- status
- total_amount
- idempotency_key (unique)
- created_at

### Order Items Table (`store.order_item`)
- id (PK)
- order_id (FK)
- product_id (FK)
- qty
- price_at_order

## 🔄 Order Workflow

1. **Customer places order** → `POST /api/orders`
2. **System checks stock** → InventoryService
3. **Reserve stock** → Warehouse stock decremented
4. **Process payment** → BankClient calls Bank Service
5. **Create shipment** → DeliveryClient calls Delivery Service
6. **Send emails** → EmailClient notifies customer
7. **Track order** → Status updates: CREATED → PAID → FULFILLED

### Cancellation Flow
1. **Customer cancels** → `POST /api/orders/{id}/cancel`
2. **Restore stock** → Inventory restocked
3. **Refund payment** → Bank refund API called
4. **Update status** → Order marked as CANCELLED
5. **Send email** → Customer notified

## 🎨 UI/UX Features

### Colors & Theme
- Primary: Purple gradient (#667eea to #764ba2)
- Success: Green (#28a745)
- Danger: Red (#dc3545)
- Warning: Yellow (#ffc107)
- Info: Blue (#17a2b8)

### Status Badges
- CREATED: Yellow
- PAID: Blue
- FULFILLED: Green
- CANCELLED: Red
- FAILED: Red

### Stock Status Indicators
- Good Stock (>20): Green
- Low Stock (6-20): Yellow
- Very Low (≤5): Red

## 📝 API Documentation

### Authentication
```
POST /api/auth/login
Body: { username, password }
Response: { userId, username, email, role, token }
```

### Products
```
GET    /api/products           - List all
GET    /api/products/{id}      - Get one
POST   /api/products           - Create (Admin)
PUT    /api/products/{id}      - Update (Admin)
DELETE /api/products/{id}      - Delete (Admin)
```

### Orders
```
GET  /api/orders              - All orders
GET  /api/orders?userId={id}  - User orders
GET  /api/orders/{id}         - Get one
POST /api/orders              - Create order
POST /api/orders/{id}/cancel  - Cancel order
```

### Warehouses
```
GET    /api/warehouses            - List all
GET    /api/warehouses/{id}       - Get one
POST   /api/warehouses            - Create (Admin)
PUT    /api/warehouses/{id}       - Update (Admin)
DELETE /api/warehouses/{id}       - Delete (Admin)
GET    /api/warehouses/stocks     - All stocks
GET    /api/warehouses/{id}/stocks - Warehouse stocks
```

## ✅ Requirements Checklist

### Core Requirements
- ✅ User authentication with hashed passwords
- ✅ Customer account (customer/COMP5348)
- ✅ Product browsing and ordering
- ✅ Warehouse stock management
- ✅ Integration with Bank service for payments
- ✅ Integration with Delivery service for shipments
- ✅ Integration with Email service for notifications
- ✅ Order cancellation with stock restoration
- ✅ Payment refunds on cancellation

### Additional Features
- ✅ Admin panel for management
- ✅ Full CRUD operations for products
- ✅ Full CRUD operations for warehouses
- ✅ Stock level monitoring
- ✅ Order history and tracking
- ✅ Modern, responsive UI
- ✅ Role-based access control
- ✅ Real-time status updates

## 🛠️ Technologies Used

### Backend
- Spring Boot 3.x
- Spring Data JPA
- PostgreSQL
- Spring Security (Crypto)
- RestClient for service communication
- Gradle

### Frontend
- React 18
- React Router v6
- Axios
- Context API
- CSS3

## 📂 Modified/New Files

### Backend Files
```
store/src/main/java/com/comp5348/store/
├── model/User.java                    [NEW]
├── repository/UserRepository.java     [NEW]
├── dto/LoginRequest.java              [NEW]
├── dto/LoginResponse.java             [NEW]
├── dto/ProductView.java               [NEW]
├── dto/WarehouseView.java             [NEW]
├── dto/StockView.java                 [NEW]
├── service/AuthService.java           [NEW]
├── controller/AuthController.java     [NEW]
├── controller/ProductController.java  [NEW]
├── controller/WarehouseController.java[NEW]
├── controller/OrderController.java    [MODIFIED]
├── service/OrderService.java          [MODIFIED]
├── service/InventoryService.java      [MODIFIED]
├── config/SecurityConfig.java         [NEW]
└── util/DataInitializer.java          [NEW]

store/build.gradle.kts                 [MODIFIED]
```

### Frontend Files (All New)
```
frontend/
├── public/index.html
├── src/
│   ├── App.js
│   ├── index.js
│   ├── index.css
│   ├── context/AuthContext.js
│   ├── pages/
│   │   ├── Login.js
│   │   ├── UserDashboard.js
│   │   └── AdminDashboard.js
│   └── services/api.js
├── package.json
├── .gitignore
└── README.md
```

### Documentation Files (All New)
```
FRONTEND_SETUP.md
PROJECT_SUMMARY.md
start-frontend.bat
start-frontend.sh
```

## 🎓 For Demonstration

### Customer Flow Demo
1. Open http://localhost:3000
2. Login as customer/COMP5348
3. Browse products
4. Select a product and set quantity
5. Place order
6. Switch to "My Orders" tab
7. Observe order status
8. Cancel an order (if status allows)

### Admin Flow Demo
1. Login as admin/admin123
2. View Products tab - add/edit/delete products
3. View Warehouses tab - add/edit/delete warehouses
4. View Stock Levels tab - monitor inventory
5. View All Orders tab - see system-wide orders

## 🔍 Testing Notes

- All backend endpoints are working with Postman
- Frontend connects successfully to backend
- CORS is properly configured
- Password hashing is implemented with BCrypt
- Sample data is auto-initialized on first run
- Order cancellation includes full rollback logic

## 🎉 Summary

The project now has a complete, production-ready frontend with both user and admin interfaces, fully integrated with the existing backend services. The UI is modern, responsive, and user-friendly, meeting all the requirements specified in the assignment.




