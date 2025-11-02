# Online Store Application

A comprehensive distributed e-commerce system built with Spring Boot backend and React frontend, supporting multi-warehouse intelligent allocation and asynchronous message processing.

---

## Project Overview

This project implements a fully functional online store system integrated with the following external services:
- **Bank Service** - Payment and refund processing
- **DeliveryCo Service** - Logistics and delivery management
- **Email Service** - Email notification service
- **RabbitMQ** - Message queue middleware

### Core Features
1.Multi-warehouse intelligent allocation (single warehouse priority → multi-warehouse combination)  
2.Asynchronous message processing (RabbitMQ)  
3.Order cancellation + automatic refund  
4.Complete delivery status notifications  
5.Idempotency guarantees  
6.Failure compensation mechanisms  

---

## Technology Stack

### Backend
- **Framework**: Spring Boot 3.x
- **Database**: PostgreSQL 16 (single database, multiple schemas)
- **Message Queue**: RabbitMQ 3.x
- **ORM**: Spring Data JPA (Hibernate)
- **Security**: Spring Security + JWT (BCrypt password hashing)
- **Build Tool**: Gradle 8.x
- **API Communication**: 
  - REST (Store ↔ Delivery)
  - gRPC (Store ↔ Bank, Store ↔ Email, Delivery ↔ Email)
- **Real-time Communication**: WebSocket (STOMP protocol)
- **Language**: Java 17

### Frontend
- **Framework**: React 18
- **HTTP Client**: Axios
- **Styling**: CSS (Apple-inspired design system)
- **Development**: Nodemon for auto-reload
- **Real-time**: WebSocket (SockJS + STOMP)
- **Routing**: React Router v6
- **State Management**: Context API

### Deployment
- **Containerization**: Docker (RabbitMQ)
- **Database Management**: pgAdmin / DBeaver
- **Protocol Buffers**: For gRPC service definitions

---

## Quick Start

### Prerequisites
- JDK 17 or higher
- Node.js 16+ & npm
- PostgreSQL 16+
- Docker (for RabbitMQ)

### 1. Start RabbitMQ

```bash
docker run -d --name rabbitmq \
  -p 5672:5672 \
  -p 15672:15672 \
  rabbitmq:3-management
```

Access management interface: http://localhost:15672 (guest/guest)

### 2. Configure Databases

Create a single PostgreSQL database (all services use different schemas):
```sql
CREATE DATABASE DumbDumbSkateshop;
```

Each service automatically creates its own schema:
- `store` schema for Store service
- `bank` schema for Bank service
- `delivery` schema for Delivery service
- `email` schema for Email service

### 3. Start Backend Services

**Method 1: Using Gradle (Recommended)**

Run in 4 separate terminals:
```bash
# Terminal 1 - Store
.\gradlew :store:bootRun

# Terminal 2 - Bank
.\gradlew :bank:bootRun

# Terminal 3 - Delivery
.\gradlew :delivery:bootRun

# Terminal 4 - Email
.\gradlew :email:bootRun
```

**Method 2: Build and Run**
```bash
.\gradlew build
java -jar store/build/libs/store.jar
java -jar bank/build/libs/bank.jar
java -jar delivery/build/libs/delivery.jar
java -jar email/build/libs/email.jar
```

### 4. Start Frontend

```bash
cd frontend
npm install

# Using standard start
npm start

# OR using nodemon for development
npm run dev
```

Access: http://localhost:3000

---

## Default Accounts

### User Account (Assignment Required)
- **Username**: `customer`
- **Password**: `COMP5348`

### Administrator Account
- **Username**: `admin`
- **Password**: `admin123`

---

## Service Ports

| Service | Port | Description |
|---------|------|-------------|
| Store | 8080 | Main store service (REST API) |
| Store gRPC | 9090 | gRPC server for inter-service communication |
| Bank | 8081 | Bank service |
| Delivery | 8082 | Delivery service |
| Email | 8083 | Email service (REST API) |
| Email gRPC | 9091 | gRPC server for email notifications |
| Frontend | 3000 | React frontend |
| RabbitMQ | 5672 | AMQP port |
| RabbitMQ UI | 15672 | Management interface |


