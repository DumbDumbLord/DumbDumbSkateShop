import React, { useState, useEffect } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { productsAPI, ordersAPI, warehousesAPI } from '../services/api';
import websocketService from '../services/websocket';
import NotificationModal from '../components/NotificationModal';

function UserDashboard() {
  const [activeTab, setActiveTab] = useState('products');
  const [products, setProducts] = useState([]);
  const [stocks, setStocks] = useState([]);
  const [orders, setOrders] = useState([]);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState({ type: '', text: '' });
  const [selectedProduct, setSelectedProduct] = useState(null);
  const [quantity, setQuantity] = useState(1);
  const [notification, setNotification] = useState(null);
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  useEffect(() => {
    loadProducts();
    loadStocks();
    loadOrders();

    // Setup WebSocket connection
    if (user && user.userId) {
      websocketService.connect(
        user.userId,
        (data) => {
          // Handle incoming notification
          setNotification(data);
        },
        (error) => {
          console.error('WebSocket error:', error);
        }
      );
    }

    // Cleanup on unmount
    return () => {
      websocketService.disconnect();
    };
  }, [user]);

  const loadProducts = async () => {
    try {
      const response = await productsAPI.getAll();
      setProducts(response.data);
    } catch (error) {
      showMessage('error', 'Failed to load products');
    }
  };

  const loadStocks = async () => {
    try {
      const response = await warehousesAPI.getAllStocks();
      setStocks(response.data);
    } catch (error) {
      console.error('Failed to load stocks:', error);
      // Don't show error message as stock loading failure shouldn't block the user
    }
  };

  const loadOrders = async () => {
    try {
      console.log('Loading orders for user:', user.userId);
      const response = await ordersAPI.getAll(user.userId);
      console.log('Orders loaded:', response.data);
      setOrders(response.data);
    } catch (error) {
      console.error('Failed to load orders:', error);
      showMessage('error', 'Failed to load orders');
    }
  };

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const showMessage = (type, text) => {
    setMessage({ type, text });
    setTimeout(() => setMessage({ type: '', text: '' }), 5000);
  };

  const handlePlaceOrder = async () => {
    if (!selectedProduct || quantity < 1) {
      showMessage('error', 'Please select a product and valid quantity');
      return;
    }

    setLoading(true);
    try {
      console.log('Placing order:', {
        productId: selectedProduct.id,
        quantity: quantity,
        userId: user.userId
      });
      
      const response = await ordersAPI.create(selectedProduct.id, quantity);
      console.log('Order created:', response.data);
      
      showMessage('success', `Order #${response.data.orderId} placed successfully!`);
      setSelectedProduct(null);
      setQuantity(1);
      
      // 重新加载订单列表
      await loadOrders();
    } catch (error) {
      console.error('Failed to place order:', error);
      if (error.code === 'ERR_NETWORK' || !error.response) {
        showMessage('error', 'Cannot connect to server. Please check backend is running.');
      } else if (error.response?.data?.message) {
        showMessage('error', error.response.data.message);
      } else if (error.response?.status === 400) {
        showMessage('error', 'Invalid order data or insufficient stock.');
      } else {
        showMessage('error', `Failed to place order: ${error.message}`);
      }
    } finally {
      setLoading(false);
    }
  };

  const handleCancelOrder = async (orderId) => {
    if (!window.confirm('Are you sure you want to cancel this order?')) {
      return;
    }

    setLoading(true);
    try {
      await ordersAPI.cancel(orderId);
      showMessage('success', 'Order cancelled successfully!');
      loadOrders();
    } catch (error) {
      showMessage('error', error.response?.data?.message || 'Failed to cancel order');
    } finally {
      setLoading(false);
    }
  };

  const getStatusBadgeClass = (status) => {
    const statusMap = {
      'CREATED': 'status-created',
      'PAID': 'status-paid',
      'FULFILLED': 'status-fulfilled',
      'CANCELLED': 'status-cancelled',
      'FAILED': 'status-failed',
      'LOST': 'status-cancelled', // Map LOST to CANCELLED style
    };
    return `status-badge ${statusMap[status] || 'status-created'}`;
  };

  const getDisplayStatus = (status) => {
    // Display LOST as CANCELLED
    return status === 'LOST' ? 'CANCELLED' : status;
  };

  const canCancelOrder = (status) => {
    return ['CREATED', 'PAID'].includes(status);
  };

  const getTotalStock = (productId) => {
    return stocks
      .filter(stock => stock.productId === productId)
      .reduce((total, stock) => total + stock.quantity, 0);
  };

  return (
    <div>
      {notification && (
        <NotificationModal
          notification={notification}
          onClose={() => setNotification(null)}
        />
      )}
      
      <div className="header">
        <h1>🛹 DumbDumb Skateshop</h1>
        <div className="flex">
          <span style={{ marginRight: '16px', color: '#6c757d' }}>
            Welcome, <strong>{user.username}</strong>
          </span>
          <button onClick={handleLogout} className="btn btn-secondary">
            Logout
          </button>
        </div>
      </div>

      <div className="container">
        {message.text && (
          <div className={`alert alert-${message.type}`}>
            {message.text}
          </div>
        )}

        <div className="nav" style={{ marginBottom: '24px', background: 'white', padding: '12px', borderRadius: '8px' }}>
          <button 
            onClick={() => setActiveTab('products')}
            style={{ 
              background: activeTab === 'products' ? '#667eea' : 'transparent',
              color: activeTab === 'products' ? 'white' : '#667eea'
            }}
          >
            Browse Products
          </button>
          <button 
            onClick={() => setActiveTab('orders')}
            style={{ 
              background: activeTab === 'orders' ? '#667eea' : 'transparent',
              color: activeTab === 'orders' ? 'white' : '#667eea'
            }}
          >
            My Orders
          </button>
        </div>

        {activeTab === 'products' && (
          <div>
            <h2 style={{ marginBottom: '16px', color: '#333' }}>Available Products</h2>
            
            {selectedProduct && (
              <div className="card" style={{ background: '#f8f9fa', marginBottom: '20px' }}>
                <h3>Place Order</h3>
                <div style={{ display: 'grid', gridTemplateColumns: '1fr auto', gap: '16px', alignItems: 'end' }}>
                  <div>
                    <p><strong>{selectedProduct.name}</strong></p>
                    <p>Price: ${selectedProduct.price}</p>
                    <p style={{ 
                      fontSize: '14px', 
                      color: getTotalStock(selectedProduct.id) > 0 ? '#28a745' : '#dc3545',
                      fontWeight: 'bold',
                      marginTop: '4px'
                    }}>
                      Available Stock: {getTotalStock(selectedProduct.id)}
                    </p>
                    <div className="form-group" style={{ marginTop: '12px' }}>
                      <label>Quantity</label>
                      <input
                        type="number"
                        min="1"
                        max={getTotalStock(selectedProduct.id)}
                        value={quantity}
                        onChange={(e) => setQuantity(parseInt(e.target.value))}
                      />
                    </div>
                    <p style={{ marginTop: '8px', fontSize: '18px', fontWeight: 'bold', color: '#667eea' }}>
                      Total: ${(selectedProduct.price * quantity).toFixed(2)}
                    </p>
                  </div>
                  <div style={{ display: 'flex', gap: '8px' }}>
                    <button onClick={handlePlaceOrder} className="btn btn-success" disabled={loading}>
                      {loading ? 'Processing...' : 'Place Order'}
                    </button>
                    <button onClick={() => setSelectedProduct(null)} className="btn btn-secondary">
                      Cancel
                    </button>
                  </div>
                </div>
              </div>
            )}

            <div className="grid">
              {products.map(product => {
                const totalStock = getTotalStock(product.id);
                return (
                  <div key={product.id} className="product-card">
                    <div className="sku">SKU: {product.sku}</div>
                    <h3>{product.name}</h3>
                    <div className="price">${product.price}</div>
                    <div style={{ 
                      marginTop: '8px', 
                      fontSize: '14px', 
                      color: totalStock > 0 ? '#28a745' : '#dc3545',
                      fontWeight: 'bold'
                    }}>
                      Stock: {totalStock > 0 ? `${totalStock} available` : 'Out of stock'}
                    </div>
                    <button 
                      onClick={() => setSelectedProduct(product)}
                      className="btn btn-primary"
                      style={{ width: '100%', marginTop: '8px' }}
                      disabled={totalStock === 0}
                    >
                      {totalStock > 0 ? 'Select to Order' : 'Out of Stock'}
                    </button>
                  </div>
                );
              })}
            </div>

            {products.length === 0 && (
              <div className="empty-state">
                <h3>No products available</h3>
              </div>
            )}
          </div>
        )}

        {activeTab === 'orders' && (
          <div>
            <h2 style={{ marginBottom: '16px', color: '#333' }}>My Orders</h2>
            
            {orders.length > 0 ? (
              <div className="card">
                <table className="table">
                  <thead>
                    <tr>
                      <th>Order ID</th>
                      <th>Total Amount</th>
                      <th>Status</th>
                      <th>Actions</th>
                    </tr>
                  </thead>
                  <tbody>
                    {orders.map(order => (
                      <tr key={order.orderId}>
                        <td>#{order.orderId}</td>
                        <td>${order.totalAmount}</td>
                        <td>
                          <span className={getStatusBadgeClass(order.status)}>
                            {getDisplayStatus(order.status)}
                          </span>
                        </td>
                        <td>
                          {canCancelOrder(order.status) && (
                            <button 
                              onClick={() => handleCancelOrder(order.orderId)}
                              className="btn btn-danger"
                              disabled={loading}
                            >
                              Cancel
                            </button>
                          )}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            ) : (
              <div className="empty-state">
                <h3>No orders yet</h3>
                <p>Start shopping to see your orders here!</p>
              </div>
            )}
          </div>
        )}
      </div>
    </div>
  );
}

export default UserDashboard;




