# Frontend Setup Guide

This guide will help you set up and run the DumbDumb Skateshop frontend application.

## Prerequisites

1. **Node.js and npm** (v14 or higher)
   - Download from: https://nodejs.org/
   - Verify installation:
     ```bash
     node --version
     npm --version
     ```

2. **Backend Services Running**
   - Store Service: http://localhost:8080
   - Bank Service: http://localhost:8081
   - Delivery Service: http://localhost:8082
   - Email Service: http://localhost:8083

## Quick Start

### 1. Navigate to Frontend Directory
```bash
cd frontend
```

### 2. Install Dependencies
```bash
npm install
```

This will install:
- React 18.2.0
- React Router DOM 6.20.0
- Axios 1.6.2
- React Scripts 5.0.1

### 3. Start the Development Server
```bash
npm start
```

The application will automatically open in your browser at http://localhost:3000

## Login Credentials

### Customer Account
- **Username:** `customer`
- **Password:** `COMP5348`
- **Access:** User dashboard with product browsing and ordering

### Admin Account
- **Username:** `admin`
- **Password:** `admin123`
- **Access:** Admin panel with full CRUD operations

## Features Overview

### User Features
✅ Secure login with hashed password authentication
✅ Browse all available products
✅ Place orders with quantity selection
✅ View order history and status
✅ Cancel orders (before delivery)
✅ Real-time order status updates

### Admin Features
✅ Product Management (Create, Edit, Delete)
✅ Warehouse Management (Create, Edit, Delete)
✅ Stock Level Monitoring
✅ View All Orders
✅ Dashboard with comprehensive overview

## Troubleshooting

### Port 3000 Already in Use
If port 3000 is already in use, you can:
1. Kill the process using port 3000
2. Or, the app will prompt you to use a different port (y/n)

### Cannot Connect to Backend
Ensure all backend services are running:
```bash
# Check if services are running
curl http://localhost:8080/api/products
curl http://localhost:8081/api/payments
curl http://localhost:8082/api/shipments
curl http://localhost:8083/api/emails
```

### CORS Issues
The backend controllers are configured with `@CrossOrigin(origins = "http://localhost:3000")`
If you change the frontend port, update the CORS configuration in the backend controllers.

## Project Structure

```
frontend/
├── public/
│   └── index.html              # HTML template
├── src/
│   ├── context/
│   │   └── AuthContext.js      # Authentication state management
│   ├── pages/
│   │   ├── Login.js            # Login page for users and admins
│   │   ├── UserDashboard.js    # Customer dashboard
│   │   └── AdminDashboard.js   # Admin management panel
│   ├── services/
│   │   └── api.js              # API client with Axios
│   ├── App.js                  # Main app with routing
│   ├── index.js                # Entry point
│   └── index.css               # Global styles
├── package.json                # Dependencies and scripts
├── .gitignore                  # Git ignore rules
└── README.md                   # Documentation
```

## API Endpoints Used

### Authentication
- `POST /api/auth/login` - User login

### Products
- `GET /api/products` - Get all products
- `GET /api/products/{id}` - Get product by ID
- `POST /api/products` - Create product (Admin)
- `PUT /api/products/{id}` - Update product (Admin)
- `DELETE /api/products/{id}` - Delete product (Admin)

### Orders
- `GET /api/orders` - Get all orders
- `GET /api/orders?userId={id}` - Get user orders
- `GET /api/orders/{id}` - Get order by ID
- `POST /api/orders` - Create order
- `POST /api/orders/{id}/cancel` - Cancel order

### Warehouses
- `GET /api/warehouses` - Get all warehouses
- `GET /api/warehouses/{id}` - Get warehouse by ID
- `POST /api/warehouses` - Create warehouse (Admin)
- `PUT /api/warehouses/{id}` - Update warehouse (Admin)
- `DELETE /api/warehouses/{id}` - Delete warehouse (Admin)
- `GET /api/warehouses/stocks` - Get all stock levels
- `GET /api/warehouses/{id}/stocks` - Get warehouse stocks

## Building for Production

To create a production build:
```bash
npm run build
```

This creates an optimized production build in the `build/` folder.

## Technology Stack

- **React 18** - UI framework
- **React Router v6** - Client-side routing
- **Axios** - HTTP client for API calls
- **Context API** - State management
- **CSS3** - Styling with modern gradient designs

## Design Features

- 🎨 Modern gradient-based UI design
- 📱 Responsive layout
- 🔒 Secure authentication with JWT-like tokens
- ⚡ Fast and efficient API calls
- 🎯 Intuitive user experience
- ✨ Smooth transitions and hover effects
- 📊 Clean data tables and cards
- 🎭 Role-based access control

## Next Steps

1. ✅ Backend is running on http://localhost:8080
2. ✅ Frontend is running on http://localhost:3000
3. ✅ Database is initialized with sample data
4. 🎉 Start testing the application!

## Testing Workflow

### Customer Flow
1. Login as `customer` / `COMP5348`
2. Browse products in the product grid
3. Select a product and specify quantity
4. Place an order
5. View order in "My Orders" tab
6. Observe order status changes
7. Cancel an order if needed

### Admin Flow
1. Login as `admin` / `admin123`
2. Navigate through different tabs
3. Add/Edit/Delete products
4. Add/Edit/Delete warehouses
5. Monitor stock levels
6. View all orders from all customers

## Support

For issues or questions:
1. Check the console for error messages
2. Verify backend services are running
3. Check network tab in browser DevTools
4. Review the backend logs

Enjoy using DumbDumb Skateshop! 🛹