---

## Test Scenarios

### Scenario 1: Single Warehouse Order
1. Login as `customer` / `COMP5348`
2. Select product with quantity ≤ single warehouse stock
3. Place order
4. Observe logs: Single warehouse allocation
5. Check frontend: Order status shows PAID → DELIVERING → DELIVERED

### Scenario 2: Multi-Warehouse Order
**Prepare data:**
```sql
UPDATE warehouse_stock SET qty = 5 WHERE warehouse_id = 1 AND product_id = 2;
UPDATE warehouse_stock SET qty = 6 WHERE warehouse_id = 2 AND product_id = 2;
```

**Test:**
1. Order 10 units of Product 2
2. Observe logs: Multiple warehouse allocation: 2 warehouses used
3. Verify: Stock info displays correct total quantity on product cards

### Scenario 3: Order Cancellation + Refund
1. Create order (payment successful)
2. Click "Cancel" (button disabled after order enters DELIVERING status)
3. Observe:
   - Store logs: Stock restored for all warehouses
   - Bank logs: Refund successful via RabbitMQ
   - Email logs: CANCELLED + REFUNDED emails sent
   - Frontend: Notification popup appears

### Scenario 4: Delivery Status Notifications
After creating an order, observe:
- WebSocket notifications pop up on frontend
- Email logs every second:
  - PICKUP email
  - IN_TRANSIT email
  - OUT_FOR_DELIVERY email
  - DELIVERED email
- Frontend status updates: PAID → DELIVERING → DELIVERED

---

## Database Initialization

The system uses `DataInitializer.java` in both Store and Bank services to automatically initialize data on startup.

### Store Service DataInitializer
**File:** `store/src/main/java/com/comp5348/store/util/DataInitializer.java`

#### Users
- **customer** / COMP5348 (CUSTOMER role)
- **admin** / admin123 (ADMIN role)

#### Warehouses
- Sydney Warehouse (Sydney, NSW)
- Melbourne Warehouse (Melbourne, VIC)

#### Products
- SK8-001: Professional Skateboard ($199.99)
- SK8-002: Beginner Skateboard ($79.99)
- WHL-001: Premium Wheels Set ($49.99)
- TRK-001: Aluminum Trucks ($89.99)
- DK-001: Maple Deck ($59.99)

#### Stock
- **Warehouse 1 (Sydney):** 50 units per product
- **Warehouse 2 (Melbourne):** 30 units per product
- Stock is tracked with optimistic locking to prevent overselling

### Bank Service DataInitializer
**File:** `bank/src/main/java/com/comp5348/bank/util/DataInitializer.java`

#### Bank Accounts
- **Customer Account** (userId=1): $10,000 initial balance (PERSONAL)
- **Admin Account** (userId=2): $10,000 initial balance (PERSONAL)
- **Merchant Account** (userId=0): DumbDumb Skateshop, $0 initial balance (MERCHANT)

---

## Monitoring and Debugging

### RabbitMQ Management Interface
- URL: http://localhost:15672
- Username/Password: guest/guest
- Features: View queues, messages, consumer status

### Log Viewing
All services output detailed logs, including:
- Order creation flow
- Multi-warehouse allocation decisions
- Payment/refund status
- Delivery status changes
- Email sending records

---

## Failure Scenario Handling

### 1. Payment Failure
- Automatically rollback stock
- Order status → FAILED
- Send failure notification email

### 2. Insufficient Stock
- Throw `InsufficientStockException`
- Display error message to frontend
- Do not create order

### 3. Lost Package
- DeliveryCo callback with LOST status
- Order status → LOST
- Send loss notification email

### 4. Refund Failure
- Bank captures exception
- Send REFUND_FAILED email
- Suggest contacting customer service

### 5. Network Issues
- All HTTP calls have 3-second timeout
- gRPC connections are retried automatically
- Message queue ensures eventual consistency
